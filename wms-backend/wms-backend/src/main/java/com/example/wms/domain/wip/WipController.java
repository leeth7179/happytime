package com.example.wms.domain.wip;

import com.example.wms.global.common.PackQty;
import com.example.wms.global.common.Zone;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wip")
@RequiredArgsConstructor
public class WipController {
    private final WipService wipService;

    public record SendRequest(@NotBlank String itemCode, @NotNull PackQty qty, String lot) {}
    public record ReturnRequest(@NotBlank String itemCode, LocalDate expiryDate) {}

    @GetMapping
    public List<WipService.Response> list() { return wipService.list(); }

    @PostMapping("/send")
    public void send(@Valid @RequestBody SendRequest req, @RequestHeader("X-Zone") Zone zone) {
        wipService.send(req.itemCode(), req.qty(), req.lot(), zone);
    }

    @PostMapping("/return")
    public void giveBack(@Valid @RequestBody ReturnRequest req, @RequestHeader("X-Zone") Zone zone) {
        wipService.giveBack(req.itemCode(), req.expiryDate(), zone);
    }
}
