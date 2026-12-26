package com.example.wms.domain.item;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.HashMap;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.wms.global.error.BusinessException;

@Service
@RequiredArgsConstructor
public class ItemExcelService {
    private final ItemRepository itemRepository;
    private final ItemService itemService;

    /** 첫 줄 제목: 품명, 구분, 단위, 안전재고, 메모. 잘못된 행과 이미 있는 품명은 건너뛴다 */
    @Transactional
    public int upload(InputStream in) {
        try (Workbook book = WorkbookFactory.create(in)) {
            Sheet sheet = book.getSheetAt(0);
            DataFormatter fmt = new DataFormatter();
            var columns = new HashMap<String, Integer>();
            Row header = sheet.getRow(sheet.getFirstRowNum());
            if (header == null) throw new BusinessException("빈 파일입니다");
            header.forEach(c -> columns.put(fmt.formatCellValue(c).trim(), c.getColumnIndex()));
            int count = 0;
            for (Row row : sheet) {
                if (row.getRowNum() == header.getRowNum()) continue;
                java.util.function.Function<String, String> cell = title -> columns.containsKey(title)
                        ? fmt.formatCellValue(row.getCell(columns.get(title))).trim() : "";
                String name = cell.apply("품명");
                var kind = ItemKind.fromLabel(cell.apply("구분"));
                if (name.isEmpty() || kind.isEmpty() || itemRepository.existsByNameAndDeletedFalse(name)) continue;
                String note = cell.apply("메모");
                itemService.create(new ItemDto.Create(name, kind.get(), cell.apply("단위"),
                        number(cell.apply("안전재고")), note.substring(0, Math.min(note.length(), 300))));
                count++;
            }
            return count;
        } catch (IOException | IllegalArgumentException e) {
            throw new BusinessException("엑셀 파일을 읽지 못했습니다");
        }
    }

    private BigDecimal number(String text) {
        try {
            BigDecimal n = new BigDecimal(text.replace(",", ""));
            return n.signum() < 0 ? BigDecimal.ZERO : n;
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
