package com.example.wms.global.init;

import com.example.wms.domain.bom.BomDto;
import com.example.wms.domain.bom.BomService;
import com.example.wms.domain.item.*;
import com.example.wms.domain.stock.StockDto;
import com.example.wms.domain.stock.StockService;
import com.example.wms.global.common.PackQty;
import com.example.wms.global.common.Zone;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 프로토타입의 테스트 데이터. 초기 재고는 '입고' 이력으로 남는다 */
@Service
@RequiredArgsConstructor
@Transactional
public class SeedService {
    private final ItemService itemService;
    private final ItemRepository itemRepository;
    private final BomService bomService;
    private final StockService stockService;
    private final JdbcTemplate jdbc;

    public void seedIfEmpty() {
        if (itemRepository.count() == 0) seed();
    }

    public void reset() {
        for (String table : List.of("shipment_lot", "shipment_line", "shipment", "production_material", "production",
                "bom_line", "bom", "stock_history", "wip_lot", "stock_lot", "tank", "item")) {
            jdbc.update("delete from " + table);
        }
        seed();
    }

    private void seed() {
        item("M001", "철판", ItemKind.MATERIAL, "장", 50, 200);
        item("M002", "볼트", ItemKind.MATERIAL, "개", 500, 400);
        item("M003", "모터", ItemKind.MATERIAL, "개", 10, 30);
        item("S001", "프레임", ItemKind.SEMI, "개", 5, 8);
        item("P001", "컨베이어", ItemKind.FINISHED, "대", 2, 3);
        item("A001", "A제품", ItemKind.FINISHED, "개", 0, 0);
        item("M101", "용기", ItemKind.MATERIAL, "개", 5000, 20000);
        item("M102", "재료", ItemKind.MATERIAL, "개", 5000, 20000);
        item("M103", "필름", ItemKind.MATERIAL, "개", 5000, 20000);
        item("M104", "종이", ItemKind.MATERIAL, "개", 5000, 20000);
        item("B001", "B제품", ItemKind.FINISHED, "개", 0, 0);
        item("S002", "반제품b", ItemKind.SEMI, "개", 0, 0);
        item("M201", "재료b", ItemKind.MATERIAL, "개", 5000, 0);

        itemService.setPack("A001", new ItemDto.Pack(10, 20, 50));
        itemService.setPack("B001", new ItemDto.Pack(25, 12, 56));
        itemService.setPack("S002", new ItemDto.Pack(0, 300, 56));
        itemService.setPack("M201", new ItemDto.Pack(0, 300, 56));

        bom("A001", line("M101", 1), line("M102", 1), line("M103", 1), line("M104", 1));
        bom("S001", line("M001", 4), line("M002", 16));
        bom("P001", line("S001", 2), line("M003", 1), line("M002", 20));
        bom("B001", line("S002", 1));
        bom("S002", line("M201", 1));
        fondue();
    }

    /** 포장 단위 기준 BOM 예시 (품목코드는 자동 생성) */
    private void fondue() {
        String product = create("퐁듀", ItemKind.FINISHED, "개", 0);
        itemService.setPack(product, new ItemDto.Pack(10, 20, 50));
        bom(product,
                line(create("퐁듀용기", ItemKind.MATERIAL, "개", 20000), 1, 1, BaseUnit.EA),
                line(create("퐁듀인케이스", ItemKind.MATERIAL, "개", 2000), 1, 1, BaseUnit.CASE),
                line(create("퐁듀간지", ItemKind.MATERIAL, "장", 2000), 1, 1, BaseUnit.CASE),
                line(create("퐁듀박스", ItemKind.MATERIAL, "개", 100), 1, 1, BaseUnit.BOX),
                line(create("퐁듀필름", ItemKind.MATERIAL, "롤", 5), 1, 5000, BaseUnit.EA));
    }

    private String create(String name, ItemKind kind, String unit, long qty) {
        String code = itemService.create(new ItemDto.Create(name, kind, unit, BigDecimal.ZERO, "")).code();
        if (qty > 0) {
            stockService.inbound(new StockDto.Inbound(code, PackQty.ofEa(qty), null, "초기 데이터"), Zone.ADMIN);
        }
        return code;
    }

    private void item(String code, String name, ItemKind kind, String unit, long safety, long qty) {
        itemService.register(code, new ItemDto.Create(name, kind, unit, BigDecimal.valueOf(safety), ""));
        if (qty > 0) {
            stockService.inbound(new StockDto.Inbound(code, PackQty.ofEa(qty), null, "초기 데이터"), Zone.ADMIN);
        }
    }

    private BomDto.LineRequest line(String code, long qty) {
        return line(code, qty, 1, BaseUnit.EA);
    }

    private BomDto.LineRequest line(String code, long qty, long baseQty, BaseUnit unit) {
        return new BomDto.LineRequest(code, BigDecimal.valueOf(qty), BigDecimal.valueOf(baseQty), unit);
    }

    private void bom(String parent, BomDto.LineRequest... lines) {
        bomService.save(new BomDto.Save(parent, List.of(lines)));
    }
}
