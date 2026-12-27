package com.example.wms.domain.production;

import com.example.wms.global.common.Expiry;
import com.example.wms.global.common.PackQty;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ProductionDto {
    private ProductionDto() {}

    public record Request(@NotBlank String itemCode, @NotNull PackQty qty, LocalDate expiryDate,
                          @Size(max = 200) String memo) {}   // 자재 부족 시 필수

    public record Need(String itemCode, String itemName, BigDecimal required, BigDecimal usable, BigDecimal shortage) {}
    public record Preview(BigDecimal qty, BigDecimal newQty, BigDecimal reusedQty, List<Need> materials) {}

    public record Simulate(@NotBlank String itemCode, @NotNull PackQty qty) {}
    public record SimRow(int depth, String itemCode, String itemName, String unit, BigDecimal required,
                         BigDecimal have, BigDecimal shortage) {}

    /** now = 지금 재고로, total = 반제품까지 만들면 */
    public record Capacity(String itemCode, String itemName, long now, String nowLabel, long total, String totalLabel) {}

    public record Response(Long id, LocalDateTime createdAt, String itemCode, String itemName, BigDecimal qty,
                           String qtyLabel, BigDecimal reusedQty, LocalDate expiryDate, String note, ProductionStatus status) {
        public static Response from(Production p) {
            return new Response(p.getId(), p.getCreatedAt(), p.getItem().getCode(), p.getItem().getName(),
                    p.getQty(), p.getItem().format(p.getQty()), p.getReusedQty(),
                    Expiry.toApi(p.getExpiryDate()), p.getNote(), p.getStatus());
        }
    }
}
