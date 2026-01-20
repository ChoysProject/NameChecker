package com.namechecking;

import java.util.List;

public record ValidationResult(boolean ok, List<String> messages) {
    public static ValidationResult success() {
        return new ValidationResult(true, List.of());
    }

    public static ValidationResult failure(List<String> messages) {
        return new ValidationResult(false, List.copyOf(messages));
    }
}

