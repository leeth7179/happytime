package com.example.wms.domain.item;

import java.util.Arrays;
import java.util.Optional;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ItemKind {
    MATERIAL("자재"), SEMI("반제품"), FINISHED("완제품");
    private final String label;

    public static Optional<ItemKind> fromLabel(String label) {
        return Arrays.stream(values()).filter(k -> k.label.equals(label)).findFirst();
    }
}
