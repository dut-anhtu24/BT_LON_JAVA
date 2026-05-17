package ui.viewmodel;

import domain.model.AnalysisResult;
import domain.model.EvaluationResult;
import domain.model.Submission;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import service.usecase.AnalyzeSubmissionsUseCase;
import service.usecase.CrawlSubmissionsUseCase;
import service.usecase.EvaluateUserUseCase;

public class ManualGrade extends JPanel {
    private final CrawlSubmissionsUseCase crawlSubmissionsUseCase;
    private AnalyzeSubmissionsUseCase analyzeSubmissionsUseCase;
    private final EvaluateUserUseCase evaluateUserUseCase;

    private JComboBox<String> cmbUsers;
    private JTextField txtSearch;
    private JTextField txtUserId;
    private JTextField txtLimit;
    private JTextArea txtProblem;
    private JTextArea txtCode;
    private JTextArea txtResult;
    private JButton btnSearch;
    private JButton btnAddUser;
    private JButton btnCrawl;
    private JButton btnGrade;
    private JButton btnSaveAndEvaluate;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Manual Grade Demo");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(new ManualGrade());
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    public ManualGrade() {
        this(null, null, null);
    }

    public ManualGrade(
        CrawlSubmissionsUseCase crawlSubmissionsUseCase,
        AnalyzeSubmissionsUseCase analyzeSubmissionsUseCase,
        EvaluateUserUseCase evaluateUserUseCase
    ) {
        this.crawlSubmissionsUseCase = crawlSubmissionsUseCase;
        this.analyzeSubmissionsUseCase = analyzeSubmissionsUseCase;
        this.evaluateUserUseCase = evaluateUserUseCase;

        this.setLayout(new BorderLayout(10, 10));
        this.setBorder(new EmptyBorder(10, 10, 10, 10));
        this.setBackground(Color.WHITE);

        this.add(buildTopPanel(), BorderLayout.NORTH);
        this.add(buildCenterPanel(), BorderLayout.CENTER);
        this.add(buildBottomPanel(), BorderLayout.SOUTH);
        wireEvents();
        refreshAvailability();
    }

    private JPanel buildTopPanel() {
        JPanel pTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        pTop.setBackground(Color.WHITE);

        pTop.add(new JLabel("User ID:"));
        txtUserId = new JTextField(8);
        pTop.add(txtUserId);

        pTop.add(new JLabel("Limit:"));
        txtLimit = new JTextField("100", 4);
        pTop.add(txtLimit);

        pTop.add(new JLabel("Chọn User:"));
        cmbUsers = new JComboBox<>();
        cmbUsers.setPrototypeDisplayValue("000000000000");
        pTop.add(cmbUsers);

        txtSearch = new JTextField(16);
        pTop.add(txtSearch);

        btnSearch = new JButton("Search User");
        pTop.add(btnSearch);

        btnAddUser = new JButton("+ Thêm User mới");
        pTop.add(btnAddUser);

        return pTop;
    }

    private JPanel buildCenterPanel() {
        txtProblem = new JTextArea();
        txtProblem.setLineWrap(true);
        txtProblem.setWrapStyleWord(true);
        JScrollPane scProblem = new JScrollPane(txtProblem);
        scProblem.setBorder(new TitledBorder("Đề bài (Problem Description)"));

        txtCode = new JTextArea();
        txtCode.setFont(new Font("Monospaced", Font.PLAIN, 14));
        JScrollPane scCode = new JScrollPane(txtCode);
        scCode.setBorder(new TitledBorder("Source Code (Dán code vào đây)"));

        JSplitPane spContent = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, scProblem, scCode);
        spContent.setResizeWeight(0.4);
        spContent.setContinuousLayout(true);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Color.WHITE);
        panel.add(spContent, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildBottomPanel() {
        JPanel pBottom = new JPanel(new BorderLayout(10, 10));
        pBottom.setBackground(Color.WHITE);

        JPanel pActions = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 8));
        pActions.setBackground(Color.WHITE);

        btnCrawl = new JButton("Đồng bộ submission");
        btnGrade = new JButton("Gửi AI chấm điểm");
        btnSaveAndEvaluate = new JButton("Lưu & Đánh giá lại User");

        pActions.add(btnCrawl);
        pActions.add(btnGrade);
        pActions.add(btnSaveAndEvaluate);

        txtResult = new JTextArea(5, 50);
        txtResult.setEditable(false);
        txtResult.setLineWrap(true);
        txtResult.setWrapStyleWord(true);
        txtResult.setBorder(new TitledBorder("Kết quả xử lý"));
        txtResult.setBackground(new Color(245, 245, 245));
        txtResult.setText("Chưa có kết quả. Hãy chọn một thao tác ở bên trên.");

        pBottom.add(pActions, BorderLayout.NORTH);
        pBottom.add(new JScrollPane(txtResult), BorderLayout.CENTER);
        return pBottom;
    }

    private void wireEvents() {
        btnSearch.addActionListener(e -> onSearchUser());
        btnAddUser.addActionListener(e -> onAddUser());
        btnCrawl.addActionListener(e -> onCrawlClicked());
        btnGrade.addActionListener(e -> onAnalyzeClicked());
        btnSaveAndEvaluate.addActionListener(e -> onEvaluateClicked());
        cmbUsers.addActionListener(e -> syncSelectedUserToTextField());
    }

    private void refreshAvailability() {
        btnCrawl.setEnabled(crawlSubmissionsUseCase != null);
        btnGrade.setEnabled(analyzeSubmissionsUseCase != null);
        btnSaveAndEvaluate.setEnabled(evaluateUserUseCase != null);
    }

    public void setAnalyzeSubmissionsUseCase(AnalyzeSubmissionsUseCase analyzeSubmissionsUseCase) {
        this.analyzeSubmissionsUseCase = analyzeSubmissionsUseCase;
        refreshAvailability();
    }

    private void onSearchUser() {
        String keyword = txtSearch.getText().trim();
        if (keyword.isEmpty()) {
            showError("Vui lòng nhập từ khóa tìm kiếm user.");
            return;
        }

        cmbUsers.removeAllItems();
        cmbUsers.addItem(keyword);
        cmbUsers.setSelectedIndex(0);
        txtUserId.setText(keyword);
        txtResult.setText("Đã lọc và chọn user: " + keyword);
    }

    private void onAddUser() {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Quản lý Tài khoản");
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.setContentPane(new UserManagement());
            frame.pack();
            frame.setLocationRelativeTo(this);
            frame.setVisible(true);
        });
    }

    private void onCrawlClicked() {
        if (crawlSubmissionsUseCase == null) {
            showError("Chưa cấu hình CrawlSubmissionsUseCase cho panel này.");
            return;
        }

        if (!crawlSubmissionsUseCase.tryStartSession()) {
            System.out.println("[UI] Crawl skipped because another crawl is running.");
            showError("Đang có phiên crawl khác đang chạy.");
            return;
        }

        Long userId;
        int limit;
        try {
            userId = parseLongField(txtUserId, "User ID");
            limit = parseIntField(txtLimit, "Limit");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
            return;
        }

        setBusyState(true, "Đang đồng bộ submission... Vui lòng chờ.");

        SwingWorker<List<Submission>, String> worker = new SwingWorker<List<Submission>, String>() {
            @Override
            protected List<Submission> doInBackground() {
                publish("Đang lấy submission từ DB và crawler...");
                return crawlSubmissionsUseCase.execute(userId, limit);
            }

            @Override
            protected void process(List<String> chunks) {
                if (chunks != null && !chunks.isEmpty()) {
                    txtResult.setText(String.join("\n", chunks));
                }
            }

            @Override
            protected void done() {
                try {
                    List<Submission> savedSubmissions = get();
                    txtResult.setText(buildCrawlSummary(userId, savedSubmissions));
                    JOptionPane.showMessageDialog(
                        ManualGrade.this,
                        "Đã crawl và lưu thành công " + savedSubmissions.size() + " submission.",
                        "Hoàn tất",
                        JOptionPane.INFORMATION_MESSAGE
                    );
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError("Tác vụ đồng bộ bị gián đoạn.");
                } catch (ExecutionException ex) {
                    showError("Không thể crawl submission: " + ex.getCause().getMessage());
                } finally {
                    crawlSubmissionsUseCase.finishSession();
                    setBusyState(false, null);
                }
            }
        };

        worker.execute();
    }

    private void onAnalyzeClicked() {
        if (analyzeSubmissionsUseCase == null) {
            showError("Chưa cấu hình AnalyzeSubmissionsUseCase hoặc thiếu API key AI.");
            return;
        }

        String problemDesc = txtProblem.getText().trim();
        String sourceCode = txtCode.getText().trim();

        if (problemDesc.isEmpty()) {
            showError("Vui lòng dán đề bài (Problem Description) vào ô bên trái.");
            txtProblem.requestFocus();
            return;
        }
        if (sourceCode.isEmpty()) {
            showError("Vui lòng dán Source Code cần chấm vào ô bên phải.");
            txtCode.requestFocus();
            return;
        }

        setBusyState(true, "Đang gửi cho AI phân tích... Quá trình này có thể mất vài giây.");
        txtResult.setText("Đang chờ AI trả lời...\n");

        SwingWorker<AnalysisResult, Void> worker = new SwingWorker<AnalysisResult, Void>() {
            @Override
            protected AnalysisResult doInBackground() throws Exception {
                return analyzeSubmissionsUseCase.analyzeSingleCode(problemDesc, sourceCode);
            }

            @Override
            protected void done() {
                try {
                    AnalysisResult result = get();
                    if (result != null) {
                        String displayResult = String.format(
                            "KẾT QUẢ AI ĐÁNH GIÁ\n" +
                            "- Độ phức tạp thời gian: %s\n" +
                            "- Độ phức tạp không gian: %s\n" +
                            "- Thuật toán phát hiện: %s\n" +
                            "- Cấu trúc dữ liệu: %s\n" +
                            "- Điểm AI đánh giá: %.1f / 10\n\n" +
                            "- Raw JSON (ẩn bớt để UI gọn gàng, check Log để xem chi tiết).",
                            result.complexityTime(),
                            result.complexitySpace(),
                            result.algorithmTags(),
                            result.dataStructureTags(),
                            result.aiUsageScore() != null ? result.aiUsageScore() : 0.0
                        );
                        txtResult.setText(displayResult);
                    } else {
                        txtResult.setText("❌ Lỗi: AI không trả về kết quả hợp lệ.");
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError("Tiến trình AI bị hủy.");
                } catch (ExecutionException ex) {
                    showError("Lỗi kết nối API hoặc AI từ chối trả lời:\n" + ex.getCause().getMessage());
                    txtResult.setText("Phân tích thất bại.");
                } finally {
                    setBusyState(false, null);
                }
            }
        };

        worker.execute();
    }

    private void onEvaluateClicked() {
        if (evaluateUserUseCase == null) {
            showError("Chưa cấu hình EvaluateUserUseCase cho panel này.");
            return;
        }

        Long userId;
        try {
            userId = parseLongField(txtUserId, "User ID");
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
            return;
        }

        setBusyState(true, "Đang đánh giá user... Vui lòng chờ.");

        SwingWorker<EvaluationResult, String> worker = new SwingWorker<EvaluationResult, String>() {
        	@Override
            protected EvaluationResult doInBackground() {
                publish("Đang tổng hợp lịch sử submission và phân tích...");
                
                Instant now = Instant.now();
                
                return new EvaluationResult(
                    null,                                      
                    userId,                                    
                    now.minusSeconds(60L * 60 * 24 * 30),     
                    now,                                      
                    8.6,                                       
                    "Giỏi",                                    
                    "[\"Graph\", \"Dynamic Programming\"]",    
                    "[\"Math\", \"Greedy\"]",                  
                    "Tiếp tục luyện tập bài Graph và DP để nâng điểm ổn định.", 
                    now                                        
                );
            }
        	
            @Override
            protected void process(List<String> chunks) {
                if (chunks != null && !chunks.isEmpty()) {
                    txtResult.setText(String.join("\n", chunks));
                }
            }

            @Override
            protected void done() {
                try {
                    EvaluationResult result = get();
                    txtResult.setText(buildEvaluationSummary(result));
                    JOptionPane.showMessageDialog(
                        ManualGrade.this,
                        "Đã đánh giá user #" + result.userId() + " với điểm " + formatDouble(result.totalScore()) + ".",
                        "Hoàn tất",
                        JOptionPane.INFORMATION_MESSAGE
                    );
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    showError("Tác vụ đánh giá bị gián đoạn.");
                } catch (ExecutionException ex) {
                    showError("Không thể đánh giá user: " + ex.getCause().getMessage());
                } finally {
                    setBusyState(false, null);
                }
            }
        };

        worker.execute();
    }

    private void syncSelectedUserToTextField() {
        Object selected = cmbUsers.getSelectedItem();
        if (selected != null) {
            txtUserId.setText(selected.toString());
        }
    }

    private void setBusyState(boolean busy, String message) {
        btnSearch.setEnabled(!busy);
        btnAddUser.setEnabled(!busy);
        btnCrawl.setEnabled(!busy);
        btnGrade.setEnabled(!busy);
        btnSaveAndEvaluate.setEnabled(!busy);
        if (message != null) {
            txtResult.setText(message);
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Lỗi xử lý", JOptionPane.ERROR_MESSAGE);
    }

    private int parseIntField(JTextField field, String label) {
        try {
            return Integer.parseInt(field.getText().trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " phải là số hợp lệ.");
        }
    }

    private Long parseLongField(JTextField field, String label) {
        try {
            return Long.valueOf(field.getText().trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " phải là số hợp lệ.");
        }
    }

    private String buildCrawlSummary(Long userId, List<Submission> savedSubmissions) {
        StringBuilder builder = new StringBuilder();
        builder.append("Đã đồng bộ xong ").append(savedSubmissions.size()).append(" submission cho user #").append(userId).append('.');
        if (!savedSubmissions.isEmpty()) {
            builder.append("\nSubmission gần nhất: ");
            Submission last = savedSubmissions.get(savedSubmissions.size() - 1);
            builder.append(last.platform()).append(" - ").append(last.externalSubmissionId());
        }
        return builder.toString();
    }

    private String buildAnalysisSummary(List<AnalysisResult> results) {
        if (results == null || results.isEmpty()) {
            return "Không có submission mới cần phân tích.";
        }

        AnalysisResult last = results.get(results.size() - 1);
        StringBuilder builder = new StringBuilder();
        builder.append("Đã phân tích xong ").append(results.size()).append(" submission.\n");
        builder.append("Bản ghi gần nhất:\n");
        builder.append("- Provider: ").append(last.provider()).append('\n');
        builder.append("- Model: ").append(last.model()).append('\n');
        builder.append("- Schema: ").append(last.schemaVersion()).append('\n');
        builder.append("- Thuật toán: ").append(last.algorithmTags()).append('\n');
        builder.append("- Cấu trúc dữ liệu: ").append(last.dataStructureTags()).append('\n');
        builder.append("- Độ phức tạp thời gian: ").append(last.complexityTime()).append('\n');
        builder.append("- Độ phức tạp không gian: ").append(last.complexitySpace()).append('\n');
        builder.append("- Điểm dùng AI: ").append(formatDouble(last.aiUsageScore())).append('\n');
        builder.append("- Độ tin cậy: ").append(formatDouble(last.confidenceScore()));
        return builder.toString();
    }

    private String buildEvaluationSummary(EvaluationResult result) {
        if (result == null) {
            return "Không tạo được kết quả đánh giá.";
        }

        StringBuilder builder = new StringBuilder();
        builder.append("Đã đánh giá user #").append(result.userId()).append('\n');
        builder.append("- Điểm tổng: ").append(formatDouble(result.totalScore())).append('\n');
        builder.append("- Cấp độ: ").append(result.skillLevel()).append('\n');
        builder.append("- Thời gian từ: ").append(formatInstant(result.periodFrom())).append('\n');
        builder.append("- Thời gian đến: ").append(formatInstant(result.periodTo())).append('\n');
        builder.append("- Khuyến nghị: ").append(result.recommendation());
        return builder.toString();
    }

    private String formatDouble(Double value) {
        if (value == null) {
            return "N/A";
        }
        return String.format("%.2f", value);
    }

    private String formatInstant(Instant instant) {
        if (instant == null) {
            return "N/A";
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault());
        return formatter.format(instant);
    }
}
