package com.namechecking.validate;

import java.util.List;

public record ValidationReport(boolean ok, String input, List<Highlight> highlights, List<String> messages) {
}

