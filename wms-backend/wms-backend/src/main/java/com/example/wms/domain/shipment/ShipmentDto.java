package com.example.wms.domain.shipment;

import com.example.wms.global.common.Expiry;
import com.example.wms.global.common.PackQty;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ShipmentDto {
    private ShipmentDto() {}

    public record Request(@NotBlank String itemCode, @NotNull PackQty qty, String lot,
                          @Size(max = 100) String destination, @Size(max = 300) String note) {}

    public record Lot(LocalDate expiryDate, BigDecimal qty) {}

    public record Response(Long id, LocalDateTime createdAt, String itemCode, String itemName, BigDecimal qty,
                           String qtyLabel, List<Lot> lots, String destination, String note, ShipmentStatus status) {
        public static Response from(Shipment s) {
            return new Response(s.getId(), s.getCreatedAt(), s.getItem().getCode(), s.getItem().getName(),
                    s.getQty(), s.getItem().format(s.getQty()),
                    s.getLots().stream().map(l -> new Lot(Expiry.toApi(l.getExpiryDate()), l.getQty())).toList(),
                    s.getDestination(), s.getNote(), s.getStatus());
        }
    }
}
