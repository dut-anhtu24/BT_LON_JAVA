package ui.viewmodel;

import domain.model.EvaluationResult;
import domain.model.Submission;
import domain.model.User;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import service.dto.UserSummaryDto;
import service.usecase.GetSubmissionDetailUseCase;
import service.usecase.GetUserSummaryUseCase;

public class UserSummaryDialog extends JDialog {
    private final Long userId;
    private final GetUserSummaryUseCase getUserSummaryUseCase;
    private final GetSubmissionDetailUseCase getSubmissionDetailUseCase;
    private final JLabel lblTitle;
    private final JLabel lblTotal;
    private final JLabel lblScore;
    private final JTextArea txtTopAlgorithms;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JLabel lblStatus;
    private List<Submission> currentSubmissions;

    public UserSummaryDialog(
        Window owner,
        Long userId,
        GetUserSummaryUseCase getUserSummaryUseCase,
        GetSubmissionDetailUseCase getSubmissionDetailUseCase
    ) {
        super(owner, "Báo cáo sơ lược", ModalityType.APPLICATION_MODAL);
        this.userId = userId;
        this.getUserSummaryUseCase = getUserSummaryUseCase;
        this.getSubmissionDetailUseCase = getSubmissionDetailUseCase;

        setLayout(new BorderLayout(10, 10));
        setPreferredSize(new Dimension(900, 520));

        lblTitle = new JLabel("Đang tải dữ liệu...");
        lblTotal = new JLabel("Tổng số bài: -");
        lblScore = new JLabel("Điểm trung bình: -");

        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT));
        header.add(lblTitle);
        header.add(lblTotal);
        header.add(lblScore);
        add(header, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(new String[] {"ID", "Bài tập", "Ngôn ngữ", "Kết quả", "Thời gian"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(24);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        txtTopAlgorithms = new JTextArea(3, 30);
        txtTopAlgorithms.setEditable(false);
        txtTopAlgorithms.setLineWrap(true);
        txtTopAlgorithms.setWrapStyleWord(true);
        footer.add(new JScrollPane(txtTopAlgorithms), BorderLayout.CENTER);

        lblStatus = new JLabel("Đang tải dữ liệu...");
        footer.add(lblStatus, BorderLayout.SOUTH);
        add(footer, BorderLayout.SOUTH);

        JButton btnClose = new JButton("Đóng");
        btnClose.addActionListener(e -> dispose());
        header.add(btnClose);

        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    onSubmissionDoubleClick();
                }
            }
        });

        pack();
        setLocationRelativeTo(owner);
        loadSummaryAsync();
    }

    private void loadSummaryAsync() {
        lblStatus.setText("Đang tải dữ liệu...");
        SwingWorker<UserSummaryDto, Void> worker = new SwingWorker<UserSummaryDto, Void>() {
            @Override
            protected UserSummaryDto doInBackground() {
                return getUserSummaryUseCase.execute(userId);
            }

            @Override
            protected void done() {
                try {
                    UserSummaryDto summary = get();
                    applySummary(summary);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(UserSummaryDialog.this,
                        "Không thể tải báo cáo: " + ex.getMessage(),
                        "Lỗi",
                        JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void applySummary(UserSummaryDto summary) {
        User user = summary.user();
        List<Submission> submissions = summary.submissions();
        EvaluationResult evaluation = summary.evaluationResult();

        String userName = user == null ? "User #" + userId : user.displayName();
        lblTitle.setText("Báo cáo: " + userName);

        int total = submissions == null ? 0 : submissions.size();
        lblTotal.setText("Tổng số bài: " + total);
        lblScore.setText("Điểm trung bình: " + formatScore(evaluation));

        currentSubmissions = submissions;

        tableModel.setRowCount(0);
        if (submissions != null) {
            for (Submission submission : submissions) {
                tableModel.addRow(new Object[] {
                    submission.id(),
                    submission.problemCode(),
                    submission.language(),
                    submission.verdict(),
                    formatInstant(submission.submittedAt())
                });
            }
        }

        txtTopAlgorithms.setText(buildTopAlgorithmText(summary.topAlgorithms()));
        lblStatus.setText("Đã tải xong dữ liệu.");
    }

    private void onSubmissionDoubleClick() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return;
        }
        if (currentSubmissions == null || row >= currentSubmissions.size()) {
            return;
        }

        Submission submission = currentSubmissions.get(row);
        if (submission == null || submission.id() == null) {
            return;
        }

        if ("NEW".equalsIgnoreCase(submission.analysisStatus())) {
            JOptionPane.showMessageDialog(this,
                "Bài nộp này chưa được AI chấm điểm.",
                "Thông báo",
                JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        SubmissionDetailDialog dialog = new SubmissionDetailDialog(
            this,
            submission.id(),
            getSubmissionDetailUseCase
        );
        dialog.setVisible(true);
    }

    private String formatScore(EvaluationResult evaluation) {
        if (evaluation == null || evaluation.totalScore() == null) {
            return "N/A";
        }
        return String.format("%.2f", evaluation.totalScore());
    }

    private String buildTopAlgorithmText(List<String> algorithms) {
        if (algorithms == null || algorithms.isEmpty()) {
            return "Thuật toán hay dùng: Chưa có dữ liệu.";
        }
        StringBuilder builder = new StringBuilder("Thuật toán hay dùng: ");
        for (int i = 0; i < algorithms.size(); i++) {
            builder.append(algorithms.get(i));
            if (i < algorithms.size() - 1) {
                builder.append(", ");
            }
        }
        return builder.toString();
    }

    private String formatInstant(java.time.Instant instant) {
        if (instant == null) {
            return "N/A";
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")
            .withZone(ZoneId.systemDefault());
        return formatter.format(instant);
    }
}
