package ui.viewmodel;

import domain.model.AnalysisResult;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Window;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import service.usecase.GetSubmissionDetailUseCase;

public class SubmissionDetailDialog extends JDialog {
    private final Long submissionId;
    private final GetSubmissionDetailUseCase getSubmissionDetailUseCase;
    private final JLabel lblStatus;
    private final JTextArea txtDetail;

    public SubmissionDetailDialog(Window owner, Long submissionId, GetSubmissionDetailUseCase getSubmissionDetailUseCase) {
        super(owner, "Chi tiết bài nộp", ModalityType.APPLICATION_MODAL);
        this.submissionId = submissionId;
        this.getSubmissionDetailUseCase = getSubmissionDetailUseCase;

        setLayout(new BorderLayout(10, 10));
        setPreferredSize(new Dimension(650, 420));

        lblStatus = new JLabel("Đang tải dữ liệu...");
        add(lblStatus, BorderLayout.NORTH);

        txtDetail = new JTextArea();
        txtDetail.setEditable(false);
        txtDetail.setLineWrap(true);
        txtDetail.setWrapStyleWord(true);
        add(new JScrollPane(txtDetail), BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(owner);
        loadDetailAsync();
    }

    private void loadDetailAsync() {
        SwingWorker<AnalysisResult, Void> worker = new SwingWorker<AnalysisResult, Void>() {
            @Override
            protected AnalysisResult doInBackground() {
                return getSubmissionDetailUseCase.execute(submissionId);
            }

            @Override
            protected void done() {
                try {
                    AnalysisResult result = get();
                    applyResult(result);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(SubmissionDetailDialog.this,
                        "Không thể tải chi tiết: " + ex.getMessage(),
                        "Lỗi",
                        JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };
        worker.execute();
    }

    private void applyResult(AnalysisResult result) {
        if (result == null) {
            lblStatus.setText("Bài nộp này chưa được AI chấm điểm.");
            txtDetail.setText("Bài nộp này chưa được AI chấm điểm.");
            return;
        }

        lblStatus.setText("Đã tải phân tích AI.");
        StringBuilder builder = new StringBuilder();
        builder.append("Thuật toán: ").append(nullToNA(result.algorithmTags())).append("\n");
        builder.append("Cấu trúc dữ liệu: ").append(nullToNA(result.dataStructureTags())).append("\n");
        builder.append("Độ phức tạp thời gian: ").append(nullToNA(result.complexityTime())).append("\n");
        builder.append("Độ phức tạp không gian: ").append(nullToNA(result.complexitySpace())).append("\n\n");
        builder.append("Nhận xét từ AI:\n").append(nullToNA(result.rawResponse()));
        txtDetail.setText(builder.toString());
    }

    private String nullToNA(String value) {
        if (value == null || value.isBlank()) {
            return "N/A";
        }
        return value;
    }
}
