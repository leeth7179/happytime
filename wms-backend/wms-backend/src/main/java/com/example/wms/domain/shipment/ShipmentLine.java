package com.example.wms.domain.shipment;

import com.example.wms.domain.item.Item;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.*;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShipmentLine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "shipment_id")
    private Shipment shipment;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "item_id")
    private Item item;
    private BigDecimal qty;
    private LocalDate pickDate;   // null = 자동(빠른 순), 9999-12-31 = 유통기한 없음
    @OneToMany(mappedBy = "line", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ShipmentLot> lots = new ArrayList<>();

    ShipmentLine(Shipment shipment, Item item, BigDecimal qty, LocalDate pickDate) {
        this.shipment = shipment;
        this.item = item;
        this.qty = qty;
        this.pickDate = pickDate;
    }

    public void addLot(LocalDate expiry, BigDecimal amount) { lots.add(new ShipmentLot(this, expiry, amount)); }
}
