package com.example.wms.domain.stock;

import com.example.wms.domain.item.Item;
import com.example.wms.global.common.Expiry;
import com.example.wms.global.common.Zone;
import com.example.wms.global.error.BusinessException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 창고 재고를 바꾸는 유일한 통로 (프로토타입의 move 함수).
 * 호출 전에 item 을 반드시 잠가야 한다.
 */
@Component
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class StockMover {
    private final StockLotRepository lotRepository;
    private final StockHistoryRepository historyRepository;

    public void increase(Item item, LocalDate expiry, BigDecimal qty, MovementType type, Zone zone, String memo) {
        if (qty.signum() <= 0) return;
        StockLot lot = lotRepository.findByItemAndExpiryDate(item, expiry)
                .orElseGet(() -> lotRepository.save(new StockLot(item, expiry)));
        lot.add(qty);
        item.changeStock(qty);
        historyRepository.save(new StockHistory(type, item, expiry, qty, zone, memo));
        if (!Expiry.NONE.equals(expiry)) offsetShortage(item, lot);
        deleteIfEmpty(lot);
        lotRepository.flush();
    }

    /** 부족 생산으로 생긴 음수(유통기한 없음) 재고를 새로 들어온 재고에서 메운다 */
    private void offsetShortage(Item item, StockLot lot) {
        lotRepository.findByItemAndExpiryDate(item, Expiry.NONE)
                .filter(none -> none.getQty().signum() < 0)
                .ifPresent(none -> {
                    BigDecimal k = none.getQty().negate().min(lot.getQty());
                    none.add(k);
                    lot.add(k.negate());
                    deleteIfEmpty(none);
                });
    }

    private void deleteIfEmpty(StockLot lot) {
        if (lot.getQty().signum() == 0) lotRepository.delete(lot);
    }

    /**
     * 생산 차감 전용: 만료되지 않은 재고를 선입선출로 쓰고,
     * 모자란 만큼은 '유통기한 없음' 재고를 음수로 만든다.
     */
    public List<LotQty> consumeAllowingShortage(Item item, BigDecimal qty, MovementType type, Zone zone, String memo) {
        BigDecimal covered = qty.min(usableLotTotal(item));
        var parts = new ArrayList<LotQty>();
        if (covered.signum() > 0) {
            parts.addAll(decrease(item, covered, new LotSelection(null), true, type, zone, memo));
        }
        BigDecimal shortage = qty.subtract(covered);
        if (shortage.signum() > 0) {
            StockLot none = lotRepository.findByItemAndExpiryDate(item, Expiry.NONE)
                    .orElseGet(() -> lotRepository.save(new StockLot(item, Expiry.NONE)));
            none.add(shortage.negate());
            item.changeStock(shortage.negate());
            historyRepository.save(new StockHistory(type, item, Expiry.NONE, shortage.negate(), zone, memo));
            parts.add(new LotQty(Expiry.NONE, shortage));
            deleteIfEmpty(none);
            lotRepository.flush();
        }
        return parts;
    }

    /** 실제로 꺼낼 수 있는(양수이고 만료되지 않은) 수량의 합 */
    private BigDecimal usableLotTotal(Item item) {
        return lotRepository.findByItemOrderByExpiryDate(item).stream()
                .filter(l -> l.getQty().signum() > 0 && !Expiry.isExpired(l.getExpiryDate()))
                .map(StockLot::getQty).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** 선입선출 차감. 실제로 빠진 유통기한별 수량을 돌려준다 */
    public List<LotQty> decrease(Item item, BigDecimal qty, LotSelection selection, boolean excludeExpired,
                                 MovementType type, Zone zone, String memo) {
        List<StockLot> lots = selection.isAuto()
                ? lotRepository.findByItemOrderByExpiryDate(item).stream()
                    .filter(l -> !excludeExpired || !Expiry.isExpired(l.getExpiryDate())).toList()
                : lotRepository.findByItemAndExpiryDate(item, selection.expiryDate()).stream().toList();

        BigDecimal left = qty;
        var parts = new ArrayList<LotQty>();
        for (StockLot lot : lots) {
            BigDecimal take = lot.getQty().min(left);
            if (take.signum() <= 0) continue;
            lot.add(take.negate());
            item.changeStock(take.negate());
            historyRepository.save(new StockHistory(type, item, lot.getExpiryDate(), take.negate(), zone, memo));
            parts.add(new LotQty(lot.getExpiryDate(), take));
            if (lot.getQty().signum() == 0) lotRepository.delete(lot);
            left = left.subtract(take);
            if (left.signum() == 0) break;
        }
        if (left.signum() > 0) throw new BusinessException(item.getName() + " 재고가 부족합니다"); // 전체 롤백
        lotRepository.flush();
        return parts;
    }

    public BigDecimal usableQty(Item item) {
        return lotRepository.usableQty(item, LocalDate.now()).max(BigDecimal.ZERO);
    }

    public void requireUsable(Item item, BigDecimal need) {
        BigDecimal usable = usableQty(item);
        if (usable.compareTo(need) < 0) {
            throw new BusinessException(item.getName() + " 재고가 부족합니다 (필요 " + item.format(need)
                    + ", 사용 가능 " + item.format(usable) + ")");
        }
    }
}
