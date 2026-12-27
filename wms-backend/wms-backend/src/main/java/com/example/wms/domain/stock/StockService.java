package com.example.wms.domain.stock;

import com.example.wms.domain.item.Item;
import com.example.wms.domain.item.ItemService;
import com.example.wms.global.common.Expiry;
import com.example.wms.global.common.Zone;
import com.example.wms.global.error.BusinessException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class StockService {
    private final ItemService itemService;
    private final StockMover mover;
    private final StockLotRepository lotRepository;

    public void inbound(StockDto.Inbound req, Zone zone) {
        Item item = itemService.lock(req.itemCode());
        BigDecimal qty = positive(item.toBaseQty(req.qty(), true));
        mover.increase(item, Expiry.toDb(req.expiryDate()), qty, MovementType.INBOUND, zone, req.memo());
    }

    public void waste(StockDto.Waste req, Zone zone) {
        Item item = itemService.lock(req.itemCode());
        BigDecimal qty = positive(item.toBaseQty(req.qty(), true));
        mover.decrease(item, qty, LotSelection.parse(req.lot()), false, MovementType.WASTE, zone, req.memo());
    }

    /** 일괄 실사. 하나라도 실패하면 전부 취소 */
    public int adjust(StockDto.Adjust req, Zone zone) {
        var seen = new HashSet<String>();
        var changes = new ArrayList<Runnable>();
        var rows = req.rows().stream().sorted(Comparator.comparing(StockDto.AdjustRow::itemCode)).toList();
        for (var row : rows) {
            Item item = itemService.lock(row.itemCode());
            LocalDate expiry = Expiry.toDb(row.expiryDate());
            if (!seen.add(item.getCode() + "|" + expiry)) {
                throw new BusinessException(item.getName() + "의 같은 유통기한이 두 줄에 입력되었습니다");
            }
            BigDecimal current = lotRepository.findByItemAndExpiryDate(item, expiry)
                    .map(StockLot::getQty).orElse(BigDecimal.ZERO);
            BigDecimal diff = item.toBaseQty(row.qty(), false).subtract(current);
            if (diff.signum() == 0) continue;
            if (row.memo() == null || row.memo().isBlank()) {
                throw new BusinessException(item.getName() + "의 사유를 입력하세요");
            }
            changes.add(() -> {
                if (diff.signum() > 0) {
                    mover.increase(item, expiry, diff, MovementType.ADJUST, zone, row.memo());
                } else {
                    mover.decrease(item, diff.negate(), new LotSelection(expiry), false,
                            MovementType.ADJUST, zone, row.memo());
                }
            });
        }
        if (changes.isEmpty()) throw new BusinessException("바뀐 수량이 없습니다");
        changes.forEach(Runnable::run);
        return changes.size();
    }

    private BigDecimal positive(BigDecimal qty) {
        if (qty.signum() <= 0) throw new BusinessException("품목과 0보다 큰 수량을 입력하세요");
        return qty;
    }
}
