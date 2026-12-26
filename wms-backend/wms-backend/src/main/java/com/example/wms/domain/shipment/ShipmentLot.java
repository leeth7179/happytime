package com.example.wms.domain.shipment;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.*;

/** 확정 때 실제로 빠진 유통기한별 수량 (취소 시 원복용) */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShipmentLot {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "line_id")
    private ShipmentLine line;
    private LocalDate expiryDate;
    private BigDecimal qty;

    ShipmentLot(ShipmentLine line, LocalDate expiryDate, BigDecimal qty) {
        this.line = line;
        this.expiryDate = expiryDate;
        this.qty = qty;
    }
}
