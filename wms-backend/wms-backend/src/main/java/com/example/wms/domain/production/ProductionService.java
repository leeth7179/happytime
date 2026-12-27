package com.example.wms.domain.production;

import com.example.wms.domain.bom.*;
import com.example.wms.domain.item.*;
import com.example.wms.domain.stock.*;
import com.example.wms.domain.wip.WipService;
import com.example.wms.global.common.Expiry;
import com.example.wms.global.common.Zone;
import com.example.wms.global.error.BusinessException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductionService {
    private final ProductionRepository productionRepository;
    private final ItemRepository itemRepository;
    private final BomRepository bomRepository;
    private final BomService bomService;
    private final StockMover mover;
    private final WipService wipService;

    @Transactional(readOnly = true)
    public List<ProductionDto.Response> list() {
        return productionRepository.findAllByOrderByIdDesc().stream().map(ProductionDto.Response::from).toList();
    }

    /** 필요 자재 확인 */
    @Transactional(readOnly = true)
    public ProductionDto.Preview preview(ProductionDto.Request req) {
        Item item = find(req.itemCode());
        Bom bom = activeBom(item);
        BigDecimal qty = quantity(item, req);
        BigDecimal reuse = wipService.qtyOf(item, Expiry.toDb(req.expiryDate())).min(qty);
        BigDecimal fresh = qty.subtract(reuse);
        var needs = bom.getLines().stream().map(line -> {
            Item material = line.getChild();
            BigDecimal required = line.required(item, fresh);
            BigDecimal usable = mover.usableQty(material);
            return new ProductionDto.Need(material.getCode(), material.getName(), required, usable,
                    required.subtract(usable).max(BigDecimal.ZERO));
        }).toList();
        return new ProductionDto.Preview(qty, fresh, reuse, needs);
    }

    /**
     * 생산 완료. 생산구역에 있는 같은 품목·같은 유통기한 재고는 먼저 재사용하고,
     * 나머지 신규분만큼만 1단계 BOM 자재를 차감한다.
     */
    public ProductionDto.Response complete(ProductionDto.Request req, Zone zone) {
        // 잠금 전에는 품목 엔티티를 읽지 않도록 id 만 먼저 모은다
        Item target = find(req.itemCode());
        Bom bom = activeBom(target);
        var ids = new ArrayList<Long>();
        ids.add(target.getId());
        bom.getLines().forEach(l -> ids.add(l.getChild().getId()));
        lockAndRefresh(ids);

        BigDecimal qty = quantity(target, req);
        LocalDate expiry = Expiry.toDb(req.expiryDate());
        BigDecimal reuse = wipService.qtyOf(target, expiry).min(qty);
        BigDecimal fresh = qty.subtract(reuse);

        Production production = new Production(target, bom, qty, reuse, expiry);
        var needs = new LinkedHashMap<Item, BigDecimal>();
        var shortages = new ArrayList<String>();
        for (BomLine line : bom.getLines()) {
            BigDecimal required = line.required(target, fresh);
            if (required.signum() == 0) continue;
            Item material = line.getChild();
            needs.put(material, required);
            BigDecimal shortage = required.subtract(mover.usableQty(material));
            if (shortage.signum() > 0) {
                shortages.add(material.getName() + " " + shortage.stripTrailingZeros().toPlainString() + material.getUnit());
            }
        }
        String reason = req.memo() == null ? "" : req.memo().trim();
        if (!shortages.isEmpty() && reason.isEmpty()) {
            throw new BusinessException("자재 부족: " + String.join(", ", shortages)
                    + ". 대체 자재 등 사유를 메모에 적고 다시 생산 완료를 누르면 부족분은 음수 처리됩니다");
        }
        String note = cut(Stream.of(reason, shortages.isEmpty() ? "" : "부족 " + String.join(", ", shortages))
                .filter(x -> !x.isEmpty()).collect(Collectors.joining(" / ")));
        production.changeNote(note);
        String memo = cut(note.isEmpty() ? "BOM v" + bom.getVersion() : "BOM v" + bom.getVersion() + " / " + note);
        needs.forEach((material, required) ->
                mover.consumeAllowingShortage(material, required, MovementType.PRODUCE_CONSUME, zone, memo)
                        .forEach(part -> production.addMaterial(material, part.expiryDate(), part.qty())));
        mover.increase(target, expiry, qty, MovementType.PRODUCE_COMPLETE, zone, memo);
        wipService.add(target, expiry, reuse.negate());
        return ProductionDto.Response.from(productionRepository.save(production));
    }

    public void cancel(Long id, Zone zone) {
        Production p = productionRepository.lockById(id)
                .orElseThrow(() -> new BusinessException("생산 내역이 없습니다"));
        p.cancel();
        var ids = new ArrayList<Long>();
        ids.add(p.getItem().getId());
        p.getMaterials().forEach(m -> ids.add(m.getItem().getId()));
        lockAndRefresh(ids);

        mover.decrease(p.getItem(), p.getQty(), new LotSelection(p.getExpiryDate()), false,
                MovementType.PRODUCE_CANCEL, zone, "");
        p.getMaterials().forEach(m -> mover.increase(m.getItem(), m.getExpiryDate(), m.getQty(),
                MovementType.PRODUCE_CANCEL, zone, ""));
        wipService.add(p.getItem(), p.getExpiryDate(), p.getReusedQty());
    }

    /** 생산 가능 수량 */
    @Transactional(readOnly = true)
    public List<ProductionDto.Capacity> capacity() {
        Map<Long, Bom> boms = bomService.activeByParentId();
        var usable = new HashMap<Long, BigDecimal>();
        itemRepository.findAll().forEach(i -> usable.put(i.getId(), mover.usableQty(i)));

        return boms.values().stream()
                .sorted(Comparator.comparing((Bom b) -> b.getParent().getCode()))
                .map(bom -> {
                    Item item = bom.getParent();
                    long now = bom.getLines().stream()
                            .mapToLong(l -> l.producible(item, usable.get(l.getChild().getId())))
                            .min().orElse(0);
                    long total = maxProducible(bom, usable, boms);
                    return new ProductionDto.Capacity(item.getCode(), item.getName(),
                            now, item.format(BigDecimal.valueOf(now)),
                            total, item.format(BigDecimal.valueOf(total)));
                }).toList();
    }

    /** 원하는 수량을 만들 때 단계별 필요량과 부족분 */
    @Transactional(readOnly = true)
    public List<ProductionDto.SimRow> simulateRows(ProductionDto.Simulate req) {
        Item item = find(req.itemCode());
        activeBom(item);
        BigDecimal qty = item.toBaseQty(req.qty(), true);
        Map<Long, Bom> boms = bomService.activeByParentId();
        var usable = new HashMap<Long, BigDecimal>();
        itemRepository.findAll().forEach(i -> usable.put(i.getId(), mover.usableQty(i)));
        var rows = new ArrayList<ProductionDto.SimRow>();
        collect(boms.get(item.getId()), qty, 0, usable, boms, rows);
        return rows;
    }

    private void collect(Bom bom, BigDecimal n, int depth, Map<Long, BigDecimal> stock, Map<Long, Bom> boms,
                         List<ProductionDto.SimRow> rows) {
        for (BomLine line : bom.getLines()) {
            Item child = line.getChild();
            BigDecimal need = line.required(bom.getParent(), n);
            BigDecimal have = stock.get(child.getId());
            BigDecimal use = have.min(need);
            BigDecimal shortage = need.subtract(use);
            stock.put(child.getId(), have.subtract(use));
            rows.add(new ProductionDto.SimRow(depth, child.getCode(), child.getName(), child.getUnit(),
                    need, have, shortage));
            Bom sub = boms.get(child.getId());
            if (shortage.signum() > 0 && sub != null) collect(sub, shortage, depth + 1, stock, boms, rows);
        }
    }

    /** 반제품까지 만든다고 가정하고 이분 탐색 (상한 약 1천만) */
    private long maxProducible(Bom bom, Map<Long, BigDecimal> usable, Map<Long, Bom> boms) {
        long low = 0, high = 1;
        while (high < 10_000_000 && simulate(bom, BigDecimal.valueOf(high), new HashMap<>(usable), boms)) high *= 2;
        while (low < high - 1) {
            long mid = (low + high) / 2;
            if (simulate(bom, BigDecimal.valueOf(mid), new HashMap<>(usable), boms)) low = mid;
            else high = mid;
        }
        return low;
    }

    private boolean simulate(Bom bom, BigDecimal n, Map<Long, BigDecimal> stock, Map<Long, Bom> boms) {
        for (BomLine line : bom.getLines()) {
            Long id = line.getChild().getId();
            BigDecimal need = line.required(bom.getParent(), n);
            BigDecimal use = stock.get(id).min(need);
            stock.put(id, stock.get(id).subtract(use));
            BigDecimal shortage = need.subtract(use);
            if (shortage.signum() > 0) {
                Bom sub = boms.get(id);
                if (sub == null || !simulate(sub, shortage, stock, boms)) return false;
            }
        }
        return true;
    }

    private void lockAndRefresh(List<Long> ids) {
        // 이미 초기화된 엔티티도 잠금 후 최신 값을 갖도록 refresh
        itemRepository.lockAllByIds(ids).forEach(item -> {
            entityManager.refresh(item);
            if (item.isDeleted()) throw new BusinessException("삭제된 품목입니다: " + item.getName());
        });
    }

    private final jakarta.persistence.EntityManager entityManager;

    private String cut(String text) { return text.substring(0, Math.min(text.length(), 500)); }

    private Item find(String code) {
        return itemRepository.findByCode(code).filter(i -> !i.isDeleted())
                .orElseThrow(() -> new BusinessException("품목이 없습니다: " + code));
    }

    private Bom activeBom(Item item) {
        return bomRepository.findByParentAndActiveTrue(item)
                .orElseThrow(() -> new BusinessException("사용중인 BOM이 없습니다"));
    }

    private BigDecimal quantity(Item item, ProductionDto.Request req) {
        BigDecimal qty = item.toBaseQty(req.qty(), true);
        if (qty.signum() <= 0) throw new BusinessException("품목과 0보다 큰 수량을 입력하세요");
        return qty;
    }
}
