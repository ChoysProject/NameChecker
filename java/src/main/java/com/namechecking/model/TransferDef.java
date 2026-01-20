package com.namechecking.model;

public record TransferDef(String key, String label) {
    @Override
    public String toString() {
        return label;
    }
}

