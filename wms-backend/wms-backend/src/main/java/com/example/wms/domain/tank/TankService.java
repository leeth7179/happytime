package com.example.wms.domain.tank;

import com.example.wms.domain.item.Item;
import com.example.wms.domain.item.ItemKind;
import com.example.wms.domain.item.ItemRepository;
import com.example.wms.global.common.Zone;
import com.example.wms.global.error.BusinessException;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class TankService {
    private static final int COUNT = 5;
    private static final BigDecimal DEFAULT_CAPACITY = BigDecimal.valueOf(30000);
    private final TankRepository tankRepository;
    private final ItemRepository itemRepository;

    public record Response(int slot, String itemCode, String itemName, String unit, BigDecimal qty,
                           BigDecimal capacity) {}

    @Transactional(readOnly = true)
    public List<Response> list() {
        return IntStream.rangeClosed(1, COUNT).mapToObj(slot -> {
            Tank tank = tankRepository.findById(slot).orElse(null);
            BigDecimal capacity = tank == null ? DEFAULT_CAPACITY : tank.getCapacity();
            Item item = tank == null ? null : tank.getItem();
            if (item == null || item.isDeleted()) {
                return new Response(slot, null, null, null, BigDecimal.ZERO, capacity);
            }
            return new Response(slot, item.getCode(), item.getName(), item.getUnit(), item.getStockQty(), capacity);
        }).toList();
    }

    public void change(int slot, String itemCode, BigDecimal capacity, Zone zone) {
        if (zone != Zone.ADMIN) throw new BusinessException("탱크 설정은 관리자만 할 수 있습니다");
        if (slot < 1 || slot > COUNT) throw new BusinessException("없는 탱크입니다");
        Item item = null;
        if (itemCode != null && !itemCode.isBlank()) {
            item = itemRepository.findByCode(itemCode)
                    .filter(i -> !i.isDeleted() && i.getKind() == ItemKind.MATERIAL)
                    .orElseThrow(() -> new BusinessException("자재만 탱크에 설정할 수 있습니다"));
        }
        Tank tank = tankRepository.findById(slot).orElseGet(() -> new Tank(slot));
        tank.change(item, capacity);
        tankRepository.save(tank);
    }
}
