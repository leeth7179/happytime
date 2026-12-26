package com.example.wms.domain.stock;

import com.example.wms.global.common.Expiry;
import com.example.wms.global.error.BusinessException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** 요청값: null 또는 "AUTO"(빠른 순), "NONE"(유통기한 없음), "yyyy-MM-dd". expiryDate == null 이면 자동 */
public record LotSelection(LocalDate expiryDate) {
    public static LotSelection parse(String value) {
        if (value == null || value.isBlank() || value.equals("AUTO")) return new LotSelection(null);
        if (value.equals("NONE")) return new LotSelection(Expiry.NONE);
        try {
            return new LotSelection(LocalDate.parse(value));
        } catch (DateTimeParseException e) {
            throw new BusinessException("유통기한 형식이 잘못되었습니다");
        }
    }
    public boolean isAuto() { return expiryDate == null; }
}
