package ui.viewmodel;

import infrastructure.database.repository.JdbcDashboardRepository;
import infrastructure.database.repository.JdbcProcessingJobRepository;
import infrastructure.database.repository.JdbcEvaluationResultRepository;
import infrastructure.database.repository.JdbcAnalysisTagRepository;
import infrastructure.database.repository.JdbcAnalysisResultRepository;
import infrastructure.database.repository.JdbcSubmissionRepository;
import service.dto.DashboardTrendDto;
import service.usecase.GetDashboardTrendUseCase;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import service.dto.DashboardStats;
import service.usecase.GetRecentJobsUseCase;
import domain.model.ProcessingJob;

public class Dashboard extends JPanel{
	private final JdbcDashboardRepository dashboardRepository;
	private final GetRecentJobsUseCase getRecentJobsUseCase;
	private JLabel lblTotalUsers;
	private JLabel lblTotalSubmissions;
	private JLabel lblAnalyzedSubmissions;
	private JLabel lblRunningJobs;
	private JTextArea txtReport;
	private DefaultTableModel activityModel;
	private final DateTimeFormatter timeFormatter;

	public static void main(String[] args) {
		
		SwingUtilities.invokeLater(() -> {
			JFrame frame = new JFrame("Dashboard");
			frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
			frame.setContentPane(new Dashboard());
			frame.setSize(1000, 650);
			frame.setLocationRelativeTo(null);
			frame.setVisible(true);
		});
	}

	public Dashboard() {
		this.dashboardRepository = new JdbcDashboardRepository();
		this.getRecentJobsUseCase = new GetRecentJobsUseCase(new JdbcProcessingJobRepository());
		this.timeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault());
		this.setLayout(new BorderLayout(15, 15));
		this.setBorder(new EmptyBorder(15, 15, 15, 15));
		this.setBackground(Color.WHITE);
		
		
		JPanel pTop = new JPanel(new GridLayout(1, 4, 15, 0));
		pTop.setBackground(Color.WHITE);
		
		
		lblTotalUsers = new JLabel("0");
		lblTotalSubmissions = new JLabel("0");
		lblAnalyzedSubmissions = new JLabel("0");
		lblRunningJobs = new JLabel("0");
		pTop.add(createKpiCard("Tong Users", lblTotalUsers, new Color(74, 144, 226)));
		pTop.add(createKpiCard("Tong Submissions", lblTotalSubmissions, new Color(80, 227, 194)));
		pTop.add(createKpiCard("Bai da duoc AI cham diem", lblAnalyzedSubmissions, new Color(245, 166, 35)));
		pTop.add(createKpiCard("Jobs dang chay", lblRunningJobs, new Color(208, 2, 27)));
		
		this.add(pTop, BorderLayout.NORTH);
		
		JPanel pTrend = new JPanel(new BorderLayout());
		pTrend.setBorder(BorderFactory.createTitledBorder(
				BorderFactory.createLineBorder(Color.LIGHT_GRAY),
				"Tong hop xu huong he thong",
				TitledBorder.LEFT, TitledBorder.TOP,
				new Font("Arial", Font.BOLD, 14)));
		pTrend.setBackground(Color.WHITE);
		
		txtReport = new JTextArea();
		txtReport.setEditable(false);
		txtReport.setFont(new Font("Arial", Font.PLAIN, 14));
		txtReport.setMargin(new Insets(10, 10, 10, 10));
		txtReport.setLineWrap(true);
		txtReport.setWrapStyleWord(true);
		
		
		txtReport.setText("Dang tai du lieu...");
		
		JScrollPane scReport = new JScrollPane(txtReport);
		scReport.setBorder(null);
		pTrend.add(scReport, BorderLayout.CENTER);
		 
		
		JPanel pActivity = new JPanel(new BorderLayout());
		pActivity.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Color.LIGHT_GRAY), 
                "Hoạt động hệ thống gần đây", 
                TitledBorder.LEFT, TitledBorder.TOP, 
                new Font("Arial", Font.BOLD, 14)));
        pActivity.setBackground(Color.WHITE);
		String[] columnNames = {"Thoi gian", "Loai tien trinh (Job)", "Trang thai"};
		activityModel = new DefaultTableModel(columnNames, 0) {
			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
		JTable tbActivity = new JTable(activityModel);
        tbActivity.setRowHeight(25);
        tbActivity.setEnabled(true);
        
        JScrollPane scActivity = new JScrollPane(tbActivity);
        scActivity.setBorder(null);
        pActivity.add(scActivity, BorderLayout.CENTER);
        
        
        JSplitPane spContent = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, pTrend, pActivity);
        spContent.setResizeWeight(0.5);
        spContent.setContinuousLayout(true); 
        spContent.setBorder(null);
        
        pTrend.setBorder(BorderFactory.createCompoundBorder(
        		new EmptyBorder(0, 0, 0, 7), pTrend.getBorder()));
        pActivity.setBorder(BorderFactory.createCompoundBorder(
        		new EmptyBorder(0, 7, 0, 0), pActivity.getBorder()));
       
        this.add(spContent, BorderLayout.CENTER);
		loadDashboardData();
	}
	
	private JPanel createKpiCard(String title, JLabel valueLabel, Color color) {
		JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color, 2, true),
                new EmptyBorder(15, 15, 15, 15)
        ));

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Arial", Font.PLAIN, 14));
        lblTitle.setForeground(Color.DARK_GRAY);
        lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);

		valueLabel.setFont(new Font("Arial", Font.BOLD, 28));
		valueLabel.setForeground(color);
		valueLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(lblTitle);
        card.add(Box.createRigidArea(new Dimension(0, 10)));
		card.add(valueLabel);

        return card;
	}

	private void loadDashboardData() {
		// Tạo SwingWorker để load cả thống kê KPI, jobs và xu hướng 30 ngày ở background
		SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
			private DashboardStats stats;
			private List<ProcessingJob> jobs;
			private DashboardTrendDto trend;

			@Override
			protected Void doInBackground() {
				stats = dashboardRepository.fetchStats();
				jobs = getRecentJobsUseCase.execute(20);
				// Tạo usecase và gọi
				GetDashboardTrendUseCase trendUseCase = new GetDashboardTrendUseCase(
						new JdbcEvaluationResultRepository(),
						new JdbcAnalysisTagRepository(),
						new JdbcAnalysisResultRepository(),
						new JdbcSubmissionRepository()
				);
				trend = trendUseCase.execute();
				return null;
			}

			@Override
			protected void done() {
				applyStats(stats);
				populateJobs(jobs);
				// Cập nhật text report bằng dữ liệu xu hướng
				if (trend != null) {
					txtReport.setText(buildReport(trend));
				}
			}
		};
		worker.execute();
	}

	private void applyStats(DashboardStats stats) {
		if (stats == null) {
			return;
		}

		lblTotalUsers.setText(String.valueOf(stats.totalUsers()));
		lblTotalSubmissions.setText(String.valueOf(stats.totalSubmissions()));
		lblAnalyzedSubmissions.setText(String.valueOf(stats.analyzedSubmissions()));
		lblRunningJobs.setText(String.valueOf(stats.runningJobs()));
		// Ghi chú: buildReport cho xu hướng 30 ngày sẽ được cập nhật khi SwingWorker hoàn thành.
		// Ở đây giữ nguyên text chờ tải dữ liệu hoặc hiển thị thông tin tóm tắt ngắn.
		txtReport.setText("Đang tải xu hướng 30 ngày...\n\n" + buildReportPlaceholder(stats));
	}

	private String buildReportPlaceholder(DashboardStats stats) {
		StringBuilder builder = new StringBuilder();
		builder.append("Tóm tắt hệ thống:\n");
		builder.append("- Tổng user: ").append(stats.totalUsers()).append('\n');
		builder.append("- Tổng bài nộp: ").append(stats.totalSubmissions()).append('\n');
		builder.append("- Đã chấm: ").append(stats.analyzedSubmissions()).append('\n');
		builder.append("- Jobs chạy: ").append(stats.runningJobs());
		return builder.toString();
	}

	/**
	 * Tạo báo cáo text từ DTO xu hướng 30 ngày.
	 * Làm tròn số thập phân 1 chữ số theo yêu cầu.
	 */
	private String buildReport(DashboardTrendDto trend) {
		StringBuilder b = new StringBuilder();
		b.append("Thống kê trong 30 ngày qua:\n\n");
		double avg = Math.round(trend.avgScore() * 10.0) / 10.0;
		b.append("• Điểm đánh giá trung bình: ").append(avg).append(" / 100\n");
		// Thuật toán: nối tối đa 2 thuật toán đầu
		List<String> algos = trend.topAlgorithms();
		String algosStr = "N/A";
		if (algos != null && !algos.isEmpty()) {
			int take = Math.min(2, algos.size());
			algosStr = String.join(", ", algos.subList(0, take));
		}
		b.append("• Thuật toán dùng nhiều nhất: ").append(algosStr).append("\n");
		// Tỷ lệ nghi vấn AI: làm tròn 1 chữ số
		double ai = Math.round(trend.aiUsageRatio() * 10.0) / 10.0;
		b.append("• Tỷ lệ nghi vấn dùng AI code: ").append(ai).append("% \n");
		b.append("• Nền tảng sôi động nhất: ").append(trend.topPlatform());
		return b.toString();
	}

	private void populateJobs(List<ProcessingJob> jobs) {
		activityModel.setRowCount(0);
		if (jobs == null || jobs.isEmpty()) {
			return;
		}

		for (ProcessingJob job : jobs) {
			activityModel.addRow(new Object[] {
				formatInstant(job.createdAt()),
				job.jobType(),
				job.status()
			});
		}
	}

	private String formatInstant(Instant instant) {
		if (instant == null) {
			return "N/A";
		}
		return timeFormatter.format(instant);
	}
}
