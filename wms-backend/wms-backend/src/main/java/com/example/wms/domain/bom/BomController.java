package com.example.wms.domain.bom;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/boms")
@RequiredArgsConstructor
public class BomController {
    private final BomService bomService;

    @GetMapping
    public List<BomDto.Response> list() { return bomService.list(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BomDto.Response save(@Valid @RequestBody BomDto.Save req) { return bomService.save(req); }

    @PostMapping("/{id}/activate")
    public void activate(@PathVariable Long id) { bomService.activate(id); }

    @PostMapping("/{id}/deactivate")
    public void deactivate(@PathVariable Long id) { bomService.deactivate(id); }

    @GetMapping("/tree/{itemCode}")
    public BomDto.Tree tree(@PathVariable String itemCode) { return bomService.tree(itemCode); }
}
