package com.example.wms.domain.bom;

import com.example.wms.domain.item.BaseUnit;
import com.example.wms.domain.item.Item;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.*;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Bom {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "parent_id")
    private Item parent;
    private int version;
    private boolean active;
    @OneToMany(mappedBy = "bom", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<BomLine> lines = new ArrayList<>();

    public Bom(Item parent, int version) {
        this.parent = parent;
        this.version = version;
        this.active = true;
    }
    public void addLine(Item child, BigDecimal qty, BigDecimal baseQty, BaseUnit baseUnit) {
        lines.add(new BomLine(this, child, qty, baseQty, baseUnit));
    }
    public void activate() { active = true; }
    public void deactivate() { active = false; }
}
