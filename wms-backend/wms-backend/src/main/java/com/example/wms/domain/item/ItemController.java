package com.example.wms.domain.item;

import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/items")
@RequiredArgsConstructor
public class ItemController {
    private final ItemService itemService;
    private final ItemExcelService excelService;

    @GetMapping
    public List<ItemDto.Response> list() { return itemService.list(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ItemDto.Response create(@Valid @RequestBody ItemDto.Create req) { return itemService.create(req); }

    @PutMapping("/{code}")
    public ItemDto.Response update(@PathVariable String code, @Valid @RequestBody ItemDto.Update req) {
        return itemService.update(code, req);
    }

    @PutMapping("/{code}/pack")
    public ItemDto.Response pack(@PathVariable String code, @RequestBody ItemDto.Pack req) {
        return itemService.setPack(code, req);
    }

    @DeleteMapping("/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String code) { itemService.delete(code); }

    @PostMapping("/excel")
    public Map<String, Integer> upload(@RequestParam("file") MultipartFile file) throws IOException {
        return Map.of("count", excelService.upload(file.getInputStream()));
    }
}
