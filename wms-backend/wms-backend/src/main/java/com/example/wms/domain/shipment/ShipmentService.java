package com.example.wms.domain.shipment;

import com.example.wms.domain.item.*;
import com.example.wms.domain.stock.*;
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
public class ShipmentService {
    private final ShipmentRepository shipmentRepository;
    private final ShipmentLineRepository lineRepository;
    private final StockLotRepository lotRepository;
    private final ItemService itemService;
    private final ItemRepository itemRepository;
    private final StockMover mover;

    private record Key(String code, LocalDate pick) {}

    @Transactional(readOnly = true)
    public List<ShipmentDto.Response> list() {
        return shipmentRepository.findAllByOrderByIdDesc().stream().map(ShipmentDto.Response::from).toList();
    }

    /** 출고 예약. 재고는 확정할 때 빠진다 */
    public ShipmentDto.Response reserve(ShipmentDto.Request req) {
        Shipment shipment = Shipment.reservation();
        fill(shipment, req);
        return ShipmentDto.Response.from(shipmentRepository.save(shipment));
    }

    public ShipmentDto.Response update(Long id, ShipmentDto.Request req) {
        Shipment shipment = lock(id);
        shipment.require(ShipmentStatus.RESERVED);
        fill(shipment, req);
        return ShipmentDto.Response.from(shipment);
    }

    public void delete(Long id) {
        Shipment shipment = lock(id);
        shipment.require(ShipmentStatus.RESERVED);
        shipmentRepository.delete(shipment);
    }

    public void confirm(Long id, Zone zone) {
        Shipment shipment = lock(id);
        shipment.require(ShipmentStatus.RESERVED);
        Map<Long, Item> items = lockItems(shipment);
        String memo = Stream.of(shipment.getDestination(), shipment.getNote())
                .filter(s -> !s.isBlank()).collect(Collectors.joining(" / "));
        // 유통기한을 지정한 줄을 먼저 빼야 자동 줄이 그 재고를 가져가지 않는다
        var lines = shipment.getLines().stream()
                .sorted(Comparator.comparing((ShipmentLine l) -> l.getPickDate() == null)).toList();
        for (ShipmentLine line : lines) {
            Item item = items.get(line.getItem().getId());
            LocalDate pick = line.getPickDate();
            if (pick == null) mover.requireUsable(item, line.getQty());
            else if (Expiry.isExpired(pick)) throw new BusinessException("유통기한이 지난 재고는 출고할 수 없습니다");
            mover.decrease(item, line.getQty(), new LotSelection(pick), true, MovementType.SHIP, zone, memo)
                    .forEach(p -> line.addLot(p.expiryDate(), p.qty()));
        }
        shipment.confirm();
    }

    public void cancel(Long id, Zone zone) {
        if (zone != Zone.ADMIN) throw new BusinessException("출고 취소는 관리자만 할 수 있습니다");
        Shipment shipment = lock(id);
        shipment.require(ShipmentStatus.DONE);
        Map<Long, Item> items = lockItems(shipment);
        for (ShipmentLine line : shipment.getLines()) {
            line.getLots().forEach(l -> mover.increase(items.get(line.getItem().getId()), l.getExpiryDate(),
                    l.getQty(), MovementType.SHIP_CANCEL, zone, ""));
        }
        shipment.cancel();
    }

    /** 같은 품목·유통기한은 합치고, 다른 예약분을 뺀 재고로 가능한지 확인한 뒤 담는다 */
    private void fill(Shipment shipment, ShipmentDto.Request req) {
        var items = new HashMap<String, Item>();
        req.lines().stream().map(ShipmentDto.LineRequest::itemCode).distinct().sorted()
                .forEach(code -> items.put(code, itemService.lock(code)));

        var merged = new LinkedHashMap<Key, BigDecimal>();
        for (var line : req.lines()) {
            Item item = items.get(line.itemCode());
            if (item.getKind() != ItemKind.FINISHED) throw new BusinessException("완제품만 출고할 수 있습니다");
            BigDecimal qty = item.toBaseQty(line.qty(), true);
            if (qty.signum() <= 0) throw new BusinessException("0보다 큰 수량을 입력하세요");
            LocalDate pick = LotSelection.parse(line.lot()).expiryDate();
            if (pick != null && Expiry.isExpired(pick)) {
                throw new BusinessException("유통기한이 지난 재고는 출고할 수 없습니다");
            }
            merged.merge(new Key(line.itemCode(), pick), qty, BigDecimal::add);
        }

        Long skip = shipment.getId();
        merged.forEach((key, qty) -> {
            Item item = items.get(key.code());
            BigDecimal total = merged.entrySet().stream().filter(e -> e.getKey().code().equals(key.code()))
                    .map(Map.Entry::getValue).reduce(BigDecimal.ZERO, BigDecimal::add);
            boolean lack = total.compareTo(mover.usableQty(item).subtract(lineRepository.reserved(item, skip))) > 0;
            if (!lack && key.pick() != null) {
                BigDecimal stock = lotRepository.findByItemAndExpiryDate(item, key.pick())
                        .map(StockLot::getQty).orElse(BigDecimal.ZERO);
                lack = qty.compareTo(stock.subtract(lineRepository.reservedOfLot(item, key.pick(), skip))) > 0;
            }
            if (lack) throw new BusinessException(item.getName() + " 예약 가능한 재고가 부족합니다");
        });

        shipment.changeHeader(req.destination(), req.note());
        shipment.getLines().clear();
        merged.forEach((key, qty) -> shipment.addLine(items.get(key.code()), qty, key.pick()));
    }

    private Shipment lock(Long id) {
        return shipmentRepository.lockById(id).orElseThrow(() -> new BusinessException("출고장이 없습니다"));
    }

    private Map<Long, Item> lockItems(Shipment shipment) {
        // getId()는 프록시를 초기화하지 않으므로, 잠그면서 최신 재고를 읽는다
        var ids = shipment.getLines().stream().map(l -> l.getItem().getId()).distinct().toList();
        return itemRepository.lockAllByIds(ids).stream().peek(i -> {
            if (i.isDeleted()) throw new BusinessException("삭제된 품목입니다: " + i.getName());
        }).collect(Collectors.toMap(Item::getId, i -> i));
    }
}
