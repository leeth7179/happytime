package com.example.wms.domain.item;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public final class ItemDto {
    private ItemDto() {}

    public record Create(@NotBlank @Size(max = 100) String name,
                         @NotNull ItemKind kind, @Size(max = 10) String unit, @PositiveOrZero BigDecimal safetyStock,
                         @Size(max = 300) String note) {}

    public record Update(@NotBlank @Size(max = 100) String name, @NotNull ItemKind kind,
                         @Size(max = 10) String unit, @PositiveOrZero BigDecimal safetyStock,
                         @Size(max = 300) String note) {}

    public record Pack(int caseQty, int boxQty, int palletQty) {}

    public record Response(String code, String name, ItemKind kind, String kindLabel, String unit,
                           BigDecimal safetyStock, BigDecimal stockQty, String stockLabel,
                           Integer caseQty, Integer boxQty, Integer palletQty, String note) {
        public static Response from(Item i) {
            return new Response(i.getCode(), i.getName(), i.getKind(), i.getKind().getLabel(), i.getUnit(),
                    i.getSafetyStock(), i.getStockQty(), i.format(i.getStockQty()),
                    i.getCaseQty(), i.getBoxQty(), i.getPalletQty(), i.getNote());
        }
    }
}
