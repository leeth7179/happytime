package com.example.wms.domain.stock;

import com.example.wms.domain.item.ItemRepository;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockExcelService {
    private final ItemRepository itemRepository;
    private final StockHistoryRepository historyRepository;

    public byte[] stock() {
        var rows = itemRepository.findByDeletedFalseOrderByCode().stream()
                .map(i -> List.<Object>of(i.getCode(), i.getName(), i.getKind().getLabel(),
                        i.getStockQty(), i.getUnit(), i.getSafetyStock())).toList();
        return write("재고", List.of("품목코드", "품명", "구분", "재고", "단위", "안전재고"), rows);
    }

    public byte[] history(HistoryFilter f) {
        var rows = historyRepository.searchAll(f.code(), f.type(), f.start(), f.end()).stream().map(StockDto.History::from)
                .map(h -> List.<Object>of(h.createdAt().toString().replace('T', ' '), h.type(), h.itemName(),
                        h.expiryDate() == null ? "" : h.expiryDate().toString(),
                        h.delta(), h.balance(), h.zone(), h.memo())).toList();
        return write("수불이력", List.of("일시", "유형", "품목", "유통기한", "증감", "재고", "구역", "메모"), rows);
    }

    private byte[] write(String name, List<String> header, List<List<Object>> rows) {
        try (var book = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            Sheet sheet = book.createSheet(name);
            Row head = sheet.createRow(0);
            for (int c = 0; c < header.size(); c++) head.createCell(c).setCellValue(header.get(c));
            for (int r = 0; r < rows.size(); r++) {
                Row row = sheet.createRow(r + 1);
                for (int c = 0; c < rows.get(r).size(); c++) {
                    Object value = rows.get(r).get(c);
                    if (value instanceof Number n) row.createCell(c).setCellValue(n.doubleValue());
                    else row.createCell(c).setCellValue(value.toString());
                }
            }
            book.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
