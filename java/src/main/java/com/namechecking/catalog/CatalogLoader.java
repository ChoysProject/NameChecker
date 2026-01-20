package com.namechecking.catalog;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

public final class CatalogLoader {
    private CatalogLoader() {}

    public static Map<String, String> loadKeyValueProperties(Path file, String prefix) {
        try {
            Properties p = new Properties();
            try (var r = new InputStreamReader(Files.newInputStream(file), StandardCharsets.UTF_8)) {
                p.load(r);
            }

            Map<String, String> out = new LinkedHashMap<>();
            for (String k : p.stringPropertyNames()) {
                if (!k.startsWith(prefix)) continue;
                String key = k.substring(prefix.length()).trim();
                String val = p.getProperty(k);
                if (key.isEmpty()) continue;
                if (val == null) continue;
                out.put(key, val.trim());
            }
            return out;
        } catch (Exception e) {
            return Map.of();
        }
    }
}

