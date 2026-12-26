package com.example.wms.domain.shipment;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.*;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShipmentLot {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "shipment_id")
    private Shipment shipment;
    private LocalDate expiryDate;
    private BigDecimal qty;

    ShipmentLot(Shipment shipment, LocalDate expiryDate, BigDecimal qty) {
        this.shipment = shipment;
        this.expiryDate = expiryDate;
        this.qty = qty;
    }
}
