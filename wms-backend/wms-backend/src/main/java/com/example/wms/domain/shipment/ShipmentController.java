package com.example.wms.domain.shipment;

import com.example.wms.global.common.Zone;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/shipments")
@RequiredArgsConstructor
public class ShipmentController {
    private final ShipmentService shipmentService;

    @GetMapping
    public List<ShipmentDto.Response> list() { return shipmentService.list(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShipmentDto.Response ship(@Valid @RequestBody ShipmentDto.Request req,
                                     @RequestHeader("X-Zone") Zone zone) {
        return shipmentService.ship(req, zone);
    }

    @PostMapping("/{id}/cancel")
    public void cancel(@PathVariable Long id, @RequestHeader("X-Zone") Zone zone) {
        shipmentService.cancel(id, zone);
    }
}
