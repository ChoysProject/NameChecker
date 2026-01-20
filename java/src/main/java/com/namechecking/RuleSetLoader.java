package com.namechecking;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

public final class RuleSetLoader {
    private RuleSetLoader() {}

    /**
     * properties 포맷:
     * - rule.<key>.name
     * - rule.<key>.regex
     * - rule.<key>.minLen / maxLen
     * - rule.<key>.forbidden (comma-separated)
     * - rule.<key>.example / description
     */
    public static RuleSet load(Path path) throws IOException {
        Properties props = new Properties();
        // 기본 Properties.load(InputStream)는 ISO-8859-1 기반이라 한글이 깨질 수 있음
        // 내부망 규칙 파일은 UTF-8로 관리하는 것이 편하므로 Reader(UTF-8)로 로딩
        try (var reader = new InputStreamReader(Files.newInputStream(path), StandardCharsets.UTF_8)) {
            props.load(reader);
        }

        Set<String> keys = extractRuleKeys(props);
        List<RuleDefinition> rules = new ArrayList<>();

        for (String key : keys) {
            String base = "rule." + key + ".";
            String name = trimToNull(props.getProperty(base + "name"));
            String regex = trimToNull(props.getProperty(base + "regex"));
            Integer minLen = parseIntOrNull(trimToNull(props.getProperty(base + "minLen")));
            Integer maxLen = parseIntOrNull(trimToNull(props.getProperty(base + "maxLen")));
            List<String> forbidden = parseCsvLower(trimToNull(props.getProperty(base + "forbidden")));
            String example = trimToNull(props.getProperty(base + "example"));
            String description = trimToNull(props.getProperty(base + "description"));

            // regex는 필수로 취급
            if (regex == null) {
                continue;
            }

            rules.add(new RuleDefinition(
                    key,
                    name != null ? name : key,
                    regex,
                    minLen,
                    maxLen,
                    forbidden,
                    example,
                    description
            ));
        }

        // 표시 순서 안정화(키 기준)
        rules.sort(Comparator.comparing(RuleDefinition::key));
        return new RuleSet(Collections.unmodifiableList(rules));
    }

    private static Set<String> extractRuleKeys(Properties props) {
        Set<String> keys = new HashSet<>();
        for (String k : props.stringPropertyNames()) {
            // rule.<key>.<field>
            if (!k.startsWith("rule.")) continue;
            String rest = k.substring("rule.".length());
            int dot = rest.indexOf('.');
            if (dot <= 0) continue;
            String key = rest.substring(0, dot).trim();
            if (!key.isEmpty()) keys.add(key);
        }
        return keys;
    }

    private static Integer parseIntOrNull(String s) {
        if (s == null) return null;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static List<String> parseCsvLower(String csv) {
        if (csv == null) return List.of();
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(x -> !x.isEmpty())
                .map(x -> x.toLowerCase(Locale.ROOT))
                .distinct()
                .collect(Collectors.toUnmodifiableList());
    }

    private static String trimToNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}

