package com.namechecking;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public final class NameValidator {
    private NameValidator() {}

    public static ValidationResult validate(RuleDefinition rule, String input) {
        List<String> messages = new ArrayList<>();
        String v = input == null ? "" : input.trim();

        if (v.isEmpty()) {
            messages.add("입력이 비어있습니다.");
            return ValidationResult.failure(messages);
        }

        if (rule.minLen() != null && v.length() < rule.minLen()) {
            messages.add("길이가 너무 짧습니다. (현재 " + v.length() + ", 최소 " + rule.minLen() + ")");
        }
        if (rule.maxLen() != null && v.length() > rule.maxLen()) {
            messages.add("길이가 너무 깁니다. (현재 " + v.length() + ", 최대 " + rule.maxLen() + ")");
        }

        if (rule.forbiddenWords() != null && !rule.forbiddenWords().isEmpty()) {
            String lower = v.toLowerCase(Locale.ROOT);
            for (String w : rule.forbiddenWords()) {
                if (w != null && !w.isBlank() && lower.contains(w)) {
                    messages.add("금칙어가 포함되어 있습니다: '" + w + "'");
                }
            }
        }

        if (rule.regex() != null && !rule.regex().isBlank()) {
            try {
                Pattern p = Pattern.compile(rule.regex());
                if (!p.matcher(v).matches()) {
                    messages.add("정규식 패턴과 일치하지 않습니다.");
                }
            } catch (PatternSyntaxException e) {
                messages.add("규칙 정규식이 잘못되었습니다: " + e.getDescription());
            }
        } else {
            messages.add("규칙에 regex가 없습니다.");
        }

        if (messages.isEmpty()) {
            return ValidationResult.success();
        }
        return ValidationResult.failure(messages);
    }
}

