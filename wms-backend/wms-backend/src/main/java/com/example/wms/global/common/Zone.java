package com.example.wms.global.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Zone {
    WAREHOUSE("창고"), PRODUCTION("생산"), ADMIN("관리자"),
    // 이전 수불 이력 표시용. 새로 입장할 수는 없다
    MATERIAL("자재창고"), SHIPPING("출고장");
    private final String label;
}
