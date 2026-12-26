package com.example.wms.domain.stock;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;

/** 쿼리 파라미터. from, to 는 그 날짜를 포함하며 모두 선택 */
public record HistoryFilter(String itemCode, MovementType type,
                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    public String code() { return itemCode == null || itemCode.isBlank() ? null : itemCode; }
    public LocalDateTime start() { return (from == null ? LocalDate.of(2000, 1, 1) : from).atStartOfDay(); }
    public LocalDateTime end() { return (to == null ? LocalDate.of(9999, 1, 1) : to.plusDays(1)).atStartOfDay(); }
}
