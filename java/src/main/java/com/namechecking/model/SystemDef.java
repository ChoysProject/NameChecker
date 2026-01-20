package com.namechecking.model;

public record SystemDef(String code, String name) {
    @Override
    public String toString() {
        // 콤보박스 표시용: 코어(COR)
        return name + "(" + code + ")";
    }
}

