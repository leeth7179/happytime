package com.example.wms.domain.shipment;

import com.example.wms.domain.item.*;
import com.example.wms.domain.stock.*;
import com.example.wms.global.common.Expiry;
import com.example.wms.global.common.Zone;
import com.example.wms.global.error.BusinessException;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ShipmentService {
    private final ShipmentRepository shipmentRepository;
    private final ItemService itemService;
    private final ItemRepository itemRepository;
    private final StockMover mover;

    @Transactional(readOnly = true)
    public List<ShipmentDto.Response> list() {
        return shipmentRepository.findAllByOrderByIdDesc().stream().map(ShipmentDto.Response::from).toList();
    }

    public ShipmentDto.Response ship(ShipmentDto.Request req, Zone zone) {
        Item item = itemService.lock(req.itemCode());
        if (item.getKind() != ItemKind.FINISHED) throw new BusinessException("완제품만 출고할 수 있습니다");
        BigDecimal qty = item.toBaseQty(req.qty(), true);
        if (qty.signum() <= 0) throw new BusinessException("품목과 0보다 큰 수량을 입력하세요");

        LotSelection selection = LotSelection.parse(req.lot());
        if (selection.isAuto()) mover.requireUsable(item, qty);
        else if (Expiry.isExpired(selection.expiryDate())) {
            throw new BusinessException("유통기한이 지난 재고는 보낼 수 없습니다");
        }
        Shipment shipment = new Shipment(item, qty, req.destination(), req.note());
        String memo = String.join(" / ", java.util.stream.Stream.of(shipment.getDestination(), shipment.getNote())
                .filter(s -> !s.isBlank()).toList());
        mover.decrease(item, qty, selection, true, MovementType.SHIP, zone, memo)
                .forEach(p -> shipment.addLot(p.expiryDate(), p.qty()));
        return ShipmentDto.Response.from(shipmentRepository.save(shipment));
    }

    public void cancel(Long id, Zone zone) {
        Shipment shipment = shipmentRepository.lockById(id)
                .orElseThrow(() -> new BusinessException("출고 내역이 없습니다"));
        shipment.cancel();
        // getId()는 프록시를 초기화하지 않으므로, 잠그면서 최신 재고를 읽는다
        Item item = itemRepository.lockAllByIds(List.of(shipment.getItem().getId())).get(0);
        if (item.isDeleted()) throw new BusinessException("삭제된 품목입니다: " + item.getName());
        shipment.getLots().forEach(l ->
                mover.increase(item, l.getExpiryDate(), l.getQty(), MovementType.SHIP_CANCEL, zone, ""));
    }
}
