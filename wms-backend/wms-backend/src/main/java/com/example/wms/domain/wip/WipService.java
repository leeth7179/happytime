package com.example.wms.domain.wip;

import com.example.wms.domain.item.Item;
import com.example.wms.domain.item.ItemKind;
import com.example.wms.domain.item.ItemService;
import com.example.wms.domain.shipment.ShipmentLineRepository;
import com.example.wms.domain.stock.*;
import com.example.wms.global.common.*;
import com.example.wms.global.error.BusinessException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class WipService {
    private final ItemService itemService;
    private final StockMover mover;
    private final WipLotRepository wipRepository;
    private final ShipmentLineRepository shipmentLines;

    public record Response(String itemCode, String itemName, LocalDate expiryDate, BigDecimal qty, String qtyLabel) {}

    @Transactional(readOnly = true)
    public List<Response> list() {
        return wipRepository.findAllWithItem().stream()
                .map(w -> new Response(w.getItem().getCode(), w.getItem().getName(),
                        Expiry.toApi(w.getExpiryDate()), w.getQty(), w.getItem().format(w.getQty())))
                .toList();
    }

    public void send(String itemCode, PackQty packQty, String lot, Zone zone) {
        Item item = itemService.lock(itemCode);
        if (item.getKind() == ItemKind.MATERIAL) throw new BusinessException("반제품·완제품만 보낼 수 있습니다");
        BigDecimal qty = item.toBaseQty(packQty, true);
        if (qty.signum() <= 0) throw new BusinessException("0보다 큰 수량을 입력하세요");
        LotSelection selection = LotSelection.parse(lot);
        if (mover.usableQty(item).subtract(shipmentLines.reserved(item, null)).compareTo(qty) < 0) {
            throw new BusinessException("출고 예약분을 제외한 재고가 부족합니다");
        }
        if (!selection.isAuto() && Expiry.isExpired(selection.expiryDate())) {
            throw new BusinessException("유통기한이 지난 재고는 보낼 수 없습니다");
        }
        for (LotQty part : mover.decrease(item, qty, selection, true, MovementType.WIP_SEND, zone, "")) {
            add(item, part.expiryDate(), part.qty());
        }
    }

    /** 해당 유통기한 전량을 창고로 복귀 */
    public void giveBack(String itemCode, LocalDate expiryDate, Zone zone) {
        Item item = itemService.lock(itemCode);
        WipLot wip = wipRepository.findByItemAndExpiryDate(item, Expiry.toDb(expiryDate))
                .orElseThrow(() -> new BusinessException("생산구역에 해당 재고가 없습니다"));
        mover.increase(item, wip.getExpiryDate(), wip.getQty(), MovementType.WIP_RETURN, zone, "");
        wipRepository.delete(wip);
    }

    public BigDecimal qtyOf(Item item, LocalDate expiry) {
        return wipRepository.findByItemAndExpiryDate(item, expiry).map(WipLot::getQty).orElse(BigDecimal.ZERO);
    }

    /** delta 가 음수면 차감, 0이 되면 행 삭제 */
    public void add(Item item, LocalDate expiry, BigDecimal delta) {
        if (delta.signum() == 0) return;
        WipLot wip = wipRepository.findByItemAndExpiryDate(item, expiry)
                .orElseGet(() -> wipRepository.save(new WipLot(item, expiry)));
        wip.add(delta);
        if (wip.getQty().signum() == 0) wipRepository.delete(wip);
        wipRepository.flush();
    }
}
