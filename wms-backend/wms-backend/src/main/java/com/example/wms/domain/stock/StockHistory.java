package com.example.wms.domain.stock;

import com.example.wms.domain.item.Item;
import com.example.wms.global.common.Zone;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.*;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private LocalDateTime createdAt;
    @Enumerated(EnumType.STRING)
    private MovementType type;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "item_id")
    private Item item;
    private LocalDate expiryDate;
    private BigDecimal delta;
    private BigDecimal balance;
    @Enumerated(EnumType.STRING)
    private Zone zone;
    private String memo;

    public StockHistory(MovementType type, Item item, LocalDate expiryDate, BigDecimal delta, Zone zone, String memo) {
        this.createdAt = LocalDateTime.now();
        this.type = type;
        this.item = item;
        this.expiryDate = expiryDate;
        this.delta = delta;
        this.balance = item.getStockQty();
        this.zone = zone;
        this.memo = memo == null ? "" : memo;
    }
}
