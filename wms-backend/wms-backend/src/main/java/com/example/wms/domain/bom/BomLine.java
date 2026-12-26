package com.example.wms.domain.bom;

import com.example.wms.domain.item.BaseUnit;
import com.example.wms.domain.item.Item;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import lombok.*;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BomLine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "bom_id")
    private Bom bom;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "child_id")
    private Item child;
    private BigDecimal qty;       // 하위 품목 소요량
    private BigDecimal baseQty;   // 상위 품목 기준 수량
    @Enumerated(EnumType.STRING)
    private BaseUnit baseUnit;    // 상위 품목 기준 단위

    BomLine(Bom bom, Item child, BigDecimal qty, BigDecimal baseQty, BaseUnit baseUnit) {
        this.bom = bom;
        this.child = child;
        this.qty = qty;
        this.baseQty = baseQty;
        this.baseUnit = baseUnit;
    }

    private BigDecimal basis(Item parent) {
        return baseQty.multiply(BigDecimal.valueOf(parent.unitSize(baseUnit)));
    }

    /** 상위 품목 n개를 만드는 데 필요한 하위 수량 */
    public BigDecimal required(Item parent, BigDecimal n) {
        return qty.multiply(n).divide(basis(parent), 4, RoundingMode.HALF_UP);
    }

    /** 하위 재고 usable 로 만들 수 있는 상위 수량 */
    public long producible(Item parent, BigDecimal usable) {
        return usable.multiply(basis(parent)).divide(qty, 0, RoundingMode.FLOOR).longValue();
    }
}
