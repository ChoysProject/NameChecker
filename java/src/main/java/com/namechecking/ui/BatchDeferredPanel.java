package com.namechecking.ui;

import com.namechecking.model.SystemDef;
import com.namechecking.model.TransferDef;
import com.namechecking.validate.BatchDeferredFreeTextValidator;
import com.namechecking.validate.Highlight;
import com.namechecking.validate.ValidationReport;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class BatchDeferredPanel extends JPanel {
    private final JTextField inputField = new JTextField();
    private final JLabel previewLabel = new JLabel();
    private final JTextArea messagesArea = new JTextArea();
    private final JLabel statusLabel = new JLabel();

    private Map<String, String> systemsByCode = Map.of();
    private Set<String> allowedTransfers = Set.of();

    public BatchDeferredPanel() {
        super(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new BorderLayout(8, 8));
        top.add(new JLabel("입력(배치/디퍼드 전체명)"), BorderLayout.WEST);
        top.add(inputField, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton copy = new JButton("입력 복사");
        JButton clear = new JButton("초기화");
        actions.add(copy);
        actions.add(clear);

        JPanel topWrap = new JPanel(new BorderLayout());
        topWrap.add(top, BorderLayout.NORTH);
        topWrap.add(actions, BorderLayout.SOUTH);

        previewLabel.setVerticalAlignment(SwingConstants.TOP);
        previewLabel.setBorder(new EmptyBorder(6, 6, 6, 6));

        messagesArea.setEditable(false);
        messagesArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        JScrollPane scroll = new JScrollPane(messagesArea);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(statusLabel, BorderLayout.WEST);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                wrapTitled(previewLabel, "미리보기(빨간색=오류)"),
                wrapTitled(scroll, "검증 결과(상세)"));
        split.setResizeWeight(0.25);

        add(topWrap, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        inputField.getDocument().addDocumentListener(new SimpleDocListener(this::refresh));
        inputField.addActionListener(e -> refresh());

        copy.addActionListener(e -> {
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(inputField.getText()), null);
            statusLabel.setText("복사됨");
        });
        clear.addActionListener(e -> {
            inputField.setText("");
            statusLabel.setText("초기화됨");
        });

        // 예시 프리필
        inputField.setText("[배치]코어(COR) -> 정보(INF) 사원정보 전송(DB-DB)");
        refresh();
    }

    public void setCatalogs(List<SystemDef> systems, List<TransferDef> transfers) {
        Map<String, String> map = new HashMap<>();
        for (SystemDef s : systems) map.put(s.code(), s.name());
        systemsByCode = map;

        Set<String> tx = new HashSet<>();
        for (TransferDef t : transfers) tx.add(t.label());
        allowedTransfers = tx;

        refresh();
    }

    private void refresh() {
        ValidationReport r = BatchDeferredFreeTextValidator.validate(
                inputField.getText(),
                systemsByCode,
                allowedTransfers
        );

        previewLabel.setText(toPreviewHtml(r.input(), r.highlights()));
        messagesArea.setText(String.join("\n", r.messages()));

        statusLabel.setText(r.ok() ? "OK" : "FAIL");
        statusLabel.setForeground(r.ok() ? new Color(0, 128, 0) : Color.RED.darker());
    }

    private static String toPreviewHtml(String input, List<Highlight> hs) {
        if (input == null) input = "";
        StringBuilder sb = new StringBuilder();
        sb.append("<html><div style='font-family:Malgun Gothic; font-size:12px;'>");
        sb.append("<b>입력:</b> ");

        int i = 0;
        for (Highlight h : hs) {
            int s = Math.max(0, Math.min(input.length(), h.start()));
            int e = Math.max(0, Math.min(input.length(), h.end()));
            if (s > i) sb.append(escape(input.substring(i, s)));
            if (e > s) {
                sb.append("<span style='color:#c00; font-weight:bold;'>")
                        .append(escape(input.substring(s, e)))
                        .append("</span>");
            }
            i = Math.max(i, e);
        }
        if (i < input.length()) sb.append(escape(input.substring(i)));

        sb.append("<br/><br/><span style='color:#666;'>");
        sb.append("규칙 예: [배치]코어(COR) -> 정보(INF) 사원정보 전송(DB-DB) (구분 뒤 공백 금지, '전송' 고정, 전송타입 대문자)");
        sb.append("</span></div></html>");
        return sb.toString();
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static JComponent wrapTitled(JComponent c, String title) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder(title));
        p.add(c, BorderLayout.CENTER);
        return p;
    }

    private static class SimpleDocListener implements DocumentListener {
        private final Runnable r;
        SimpleDocListener(Runnable r) { this.r = r; }
        @Override public void insertUpdate(DocumentEvent e) { r.run(); }
        @Override public void removeUpdate(DocumentEvent e) { r.run(); }
        @Override public void changedUpdate(DocumentEvent e) { r.run(); }
    }
}

