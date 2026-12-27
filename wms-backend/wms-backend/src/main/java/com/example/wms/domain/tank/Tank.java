package com.example.wms.domain.tank;

import com.example.wms.domain.item.Item;
import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.*;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Tank {
    @Id
    private Integer slot;   // 1~5
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "item_id")
    private Item item;      // null = 비어 있음
    private BigDecimal capacity;

    public Tank(Integer slot) { this.slot = slot; }

    public void change(Item item, BigDecimal capacity) {
        this.item = item;
        this.capacity = capacity;
    }
}
