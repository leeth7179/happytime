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

/** 출고장: 예약(RESERVED) → 확정(DONE) → 취소(CANCELED) */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Shipment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String destination;
    private String note;
    @Enumerated(EnumType.STRING)
    private ShipmentStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime confirmedAt;
    private LocalDateTime canceledAt;
    @OneToMany(mappedBy = "shipment", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ShipmentLine> lines = new ArrayList<>();

    public static Shipment reservation() {
        Shipment s = new Shipment();
        s.status = ShipmentStatus.RESERVED;
        s.createdAt = LocalDateTime.now();
        return s;
    }

    public void changeHeader(String destination, String note) {
        this.destination = destination == null ? "" : destination.trim();
        this.note = note == null ? "" : note.trim();
    }

    public void addLine(Item item, BigDecimal qty, LocalDate pickDate) {
        lines.add(new ShipmentLine(this, item, qty, pickDate));
    }

    public void require(ShipmentStatus expected) {
        if (status != expected) throw new BusinessException("이미 처리된 출고장입니다. 새로고침하세요");
    }

    public void confirm() {
        status = ShipmentStatus.DONE;
        confirmedAt = LocalDateTime.now();
    }

    public void cancel() {
        status = ShipmentStatus.CANCELED;
        canceledAt = LocalDateTime.now();
    }
}
