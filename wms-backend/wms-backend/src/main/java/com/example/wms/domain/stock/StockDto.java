package com.example.wms.domain.stock;

import com.example.wms.global.common.Expiry;
import com.example.wms.global.common.PackQty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class StockDto {
    private StockDto() {}

    public record Inbound(@NotBlank String itemCode, @NotNull PackQty qty, LocalDate expiryDate,
                          @Size(max = 500) String memo) {}

    public record Waste(@NotBlank String itemCode, @NotNull PackQty qty, String lot, @Size(max = 500) String memo) {}

    /** qty = 실제로 센 남은 수량 */
    public record AdjustRow(@NotBlank String itemCode, LocalDate expiryDate, @NotNull PackQty qty,
                            @Size(max = 500) String memo) {}

    public record Adjust(@NotEmpty List<@Valid AdjustRow> rows) {}

    public record History(LocalDateTime createdAt, String type, String itemCode, String itemName,
                          LocalDate expiryDate, BigDecimal delta, BigDecimal balance, String zone, String memo) {
        public static History from(StockHistory h) {
            return new History(h.getCreatedAt(), h.getType().getLabel(), h.getItem().getCode(), h.getItem().getName(),
                    Expiry.toApi(h.getExpiryDate()), h.getDelta(), h.getBalance(), h.getZone().getLabel(), h.getMemo());
        }
    }
}
