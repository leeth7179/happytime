package com.example.wms.domain.tank;

import com.example.wms.global.common.Zone;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tanks")
@RequiredArgsConstructor
public class TankController {
    private final TankService tankService;

    public record ChangeRequest(String itemCode, @NotNull @Positive BigDecimal capacity) {}

    @GetMapping
    public List<TankService.Response> list() { return tankService.list(); }

    @PutMapping("/{slot}")
    public void change(@PathVariable int slot, @Valid @RequestBody ChangeRequest req,
                       @RequestHeader("X-Zone") Zone zone) {
        tankService.change(slot, req.itemCode(), req.capacity(), zone);
    }
}
