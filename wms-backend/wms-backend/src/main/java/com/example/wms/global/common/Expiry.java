package com.example.wms.global.common;

import java.time.LocalDate;

/** API에서는 null = 유통기한 없음, DB에서는 9999-12-31 */
public final class Expiry {
    public static final LocalDate NONE = LocalDate.of(9999, 12, 31);
    private Expiry() {}
    public static LocalDate toDb(LocalDate date) { return date == null ? NONE : date; }
    public static LocalDate toApi(LocalDate date) { return NONE.equals(date) ? null : date; }
    public static boolean isExpired(LocalDate date) { return date.isBefore(LocalDate.now()); }
}
