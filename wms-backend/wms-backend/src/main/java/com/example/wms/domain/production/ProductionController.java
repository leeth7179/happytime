package com.example.wms.domain.production;

import com.example.wms.global.common.Zone;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/productions")
@RequiredArgsConstructor
public class ProductionController {
    private final ProductionService productionService;

    @GetMapping
    public List<ProductionDto.Response> list() { return productionService.list(); }

    @GetMapping("/capacity")
    public List<ProductionDto.Capacity> capacity() { return productionService.capacity(); }

    @PostMapping("/simulate")
    public List<ProductionDto.SimRow> simulate(@Valid @RequestBody ProductionDto.Simulate req) {
        return productionService.simulateRows(req);
    }

    @PostMapping("/preview")
    public ProductionDto.Preview preview(@Valid @RequestBody ProductionDto.Request req) {
        return productionService.preview(req);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductionDto.Response complete(@Valid @RequestBody ProductionDto.Request req,
                                           @RequestHeader("X-Zone") Zone zone) {
        return productionService.complete(req, zone);
    }

    @PostMapping("/{id}/cancel")
    public void cancel(@PathVariable Long id, @RequestHeader("X-Zone") Zone zone) {
        productionService.cancel(id, zone);
    }
}
