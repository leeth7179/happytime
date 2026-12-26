package com.example.wms.domain.bom;

import com.example.wms.domain.item.Item;
import jakarta.persistence.*;
import java.math.BigDecimal;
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
    private BigDecimal qty;

    BomLine(Bom bom, Item child, BigDecimal qty) {
        this.bom = bom;
        this.child = child;
        this.qty = qty;
    }
}
