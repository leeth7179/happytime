package com.example.wms.global.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Zone {
    MATERIAL("자재창고"), PRODUCTION("생산구역"), SHIPPING("출고장"), ADMIN("관리자");
    private final String label;
}
