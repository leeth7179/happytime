package com.example.wms.domain.shipment;

import com.example.wms.global.common.Expiry;
import com.example.wms.global.common.PackQty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class ShipmentDto {
    private ShipmentDto() {}

    /** lot: AUTO / NONE / yyyy-MM-dd */
    public record LineRequest(@NotBlank String itemCode, @NotNull PackQty qty, String lot) {}
    public record Request(@Size(max = 100) String destination, @Size(max = 300) String note,
                          @NotEmpty List<@Valid LineRequest> lines) {}

    public record Lot(LocalDate expiryDate, BigDecimal qty) {}
    public record Line(String itemCode, String itemName, BigDecimal qty, String qtyLabel, String lot,
                       List<Lot> lots) {
        static Line from(ShipmentLine l) {
            String lot = l.getPickDate() == null ? "AUTO"
                    : Expiry.NONE.equals(l.getPickDate()) ? "NONE" : l.getPickDate().toString();
            return new Line(l.getItem().getCode(), l.getItem().getName(), l.getQty(),
                    l.getItem().format(l.getQty()), lot,
                    l.getLots().stream().map(x -> new Lot(Expiry.toApi(x.getExpiryDate()), x.getQty())).toList());
        }
    }

    public record Response(Long id, LocalDateTime createdAt, LocalDateTime confirmedAt, String destination,
                           String note, ShipmentStatus status, List<Line> lines) {
        public static Response from(Shipment s) {
            return new Response(s.getId(), s.getCreatedAt(), s.getConfirmedAt(), s.getDestination(), s.getNote(),
                    s.getStatus(), s.getLines().stream().map(Line::from).toList());
        }
    }
}
