package com.example.wms.domain.bom;

import com.example.wms.domain.item.BaseUnit;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public final class BomDto {
    private BomDto() {}

    public record LineRequest(@NotBlank String childCode,
                              @NotNull @Positive @Digits(integer = 12, fraction = 4) BigDecimal qty,
                              @Positive @Digits(integer = 12, fraction = 4) BigDecimal baseQty,  // 생략 시 1
                              BaseUnit baseUnit) {}                                             // 생략 시 EA
    public record Save(@NotBlank String parentCode, @NotEmpty List<@Valid LineRequest> lines) {}

    public record Line(String childCode, String childName, String unit, BigDecimal qty,
                       BigDecimal baseQty, BaseUnit baseUnit) {}
    public record Response(Long id, String parentCode, String parentName, int version, boolean active,
                           List<Line> lines) {
        public static Response from(Bom b) {
            return new Response(b.getId(), b.getParent().getCode(), b.getParent().getName(), b.getVersion(),
                    b.isActive(), b.getLines().stream()
                    .map(l -> new Line(l.getChild().getCode(), l.getChild().getName(), l.getChild().getUnit(),
                            l.getQty(), l.getBaseQty(), l.getBaseUnit())).toList());
        }
    }

    public record Tree(String code, String name, String unit, BigDecimal qty, BigDecimal baseQty,
                       BaseUnit baseUnit, List<Tree> children) {}
}
