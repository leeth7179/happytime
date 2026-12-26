package com.example.wms.global.common;

import java.math.BigDecimal;

/** 화면의 파레트/박스/케이스/개 입력칸. 비운 칸은 null */
public record PackQty(BigDecimal pallet, BigDecimal box, BigDecimal cases, BigDecimal ea) {
    public BigDecimal[] toArray() { return new BigDecimal[]{pallet, box, cases, ea}; }
    public static PackQty ofEa(long n) { return new PackQty(null, null, null, BigDecimal.valueOf(n)); }
}
