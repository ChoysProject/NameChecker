package com.namechecking;

import java.util.List;

public record RuleDefinition(
        String key,
        String displayName,
        String regex,
        Integer minLen,
        Integer maxLen,
        List<String> forbiddenWords,
        String example,
        String description
) {
    @Override
    public String toString() {
        // JComboBox 표시용
        return displayName != null && !displayName.isBlank() ? displayName : key;
    }
}

