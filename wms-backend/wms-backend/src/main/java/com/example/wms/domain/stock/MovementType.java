package com.example.wms.domain.stock;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum MovementType {
    INBOUND("입고"), ADJUST("실사 조정"), WASTE("불량·폐기"),
    PRODUCE_CONSUME("생산 차감"), PRODUCE_COMPLETE("생산 완료"), PRODUCE_CANCEL("생산 취소"),
    WIP_SEND("생산구역 반출"), WIP_RETURN("생산구역 복귀"),
    SHIP("출고"), SHIP_CANCEL("출고 취소");
    private final String label;
}
