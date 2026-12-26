package com.example.wms.domain.dashboard;

import com.example.wms.domain.item.*;
import com.example.wms.domain.stock.StockLot;
import com.example.wms.domain.stock.StockLotRepository;
import com.example.wms.global.common.Expiry;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {
    private final ItemRepository itemRepository;
    private final StockLotRepository lotRepository;

    public record Lot(String itemCode, String itemName, LocalDate expiryDate, BigDecimal qty, String qtyLabel,
                      String totalLabel, String status) {}
    public record Response(List<ItemDto.Response> lowStock, List<ItemDto.Response> items, List<Lot> lots) {}

    @GetMapping
    @Transactional(readOnly = true)
    public Response get() {
        List<Item> items = itemRepository.findByDeletedFalseOrderByCode();
        var low = items.stream().filter(i -> i.getStockQty().compareTo(i.getSafetyStock()) < 0)
                .map(ItemDto.Response::from).toList();

        List<StockLot> all = lotRepository.findAllWithItem();
        // 유통기한이 하나라도 있는 품목만 표시
        var dated = all.stream().filter(l -> !Expiry.NONE.equals(l.getExpiryDate()))
                .map(l -> l.getItem().getId()).collect(Collectors.toSet());
        var lots = all.stream().filter(l -> dated.contains(l.getItem().getId())).map(l -> {
            Item i = l.getItem();
            return new Lot(i.getCode(), i.getName(), Expiry.toApi(l.getExpiryDate()), l.getQty(),
                    i.format(l.getQty()), i.format(i.getStockQty()), status(l.getExpiryDate()));
        }).toList();
        return new Response(low, items.stream().map(ItemDto.Response::from).toList(), lots);
    }

    private String status(LocalDate expiry) {
        if (Expiry.NONE.equals(expiry)) return "";
        if (Expiry.isExpired(expiry)) return "만료";
        return expiry.isAfter(LocalDate.now().plusDays(30)) ? "정상" : "30일 이내";
    }
}
