package com.example.wms.domain.wip;

import com.example.wms.domain.item.Item;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.*;

/** 생산구역에 올라가 있는 재고 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WipLot {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "item_id")
    private Item item;
    private LocalDate expiryDate;
    private BigDecimal qty;

    public WipLot(Item item, LocalDate expiryDate) {
        this.item = item;
        this.expiryDate = expiryDate;
        this.qty = BigDecimal.ZERO;
    }
    public void add(BigDecimal delta) { qty = qty.add(delta); }
}
