package ui.viewmodel;

import com.google.gson.Gson;
import domain.service.ScoreCalculator;
import domain.service.SkillLevelClassifier;
import infrastructure.ai.parser.AnalysisResponseParser;
import infrastructure.ai.prompt.PromptTemplateFactory;
import infrastructure.ai.provider.AiProviderClient;
import infrastructure.ai.provider.AnthropicClient;
import infrastructure.ai.provider.OpenAiClient;
import infrastructure.ai.provider.GeminiClient;
import infrastructure.ai.provider.GroqClient;
import infrastructure.crawl.CodeforcesCrawler;
import infrastructure.crawl.VjudgeCrawler;
import infrastructure.database.repository.JdbcTrackedAccountRepository;
import infrastructure.database.repository.JdbcUserRepository;
import infrastructure.database.repository.JdbcAnalysisResultRepository;
import infrastructure.database.repository.JdbcEvaluationResultRepository;
import infrastructure.database.repository.JdbcSubmissionRepository;
import infrastructure.scheduler.ApplicationScheduler;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.Locale;
import java.util.prefs.Preferences;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import service.usecase.AnalyzeSubmissionsUseCase;
import service.usecase.CrawlSubmissionsUseCase;
import service.usecase.EvaluateUserUseCase;
import service.usecase.RegisterTrackedAccountUseCase;
import service.usecase.RegisterUserUseCase;
import ui.controller.UserController;

public class MainFrame extends JFrame {
	private final CardLayout cardLayout;
	private final JPanel pCard;
	private final Preferences preferences;
	private final ApplicationScheduler applicationScheduler;
	private ManualGrade manualGradePanel;

	public static void main(String[] args) {
		SwingUtilities.invokeLater(() -> {
			try {
				UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
			} catch (ClassNotFoundException | InstantiationException | IllegalAccessException | javax.swing.UnsupportedLookAndFeelException ex) {
				System.err.println("[MainFrame] Không thể thiết lập giao diện hệ điều hành: " + ex.getMessage());
			}
			new MainFrame();
		});
	}

	public MainFrame() {
		this.preferences = Preferences.userNodeForPackage(MainFrame.class);
		this.setTitle("CodeAI - Code Analyzer System");
		this.setSize(1000, 650);
		this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		this.setLocationRelativeTo(null);
		this.setLayout(new BorderLayout());

		JPanel pSidebar = createSidebar();
		this.add(pSidebar, BorderLayout.WEST);

		cardLayout = new CardLayout();
		pCard = new JPanel(cardLayout);

		pCard.add(new Dashboard(), "DASHBOARD");
		pCard.add(createUserManagementPanel(), "ACCOUNT");
		pCard.add(createManualGradePanel(), "MANUAL_GRADE");
		pCard.add(new SystemConfiguration(), "SYSTEM_CONFIGURATION");

		this.add(pCard, BorderLayout.CENTER);

		JPanel pStatus = new JPanel(new FlowLayout(FlowLayout.LEFT));
		pStatus.setBorder(new EmptyBorder(2, 5, 2, 5));
		pStatus.add(new JLabel("Trạng thái: Sẵn sàng | Claude AI | Crawl định kỳ: 1 ngày/lần"));
		add(pStatus, BorderLayout.SOUTH);

		this.applicationScheduler = createApplicationScheduler();
		if (this.applicationScheduler != null) {
			this.applicationScheduler.start();
		}

		this.addWindowListener(new java.awt.event.WindowAdapter() {
			@Override
			public void windowClosing(java.awt.event.WindowEvent e) {
				if (applicationScheduler != null) {
					applicationScheduler.shutdown();
				}
			}
		});

		this.setVisible(true);
	}

	private UserManagement createUserManagementPanel() {
		JdbcUserRepository userRepository = new JdbcUserRepository();
		JdbcTrackedAccountRepository trackedAccountRepository = new JdbcTrackedAccountRepository();
		UserController controller = new UserController(
			new RegisterUserUseCase(userRepository),
			new RegisterTrackedAccountUseCase(userRepository, trackedAccountRepository),
			userRepository,
			trackedAccountRepository
		);

		CrawlSubmissionsUseCase crawlUseCase = new CrawlSubmissionsUseCase(
			trackedAccountRepository,
			new JdbcSubmissionRepository(),
			new CodeforcesCrawler(resolveRetryLimit()),
			new VjudgeCrawler(resolveRetryLimit())
		);

		return new UserManagement(controller, crawlUseCase, userRepository, trackedAccountRepository);
	}

	private ManualGrade createManualGradePanel() {
		manualGradePanel = new ManualGrade(
			createCrawlSubmissionsUseCase(),
			createAnalyzeSubmissionsUseCase(),
			createEvaluateUserUseCase()
		);
		return manualGradePanel;
	}

	private CrawlSubmissionsUseCase createCrawlSubmissionsUseCase() {
		int retryLimit = resolveRetryLimit();
		return new CrawlSubmissionsUseCase(
			new JdbcTrackedAccountRepository(),
			new JdbcSubmissionRepository(),
			new CodeforcesCrawler(retryLimit),
			new VjudgeCrawler(retryLimit)
		);
	}

	private AnalyzeSubmissionsUseCase createAnalyzeSubmissionsUseCase() {
		AiProviderClient aiProviderClient = createAiProviderClient();
		if (aiProviderClient == null) {
			return null;
		}

		String provider = defaultIfBlank(readConfigValue("codeai.ai.provider", "AI_PROVIDER"), "Claude");
		provider = normalizeProvider(provider);
		String model = resolveModelForProvider(provider);

		return new AnalyzeSubmissionsUseCase(
			new JdbcSubmissionRepository(),
			new JdbcAnalysisResultRepository(),
			new PromptTemplateFactory(),
			aiProviderClient,
			new AnalysisResponseParser(),
			new Gson(),
			provider,
			model,
			"v1"
		);
	}

	private AiProviderClient createAiProviderClient() {
		String provider = defaultIfBlank(readConfigValue("codeai.ai.provider", "AI_PROVIDER"), "Claude");
		if (isOpenAiProvider(provider)) {
			String apiKey = readConfigValue("codeai.openai.apiKey", "OPENAI_API_KEY");
			if (apiKey == null || apiKey.isBlank()) {
				return null;
			}

			String model = defaultIfBlank(readConfigValue("codeai.openai.model", "OPENAI_MODEL"), "gpt-4o-mini");
			String endpoint = defaultIfBlank(readConfigValue("codeai.openai.endpoint", "OPENAI_ENDPOINT"), "https://api.openai.com/v1/chat/completions");
			return new OpenAiClient(HttpClient.newHttpClient(), new Gson(), URI.create(endpoint), apiKey, model);
		}

		if (isGeminiProvider(provider)) {
			String apiKey = readConfigValue("codeai.gemini.apiKey", "GEMINI_API_KEY");
			if (apiKey == null || apiKey.isBlank()) {
				return null;
			}

			String model = defaultIfBlank(readConfigValue("codeai.gemini.model", "GEMINI_MODEL"), "gemini-1.5-flash-latest");
			String endpoint = defaultIfBlank(readConfigValue("codeai.gemini.endpoint", "GEMINI_ENDPOINT"), "https://generativelanguage.googleapis.com/v1beta/models");
			return new GeminiClient(HttpClient.newHttpClient(), new Gson(), URI.create(endpoint), apiKey, model);
		}

		if (isGroqProvider(provider)) {
			String apiKey = readConfigValue("codeai.groq.apiKey", "GROQ_API_KEY");
			if (apiKey == null || apiKey.isBlank()) {
				return null;
			}

			String model = defaultIfBlank(readConfigValue("codeai.groq.model", "GROQ_MODEL"), "llama-3.1-8b-instant");
			String endpoint = defaultIfBlank(readConfigValue("codeai.groq.endpoint", "GROQ_ENDPOINT"), "https://api.groq.com/openai/v1/chat/completions");
			return new GroqClient(HttpClient.newHttpClient(), new Gson(), URI.create(endpoint), apiKey, model);
		}

		String apiKey = readConfigValue("codeai.claude.apiKey", "ANTHROPIC_API_KEY");
		if (apiKey == null || apiKey.isBlank()) {
			return null;
		}

		String model = defaultIfBlank(readConfigValue("codeai.claude.model", "ANTHROPIC_MODEL"), "claude-3-5-haiku-latest");
		String endpoint = defaultIfBlank(readConfigValue("codeai.claude.endpoint", "ANTHROPIC_ENDPOINT"), "https://api.anthropic.com/v1/messages");
		return new AnthropicClient(HttpClient.newHttpClient(), new Gson(), URI.create(endpoint), apiKey, model);
	}

	private EvaluateUserUseCase createEvaluateUserUseCase() {
		return new EvaluateUserUseCase(
			new JdbcSubmissionRepository(),
			new JdbcAnalysisResultRepository(),
			new JdbcEvaluationResultRepository(),
			new ScoreCalculator(),
			new SkillLevelClassifier()
		);
	}

	private UserController createUserController() {
		JdbcUserRepository userRepository = new JdbcUserRepository();
		JdbcTrackedAccountRepository trackedAccountRepository = new JdbcTrackedAccountRepository();
		return new UserController(
			new RegisterUserUseCase(userRepository),
			new RegisterTrackedAccountUseCase(userRepository, trackedAccountRepository),
			userRepository,
			trackedAccountRepository
		);
	}

	private ApplicationScheduler createApplicationScheduler() {
		AnalyzeSubmissionsUseCase analyzeSubmissionsUseCase = createAnalyzeSubmissionsUseCase();
		if (manualGradePanel != null) {
			manualGradePanel.setAnalyzeSubmissionsUseCase(analyzeSubmissionsUseCase);
		}
		if (analyzeSubmissionsUseCase == null) {
			return null;
		}

		return new ApplicationScheduler(
			new JdbcUserRepository(),
			createCrawlSubmissionsUseCase(),
			analyzeSubmissionsUseCase,
			resolveSchedulerPeriodMinutes()
		);
	}

	private String readConfigValue(String propertyName, String envName) {
		String value = System.getProperty(propertyName);
		if (value == null || value.isBlank()) {
			value = preferences.get(propertyName, null);
		}
		if (value == null || value.isBlank()) {
			value = System.getenv(envName);
		}
		return value;
	}

	private String defaultIfBlank(String value, String defaultValue) {
		return value == null || value.isBlank() ? defaultValue : value;
	}

	private boolean isOpenAiProvider(String provider) {
		return provider != null && provider.trim().equalsIgnoreCase("OpenAI");
	}

	private boolean isGeminiProvider(String provider) {
		return provider != null && provider.trim().equalsIgnoreCase("Gemini");
	}

	private boolean isGroqProvider(String provider) {
		return provider != null && provider.trim().equalsIgnoreCase("Groq");
	}

	private String normalizeProvider(String provider) {
		if (isOpenAiProvider(provider)) {
			return "OpenAI";
		}
		if (isGeminiProvider(provider)) {
			return "Gemini";
		}
		if (isGroqProvider(provider)) {
			return "Groq";
		}
		return "Claude";
	}

	private String resolveModelForProvider(String provider) {
		switch (provider) {
			case "OpenAI":
				return defaultIfBlank(readConfigValue("codeai.openai.model", "OPENAI_MODEL"), "gpt-4o-mini");
			case "Gemini":
				return defaultIfBlank(readConfigValue("codeai.gemini.model", "GEMINI_MODEL"), "gemini-1.5-flash-latest");
			case "Groq":
				return defaultIfBlank(readConfigValue("codeai.groq.model", "GROQ_MODEL"), "llama-3.1-8b-instant");
			case "Claude":
			default:
				return defaultIfBlank(readConfigValue("codeai.claude.model", "ANTHROPIC_MODEL"), "claude-3-5-haiku-latest");
		}
	}

	private int resolveRetryLimit() {
		String rawValue = defaultIfBlank(readConfigValue("app.crawl.retry_limit", "APP_CRAWL_RETRY_LIMIT"), "3");
		try {
			return Math.max(1, Integer.parseInt(rawValue.trim()));
		} catch (NumberFormatException ex) {
			return 3;
		}
	}

	private long resolveSchedulerPeriodMinutes() {
		String interval = defaultIfBlank(readConfigValue("app.scheduler.cron", "APP_SCHEDULER_CRON"), "1_DAY");
		String normalized = interval.trim().toUpperCase(Locale.ROOT);
		switch (normalized) {
			case "12_HOURS":
				return 12L * 60L;
			case "3_DAYS":
				return 3L * 24L * 60L;
			case "1_WEEK":
				return 7L * 24L * 60L;
			case "1_DAY":
			default:
				return 24L * 60L;
		}
	}

	private JPanel createSidebar() {
		JPanel sidebar = new JPanel();
		sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
		sidebar.setPreferredSize(new Dimension(200, 0));
		sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Color.LIGHT_GRAY));
		sidebar.setBackground(new Color(240, 245, 250));

		JLabel lblTitle = new JLabel("WELCOME TO CODE AI");
		lblTitle.setFont(new Font("Arial", Font.BOLD, 14));
		lblTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
		lblTitle.setBorder(new EmptyBorder(15, 0, 15, 0));
		sidebar.add(lblTitle);

		JButton btnDashboard = createMenuButton("1. Dashboard");
		JButton btnAccount = createMenuButton("2. Quan ly Tai khoan");
		JButton btnGrade = createMenuButton("3. Cham diem Thu cong");
		JButton btnConfig = createMenuButton("4. Cau hinh He thong");

		sidebar.add(btnDashboard);
		sidebar.add(btnAccount);
		sidebar.add(btnGrade);
		sidebar.add(btnConfig);

		btnDashboard.addActionListener(e -> cardLayout.show(pCard, "DASHBOARD"));
		btnAccount.addActionListener(e -> cardLayout.show(pCard, "ACCOUNT"));
		btnGrade.addActionListener(e -> cardLayout.show(pCard, "MANUAL_GRADE"));
		btnConfig.addActionListener(e -> cardLayout.show(pCard, "SYSTEM_CONFIGURATION"));

		return sidebar;
	}

	private JButton createMenuButton(String text) {
		JButton btn = new JButton(text);
		btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
		btn.setAlignmentX(Component.CENTER_ALIGNMENT);
		btn.setFocusPainted(false);
		btn.setHorizontalAlignment(SwingConstants.LEFT);
		btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
		return btn;
	}
}
