package com.example.wms.domain.production;

import com.example.wms.domain.bom.Bom;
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
public class Production {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "item_id")
    private Item item;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "bom_id")
    private Bom bom;
    private BigDecimal qty;
    private BigDecimal reusedQty;
    private LocalDate expiryDate;
    private String note = "";
    @Enumerated(EnumType.STRING)
    private ProductionStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime canceledAt;
    @OneToMany(mappedBy = "production", cascade = CascadeType.ALL)
    private List<ProductionMaterial> materials = new ArrayList<>();

    public Production(Item item, Bom bom, BigDecimal qty, BigDecimal reusedQty, LocalDate expiryDate) {
        this.item = item;
        this.bom = bom;
        this.qty = qty;
        this.reusedQty = reusedQty;
        this.expiryDate = expiryDate;
        this.status = ProductionStatus.DONE;
        this.createdAt = LocalDateTime.now();
    }

    public void changeNote(String note) { this.note = note; }

    public void addMaterial(Item material, LocalDate expiry, BigDecimal amount) {
        materials.add(new ProductionMaterial(this, material, expiry, amount));
    }

    public void cancel() {
        if (status == ProductionStatus.CANCELED) throw new BusinessException("이미 취소되었습니다");
        status = ProductionStatus.CANCELED;
        canceledAt = LocalDateTime.now();
    }
}
