package com.namechecking.validate;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class BatchDeferredFreeTextValidator {
    private BatchDeferredFreeTextValidator() {}

    // 시스템 토큰: 코어(COR)
    private static final Pattern SYS = Pattern.compile("([^()\\s]+)\\(([A-Za-z0-9가-힣_-]+)\\)");
    private static final Pattern BRACKET = Pattern.compile("^\\[(배치|디퍼드)\\]");

    public static ValidationReport validate(
            String input,
            Map<String, String> systemCodeToName,
            Set<String> allowedTransfers
    ) {
        String s = input == null ? "" : input;
        List<String> msgs = new ArrayList<>();
        List<Highlight> hs = new ArrayList<>();
        boolean ok = true;

        if (s.isBlank()) {
            return new ValidationReport(false, s, List.of(), List.of("입력이 비어있습니다."));
        }

        // [배치]/[디퍼드] 검사 + 뒤 공백 금지
        Matcher bm = BRACKET.matcher(s);
        if (!bm.find()) {
            ok = false;
            msgs.add("[배치] 또는 [디퍼드] 로 시작해야 합니다.");
            // 가능한 위치(앞 4글자) 빨간 표시
            hs.add(new Highlight(0, Math.min(4, s.length()), "시작 구분([배치]/[디퍼드]) 필요"));
        } else {
            int end = bm.end();
            if (end < s.length() && Character.isWhitespace(s.charAt(end))) {
                ok = false;
                // ']' 바로 뒤의 공백만 강조
                int wsEnd = end + 1;
                while (wsEnd < s.length() && Character.isWhitespace(s.charAt(wsEnd))) wsEnd++;
                hs.add(new Highlight(end, wsEnd, "구분 뒤 공백 금지: [배치]COR... 형태"));
                msgs.add("구분([배치]/[디퍼드]) 뒤에는 공백이 있으면 안 됩니다. 예) [배치]코어(COR) ...");
            }
        }

        // 시스템 2개 추출
        List<SysToken> sysTokens = new ArrayList<>();
        Matcher sm = SYS.matcher(s);
        while (sm.find() && sysTokens.size() < 2) {
            sysTokens.add(new SysToken(sm.group(1), sm.group(2), sm.start(), sm.end()));
        }
        if (sysTokens.size() < 2) {
            ok = false;
            msgs.add("시스템 표기는 2개가 필요합니다. 예) 코어(COR) -> 정보(INF)");
        } else {
            SysToken a = sysTokens.get(0);
            SysToken b = sysTokens.get(1);

            validateSystemToken(a, systemCodeToName, hs, msgs);
            validateSystemToken(b, systemCodeToName, hs, msgs);

            // -> 검사 (첫 시스템과 두번째 시스템 사이)
            String between = s.substring(a.end, b.start);
            if (!between.contains("->")) {
                ok = false;
                hs.add(new Highlight(a.end, b.start, "시스템 구분은 '->' 로 작성"));
                msgs.add("시스템 구분은 '->' 로 작성해야 합니다. 예) 코어(COR) -> 정보(INF)");
            }
        }

        // '전송' 고정 + 전송타입(괄호) 검사
        int txIdx = s.lastIndexOf("전송");
        if (txIdx < 0) {
            ok = false;
            // 대체 흔한 오타: 송신
            int sendIdx = s.lastIndexOf("송신");
            if (sendIdx >= 0) {
                hs.add(new Highlight(sendIdx, sendIdx + 2, "'송신' → '전송'"));
                msgs.add("마지막 동사는 반드시 '전송' 이어야 합니다. ('송신' 불가)");
            } else {
                hs.add(new Highlight(Math.max(0, s.length() - 2), s.length(), "'전송' 필요"));
                msgs.add("마지막에 반드시 '전송(전송타입)' 형태가 있어야 합니다.");
            }
        }

        // 전송타입 괄호 찾기: 전송(XXX)
        int open = s.lastIndexOf('(');
        int close = s.lastIndexOf(')');
        if (open < 0 || close < 0 || close < open) {
            ok = false;
            msgs.add("전송 타입은 괄호로 표기해야 합니다. 예) 전송(DB-DB)");
        } else {
            String inside = s.substring(open + 1, close).trim();
            if (inside.isEmpty()) {
                ok = false;
                hs.add(new Highlight(open + 1, close, "전송 타입 필요"));
                msgs.add("전송 타입이 비어있습니다. 예) 전송(DB-DB)");
            } else if (!allowedTransfers.contains(inside)) {
                ok = false;
                // 케이스만 다른 경우(예: Db-DB) → 추천
                String upper = inside.toUpperCase(Locale.ROOT);
                if (allowedTransfers.contains(upper)) {
                    hs.add(new Highlight(open + 1, close, "대문자 필요: " + upper));
                    msgs.add("전송 타입 대소문자가 잘못되었습니다. '" + inside + "' → '" + upper + "'");
                } else {
                    hs.add(new Highlight(open + 1, close, "미등록 전송 타입"));
                    msgs.add("전송 타입이 목록에 없습니다: '" + inside + "' (rules/catalog.properties에 transfer.* 추가 필요)");
                }
            }
        }

        // '전송' 단어가 괄호 앞에 있는지 검사
        if (open >= 0) {
            int lastWordStart = Math.max(0, open - 10);
            String near = s.substring(lastWordStart, open);
            if (!near.contains("전송")) {
                ok = false;
                msgs.add("전송 타입 괄호 앞에는 반드시 '전송'이 와야 합니다. 예) ... 전송(DB-DB)");
            }
        }

        // OK 여부(하이라이트/메시지 기반)
        if (!hs.isEmpty() || msgs.stream().anyMatch(m -> m.startsWith("[") == false)) {
            // 이미 ok=false로 바뀌었을 가능성이 크지만, 안전하게
            // (ok는 위에서 직접 false로 내려감)
        }

        if (ok) {
            msgs.add(0, "[OK] 규칙을 만족합니다.");
        } else {
            msgs.add(0, "[FAIL] 아래 빨간 부분을 수정하세요.");
        }

        return new ValidationReport(ok, s, mergeHighlights(hs), msgs);
    }

    private static void validateSystemToken(SysToken t, Map<String, String> systemCodeToName, List<Highlight> hs, List<String> msgs) {
        String expectedName = systemCodeToName.get(t.code);
        if (expectedName == null) {
            hs.add(new Highlight(t.start, t.end, "시스템 코드 미등록: " + t.code));
            msgs.add("시스템 코드가 목록에 없습니다: " + t.name + "(" + t.code + ") → '" + t.code + "' 확인 필요");
            return;
        }
        if (!expectedName.equals(t.name)) {
            hs.add(new Highlight(t.start, t.end, "시스템명/코드 불일치"));
            msgs.add("시스템명/코드가 일치하지 않습니다: '" + t.name + "(" + t.code + ")' (정상: " + expectedName + "(" + t.code + "))");
        }
    }

    private static List<Highlight> mergeHighlights(List<Highlight> hs) {
        if (hs.isEmpty()) return List.of();
        hs.sort(Comparator.comparingInt(Highlight::start).thenComparingInt(Highlight::end));
        List<Highlight> out = new ArrayList<>();
        Highlight cur = hs.get(0);
        for (int i = 1; i < hs.size(); i++) {
            Highlight n = hs.get(i);
            if (n.start() <= cur.end()) {
                int end = Math.max(cur.end(), n.end());
                cur = new Highlight(cur.start(), end, cur.message());
            } else {
                out.add(cur);
                cur = n;
            }
        }
        out.add(cur);
        return List.copyOf(out);
    }

    private record SysToken(String name, String code, int start, int end) {}
}

