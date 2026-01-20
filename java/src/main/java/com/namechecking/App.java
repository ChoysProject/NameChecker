package com.namechecking;

import com.namechecking.catalog.CatalogLoader;
import com.namechecking.model.SystemDef;
import com.namechecking.model.TransferDef;
import com.namechecking.ui.BatchDeferredPanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class App {
    private static final String APP_TITLE = "EAI 명명규칙 검증기 (오프라인)";

    // app-image/개발 실행 모두에서 rules/를 찾기 위한 기본 상대 경로들
    private static final Path RULES_DIR = Path.of("rules");
    private static final Path CATALOG_PATH = RULES_DIR.resolve("catalog.properties");

    private final JFrame frame = new JFrame(APP_TITLE);

    private final JComboBox<String> typeCombo = new JComboBox<>(new String[]{"배치/디퍼드", "온라인", "TP"});
    private final CardLayout cards = new CardLayout();
    private final JPanel cardPanel = new JPanel(cards);

    private final BatchDeferredPanel batchPanel = new BatchDeferredPanel();
    private final JPanel onlinePanel = placeholder("온라인 규칙은 다음 단계에서 추가됩니다.");
    private final JPanel tpPanel = placeholder("TP 규칙은 다음 단계에서 추가됩니다.");

    private final JLabel statusLabel = new JLabel("규칙/목록 로딩 중...");

    private Path rulesBaseDir = RULES_DIR;
    private List<SystemDef> systems = List.of();
    private List<TransferDef> transfers = List.of();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                new App().start(args);
            } catch (Exception e) {
                e.printStackTrace();
                JOptionPane.showMessageDialog(null, e.getMessage(), "실행 오류", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void start(String[] args) throws IOException {
        setKoreanFriendlyUIFont();

        rulesBaseDir = resolveRulesDir(args);

        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(980, 720));
        frame.setJMenuBar(createMenuBar());
        frame.setContentPane(createContent());

        loadCatalogs();
        wireEvents();

        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private static void setKoreanFriendlyUIFont() {
        // 일부 환경에서 기본 폰트 때문에 한글이 □□□ 로 보이는 경우 방지
        Font base = new Font("Malgun Gothic", Font.PLAIN, 12);
        var defaults = UIManager.getDefaults();
        for (Object k : defaults.keySet()) {
            if (k != null && k.toString().toLowerCase().endsWith("font")) {
                UIManager.put(k, base);
            }
        }
    }

    private static Path resolveRulesDir(String[] args) {
        // 1) 인자: rules 디렉토리 경로를 직접 받을 수 있게 지원 (선택)
        if (args != null && args.length >= 1 && args[0] != null && !args[0].isBlank()) {
            Path p = Path.of(args[0]).toAbsolutePath().normalize();
            if (p.toFile().isDirectory()) return p;
        }

        // 2) 현재 작업 폴더 기준
        Path p1 = RULES_DIR.toAbsolutePath().normalize();
        if (p1.toFile().isDirectory()) return p1;

        // 3) exe/jar 위치 기준 (jpackage app-image)
        try {
            var uri = App.class.getProtectionDomain().getCodeSource().getLocation().toURI();
            Path base = Path.of(uri).toAbsolutePath().normalize();
            // 보통 app/ 밑 jar 경로를 가리킴 → 상위(루트)로 올라가 rules 찾기
            Path parent = base.getParent();
            if (parent != null) {
                Path maybeRoot = parent.getParent(); // <root>
                if (maybeRoot != null) {
                    Path p2 = maybeRoot.resolve("rules").normalize();
                    if (p2.toFile().isDirectory()) return p2;
                }
                Path p3 = parent.resolve("rules").normalize();
                if (p3.toFile().isDirectory()) return p3;
            }
        } catch (Exception ignored) {
        }

        return RULES_DIR;
    }

    private JMenuBar createMenuBar() {
        JMenuBar bar = new JMenuBar();

        JMenu file = new JMenu("파일");
        JMenuItem reload = new JMenuItem("규칙/목록 다시 불러오기");
        reload.addActionListener(e -> {
            try {
                loadCatalogs();
            } catch (Exception ex) {
                showError("로딩 실패", ex.getMessage());
            }
        });

        JMenuItem openRulesFolder = new JMenuItem("규칙 폴더 열기");
        openRulesFolder.addActionListener(e -> openRulesFolder());

        JMenuItem exit = new JMenuItem("종료");
        exit.addActionListener(e -> frame.dispose());

        file.add(reload);
        file.add(openRulesFolder);
        file.addSeparator();
        file.add(exit);

        JMenu help = new JMenu("도움말");
        JMenuItem about = new JMenuItem("정보");
        about.addActionListener(e -> JOptionPane.showMessageDialog(
                frame,
                "내부망 오프라인용 명명규칙 검증기\n"
                        + "- catalog: " + rulesBaseDir.resolve("catalog.properties") + "\n"
                        + "  (system.*, transfer.* 로 관리)",
                "정보",
                JOptionPane.INFORMATION_MESSAGE
        ));
        help.add(about);

        bar.add(file);
        bar.add(help);
        return bar;
    }

    private JPanel createContent() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel top = new JPanel(new BorderLayout(8, 8));
        JPanel typeRow = new JPanel(new BorderLayout(8, 0));
        typeRow.add(new JLabel("유형"), BorderLayout.WEST);
        typeRow.add(typeCombo, BorderLayout.CENTER);
        top.add(typeRow, BorderLayout.NORTH);

        cardPanel.add(batchPanel, "배치/디퍼드");
        cardPanel.add(onlinePanel, "온라인");
        cardPanel.add(tpPanel, "TP");

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(statusLabel, BorderLayout.WEST);

        root.add(top, BorderLayout.NORTH);
        root.add(cardPanel, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);
        return root;
    }

    private void wireEvents() {
        typeCombo.addActionListener(e -> {
            String v = (String) typeCombo.getSelectedItem();
            if (v == null) v = "배치/디퍼드";
            cards.show(cardPanel, v);
        });
    }

    private void loadCatalogs() {
        Path catalogFile = rulesBaseDir.resolve(CATALOG_PATH.getFileName());

        Map<String, String> sys = CatalogLoader.loadKeyValueProperties(catalogFile, "system.");
        List<SystemDef> sysList = new ArrayList<>();
        for (var e : sys.entrySet()) {
            sysList.add(new SystemDef(e.getKey(), e.getValue()));
        }
        this.systems = sysList;

        Map<String, String> tx = CatalogLoader.loadKeyValueProperties(catalogFile, "transfer.");
        List<TransferDef> txList = new ArrayList<>();
        for (var e : tx.entrySet()) {
            txList.add(new TransferDef(e.getKey(), e.getValue()));
        }
        this.transfers = txList;

        batchPanel.setCatalogs(this.systems, this.transfers);
        statusLabel.setText("로딩 완료: systems=" + systems.size() + ", transfers=" + transfers.size());
    }

    private void openRulesFolder() {
        try {
            Path folder = rulesBaseDir.toAbsolutePath().normalize();
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(folder.toFile());
            } else {
                showError("열기 불가", "이 환경에서는 폴더 열기를 지원하지 않습니다: " + folder);
            }
        } catch (Exception e) {
            showError("규칙 폴더 열기 실패", e.getMessage());
        }
    }

    private void showError(String title, String message) {
        statusLabel.setText(title);
        JOptionPane.showMessageDialog(frame, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private static JPanel placeholder(String message) {
        JPanel p = new JPanel(new BorderLayout());
        JLabel l = new JLabel("<html><div style='font-family:Malgun Gothic; font-size:12px; color:#666;'>"
                + message
                + "</div></html>");
        l.setBorder(new EmptyBorder(24, 24, 24, 24));
        p.add(l, BorderLayout.NORTH);
        return p;
    }
}

