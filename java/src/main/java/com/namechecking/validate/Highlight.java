package com.namechecking.validate;

public record Highlight(int start, int end, String message) {
    public Highlight {
        if (start < 0) start = 0;
        if (end < start) end = start;
    }
}

