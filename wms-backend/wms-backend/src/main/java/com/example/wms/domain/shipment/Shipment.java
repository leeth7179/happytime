package com.example.wms.domain.shipment;

import com.example.wms.domain.item.Item;
import com.example.wms.global.error.BusinessException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.*;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Shipment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "item_id")
    private Item item;
    private BigDecimal qty;
    private String destination;
    private String note;
    @Enumerated(EnumType.STRING)
    private ShipmentStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime canceledAt;
    @OneToMany(mappedBy = "shipment", cascade = CascadeType.ALL)
    private List<ShipmentLot> lots = new ArrayList<>();

    public Shipment(Item item, BigDecimal qty, String destination, String note) {
        this.item = item;
        this.qty = qty;
        this.destination = destination == null ? "" : destination;
        this.note = note == null ? "" : note;
        this.status = ShipmentStatus.DONE;
        this.createdAt = LocalDateTime.now();
    }

    public void addLot(LocalDate expiry, BigDecimal amount) { lots.add(new ShipmentLot(this, expiry, amount)); }

    public void cancel() {
        if (status == ShipmentStatus.CANCELED) throw new BusinessException("이미 취소되었습니다");
        status = ShipmentStatus.CANCELED;
        canceledAt = LocalDateTime.now();
    }
}
