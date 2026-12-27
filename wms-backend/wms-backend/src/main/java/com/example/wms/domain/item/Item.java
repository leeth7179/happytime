package com.example.wms.domain.item;

import com.example.wms.global.common.PackQty;
import com.example.wms.global.error.BusinessException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import lombok.*;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Item {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String code;
    private String name;
    @Enumerated(EnumType.STRING)
    private ItemKind kind;
    private String unit;
    private BigDecimal safetyStock;
    private BigDecimal stockQty;
    private Integer caseQty;    // 케이스당 개수 (0 = 케이스 없음)
    private Integer boxQty;     // 박스당 케이스 수 (케이스 없으면 개수)
    private Integer palletQty;  // 파레트당 박스 수
    private boolean deleted;
    private String note = "";

    public Item(String code, String name, ItemKind kind, String unit, BigDecimal safetyStock) {
        this.code = code;
        this.stockQty = BigDecimal.ZERO;
        update(name, kind, unit, safetyStock);
    }

    public void update(String name, ItemKind kind, String unit, BigDecimal safetyStock) {
        this.name = name;
        this.kind = kind;
        this.unit = unit == null || unit.isBlank() ? "개" : unit.trim();
        this.safetyStock = safetyStock == null ? BigDecimal.ZERO : safetyStock;
    }

    public void changeNote(String note) {
        this.note = note == null ? "" : note.trim();
    }

    public void setPack(int caseQty, int boxQty, int palletQty) {
        if (caseQty < 0 || boxQty < 1 || palletQty < 1) {
            throw new BusinessException("박스와 파레트 수량은 1 이상의 정수로 입력하세요");
        }
        this.caseQty = caseQty;
        this.boxQty = boxQty;
        this.palletQty = palletQty;
    }

    public void changeStock(BigDecimal delta) { stockQty = stockQty.add(delta); }
    public void delete() { deleted = true; }
    public boolean hasPack() { return boxQty != null; }

    /** [파레트, 박스, 케이스, 개] 하나가 몇 개인지. 0 = 사용 불가 */
    private long[] sizes() {
        if (!hasPack()) return new long[]{0, 0, 0, 1};
        long box = (long) Math.max(caseQty, 1) * boxQty;
        return new long[]{box * palletQty, box, caseQty, 1};
    }

    /** 기준 단위 하나가 몇 개인지. 0 = 이 품목에 없는 단위 */
    public long unitSize(BaseUnit unit) {
        return switch (unit) {
            case EA -> 1;
            case CASE -> sizes()[2];
            case BOX -> sizes()[1];
            case PALLET -> sizes()[0];
        };
    }

    /** 입고·출고 등은 정수만, 실사는 소수 허용(wholeOnly=false) */
    public BigDecimal toBaseQty(PackQty pack, boolean wholeOnly) {
        long[] sizes = sizes();
        BigDecimal[] counts = pack.toArray();
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < counts.length; i++) {
            BigDecimal n = counts[i];
            if (n == null || n.signum() == 0) continue;
            if (n.signum() < 0 || (wholeOnly && n.stripTrailingZeros().scale() > 0)) {
                throw new BusinessException("수량은 0 이상의 정수로 입력하세요");
            }
            if (sizes[i] == 0) throw new BusinessException("포장 단위가 없는 품목은 개 칸에 입력하세요");
            total = total.add(n.multiply(BigDecimal.valueOf(sizes[i])));
        }
        return total.setScale(4, RoundingMode.HALF_UP);
    }

    /** 예: "2파레트 3박스 5개" */
    public String format(BigDecimal qty) {
        if (!hasPack()) return qty.stripTrailingZeros().toPlainString() + unit;
        if (qty.signum() < 0) return "-" + format(qty.negate());
        String[] names = {"파레트", "박스", "케이스", "개"};
        long[] sizes = sizes();
        var parts = new ArrayList<String>();
        BigDecimal left = qty;
        for (int i = 0; i < sizes.length; i++) {
            if (sizes[i] == 0) continue;
            BigDecimal size = BigDecimal.valueOf(sizes[i]);
            BigDecimal k = i == 3 ? left : left.divideToIntegralValue(size);
            if (k.signum() > 0) {
                parts.add(k.stripTrailingZeros().toPlainString() + names[i]);
                left = left.subtract(k.multiply(size));
            }
        }
        return parts.isEmpty() ? "0개" : String.join(" ", parts);
    }
}
