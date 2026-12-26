package com.example.wms.domain.stock;

import com.example.wms.domain.item.Item;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.*;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockLot {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "item_id")
    private Item item;
    private LocalDate expiryDate;
    private BigDecimal qty;

    public StockLot(Item item, LocalDate expiryDate) {
        this.item = item;
        this.expiryDate = expiryDate;
        this.qty = BigDecimal.ZERO;
    }
    public void add(BigDecimal delta) { qty = qty.add(delta); }
}
