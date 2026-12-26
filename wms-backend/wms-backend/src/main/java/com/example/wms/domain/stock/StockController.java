package com.example.wms.domain.stock;

import com.example.wms.domain.item.ItemRepository;
import com.example.wms.global.common.Zone;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stock")
@RequiredArgsConstructor
public class StockController {
    private final StockService stockService;
    private final StockExcelService excelService;
    private final StockHistoryRepository historyRepository;
    private final ItemRepository itemRepository;

    @PostMapping("/inbound")
    public void inbound(@Valid @RequestBody StockDto.Inbound req, @RequestHeader("X-Zone") Zone zone) {
        stockService.inbound(req, zone);
    }

    @PostMapping("/waste")
    public void waste(@Valid @RequestBody StockDto.Waste req, @RequestHeader("X-Zone") Zone zone) {
        stockService.waste(req, zone);
    }

    @PostMapping("/adjust")
    public Map<String, Integer> adjust(@Valid @RequestBody StockDto.Adjust req, @RequestHeader("X-Zone") Zone zone) {
        return Map.of("changed", stockService.adjust(req, zone));
    }

    @GetMapping("/history")
    public Map<String, Object> history(HistoryFilter f,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "100") int size) {
        var result = historyRepository.search(f.code(), f.type(), f.start(), f.end(), PageRequest.of(page, size));
        return Map.of("content", result.map(StockDto.History::from).getContent(),
                "totalPages", result.getTotalPages(), "totalElements", result.getTotalElements());
    }

    /** 조회 조건 선택지. 지난 이력을 찾을 수 있게 삭제한 품목도 포함 */
    @GetMapping("/history/options")
    public Map<String, Object> historyOptions() {
        var items = itemRepository.findAll(Sort.by("code")).stream()
                .map(i -> Map.of("code", i.getCode(), "name", i.getName())).toList();
        var types = historyRepository.usedTypes().stream()
                .map(t -> Map.of("value", t.name(), "label", t.getLabel())).toList();
        return Map.of("items", items, "types", types);
    }

    @GetMapping("/excel")
    public ResponseEntity<byte[]> stockExcel() { return file("재고.xlsx", excelService.stock()); }

    @GetMapping("/history/excel")
    public ResponseEntity<byte[]> historyExcel(HistoryFilter f) {
        return file("수불이력.xlsx", excelService.history(f));
    }

    private ResponseEntity<byte[]> file(String name, byte[] body) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(name, StandardCharsets.UTF_8).build().toString())
                .body(body);
    }
}
