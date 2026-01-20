package com.namechecking.ui;

import java.util.List;

public record ValidationViewModel(String previewHtml, boolean ok, List<String> messages) {
}

