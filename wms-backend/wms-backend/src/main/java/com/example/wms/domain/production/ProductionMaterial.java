package com.example.wms.domain.production;

import com.example.wms.domain.item.Item;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.*;

/** 생산에 실제로 사용한 유통기한별 자재 (취소 시 원복용) */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductionMaterial {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "production_id")
    private Production production;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "item_id")
    private Item item;
    private LocalDate expiryDate;
    private BigDecimal qty;

    ProductionMaterial(Production production, Item item, LocalDate expiryDate, BigDecimal qty) {
        this.production = production;
        this.item = item;
        this.expiryDate = expiryDate;
        this.qty = qty;
    }
}
