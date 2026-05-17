package ui.viewmodel;

import com.google.gson.Gson;
import infrastructure.ai.provider.AnthropicClient;
import infrastructure.ai.provider.OpenAiClient;
import infrastructure.ai.provider.GeminiClient;
import infrastructure.ai.provider.GroqClient;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.Locale;
import java.util.prefs.Preferences;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSpinner;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JTextArea;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import infrastructure.ai.provider.AiProviderClient;

public class SystemConfiguration extends JPanel {
    private static final String PREF_PROVIDER = "codeai.ai.provider";
    private static final String PREF_CLAUDE_KEY = "codeai.claude.apiKey";
    private static final String PREF_CLAUDE_MODEL = "codeai.claude.model";
    private static final String PREF_CLAUDE_ENDPOINT = "codeai.claude.endpoint";
    private static final String PREF_OPENAI_KEY = "codeai.openai.apiKey";
    private static final String PREF_OPENAI_MODEL = "codeai.openai.model";
    private static final String PREF_OPENAI_ENDPOINT = "codeai.openai.endpoint";
    private static final String PREF_GEMINI_KEY = "codeai.gemini.apiKey";
    private static final String PREF_GEMINI_MODEL = "codeai.gemini.model";
    private static final String PREF_GEMINI_ENDPOINT = "codeai.gemini.endpoint";
    private static final String PREF_GROQ_KEY = "codeai.groq.apiKey";
    private static final String PREF_GROQ_MODEL = "codeai.groq.model";
    private static final String PREF_GROQ_ENDPOINT = "codeai.groq.endpoint";
    private static final String PREF_SYNC_INTERVAL = "app.scheduler.cron";
    private static final String PREF_RETRY_LIMIT = "app.crawl.retry_limit";
    private static final String PREF_RETENTION_DAYS = "app.data.retention_days";

    private static final String DEFAULT_CLAUDE_MODEL = "claude-3-5-haiku-latest";
    private static final String DEFAULT_CLAUDE_ENDPOINT = "https://api.anthropic.com/v1/messages";
    private static final String DEFAULT_OPENAI_MODEL = "gpt-4o-mini";
    private static final String DEFAULT_OPENAI_ENDPOINT = "https://api.openai.com/v1/chat/completions";
    private static final String DEFAULT_GEMINI_MODEL = "gemini-1.5-flash-latest";
    private static final String DEFAULT_GEMINI_ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models";
    private static final String DEFAULT_GROQ_MODEL = "llama-3.1-8b-instant";
    private static final String DEFAULT_GROQ_ENDPOINT = "https://api.groq.com/openai/v1/chat/completions";

    private final Preferences preferences;

    private JComboBox<String> cmbAiProvider;
    private JTextField txtAiModel;
    private JLabel lblApiKey;
    private JPasswordField txtApiKey;
    private JComboBox<String> cmbSyncInterval;
    private JSpinner spRetryLimit;
    private JComboBox<String> cmbDataRetention;
    private JButton btnReset;
    private JButton btnSave;
    private JButton btnTestConnect;
    private JButton btnListModels;

    public SystemConfiguration() {
        this.preferences = Preferences.userNodeForPackage(SystemConfiguration.class);

        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(15, 15, 15, 15));
        setBackground(Color.WHITE);

        JPanel configContainer = new JPanel();
        configContainer.setLayout(new BoxLayout(configContainer, BoxLayout.Y_AXIS));
        configContainer.setBackground(Color.WHITE);

        configContainer.add(createAiConfigSection());
        configContainer.add(Box.createRigidArea(new Dimension(0, 15)));
        configContainer.add(createCrawlerConfigSection());
        configContainer.add(Box.createRigidArea(new Dimension(0, 15)));
        configContainer.add(createDatabaseConfigSection());

        JScrollPane scrollPane = new JScrollPane(configContainer);
        scrollPane.setBorder(null);
        add(scrollPane, BorderLayout.CENTER);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actionPanel.setBackground(Color.WHITE);

        btnReset = new JButton("Khôi phục mặc định");
        btnSave = new JButton("Lưu cấu hình");
        btnSave.setBackground(new Color(74, 144, 226));
        btnSave.setForeground(Color.WHITE);
        btnSave.setFocusPainted(false);

        actionPanel.add(btnReset);
        actionPanel.add(btnSave);
        add(actionPanel, BorderLayout.SOUTH);

        wireEvents();
        loadSettings();
    }

    private JPanel createAiConfigSection() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.LIGHT_GRAY),
            "Cấu hình Trí tuệ Nhân tạo (AI)",
            TitledBorder.LEFT, TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 14)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Nhà cung cấp (Provider):"), gbc);
        cmbAiProvider = new JComboBox<>(new String[] {"Claude", "OpenAI", "Gemini", "Groq"});
        gbc.gridx = 1; gbc.gridy = 0; gbc.weightx = 1;
        panel.add(cmbAiProvider, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Model phân tích:"), gbc);
        txtAiModel = new JTextField(DEFAULT_CLAUDE_MODEL);
        gbc.gridx = 1; gbc.gridy = 1; gbc.weightx = 1;
        panel.add(txtAiModel, gbc);

        gbc.gridx = 0; gbc.gridy = 2;
        lblApiKey = new JLabel("API Key Claude:");
        panel.add(lblApiKey, gbc);

        JPanel keyPanel = new JPanel(new BorderLayout(5, 0));
        keyPanel.setBackground(Color.WHITE);
        txtApiKey = new JPasswordField(24);
        btnTestConnect = new JButton("Kiểm tra kết nối");
        btnListModels = new JButton("List Models");
        btnListModels.setEnabled(false);
        JPanel buttonBox = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        buttonBox.setBackground(Color.WHITE);
        buttonBox.add(btnListModels);
        buttonBox.add(btnTestConnect);
        keyPanel.add(txtApiKey, BorderLayout.CENTER);
        keyPanel.add(buttonBox, BorderLayout.EAST);

        gbc.gridx = 1; gbc.gridy = 2; gbc.weightx = 1;
        panel.add(keyPanel, gbc);

        return panel;
    }

    private JPanel createCrawlerConfigSection() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.LIGHT_GRAY),
            "Cấu hình Crawler & Lên lịch (Scheduler)",
            TitledBorder.LEFT, TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 14)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Chu kỳ đồng bộ:"), gbc);
        cmbSyncInterval = new JComboBox<>(new String[] {"12 giờ 1 lần", "1 ngày 1 lần", "3 ngày 1 lần", "1 tuần 1 lần"});
        gbc.gridx = 1; gbc.gridy = 0; gbc.weightx = 1;
        panel.add(cmbSyncInterval, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Giới hạn Retry crawler:"), gbc);
        spRetryLimit = new JSpinner(new SpinnerNumberModel(3, 1, 10, 1));
        gbc.gridx = 1; gbc.gridy = 1; gbc.weightx = 1;
        panel.add(spRetryLimit, gbc);

        return panel;
    }

    private JPanel createDatabaseConfigSection() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.LIGHT_GRAY),
            "Cấu hình Dữ liệu (Database Retention)",
            TitledBorder.LEFT, TitledBorder.TOP,
            new Font("Arial", Font.BOLD, 14)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 10, 8, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Lưu trữ Source Code trong:"), gbc);
        cmbDataRetention = new JComboBox<>(new String[] {"30 Ngày", "60 Ngày", "90 Ngày", "Vĩnh viễn"});
        gbc.gridx = 1; gbc.gridy = 0; gbc.weightx = 1;
        panel.add(cmbDataRetention, gbc);

        JLabel lblHint = new JLabel("<html><i>Sau khoảng thời gian này, Source Code có thể được ẩn/thu hồi để tiết kiệm dung lượng.</i></html>");
        lblHint.setForeground(Color.GRAY);
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 2;
        panel.add(lblHint, gbc);

        return panel;
    }

    private void wireEvents() {
        btnSave.addActionListener(e -> saveSettings());
        btnReset.addActionListener(e -> resetDefaults());
        btnTestConnect.addActionListener(e -> testConnectionAsync());
        btnListModels.addActionListener(e -> listModelsAsync());
        cmbAiProvider.addActionListener(e -> updateDefaultModelForSelectedProvider());
        cmbAiProvider.addActionListener(e -> updateApiKeyLabel());
    }

    private void loadSettings() {
        String provider = preferences.get(PREF_PROVIDER, "Claude");
        cmbAiProvider.setSelectedItem(provider);
        txtAiModel.setText(getStoredModelForProvider(provider));
        txtApiKey.setText(getStoredKeyForProvider(provider));
        cmbSyncInterval.setSelectedItem(labelFromCron(preferences.get(PREF_SYNC_INTERVAL, "1_DAY")));
        spRetryLimit.setValue(preferences.getInt(PREF_RETRY_LIMIT, 3));
        cmbDataRetention.setSelectedItem(labelFromRetentionDays(preferences.getInt(PREF_RETENTION_DAYS, 90)));
        updateDefaultModelForSelectedProvider();
        updateApiKeyLabel();
    }

    private void saveSettings() {
        String provider = selectedProvider();
        String apiKey = new String(txtApiKey.getPassword()).trim();
        String model = txtAiModel.getText().trim();
        String schedulerCron = cronFromLabel(String.valueOf(cmbSyncInterval.getSelectedItem()));
        int retryLimit = (Integer) spRetryLimit.getValue();
        int retentionDays = retentionDaysFromLabel(String.valueOf(cmbDataRetention.getSelectedItem()));

        if (apiKey.isEmpty()) {
            showError("Vui lòng nhập API Key.");
            return;
        }

        preferences.put(PREF_PROVIDER, provider);
        preferences.put(providerKey(provider), apiKey);
        preferences.put(providerModel(provider), model.isBlank() ? defaultModelForProvider(provider) : model);
        preferences.put(providerEndpoint(provider), defaultEndpointForProvider(provider));
        preferences.put(PREF_SYNC_INTERVAL, schedulerCron);
        preferences.putInt(PREF_RETRY_LIMIT, retryLimit);
        preferences.putInt(PREF_RETENTION_DAYS, retentionDays);

        System.setProperty("codeai.ai.provider", provider);
        System.setProperty(providerKey(provider), apiKey);
        System.setProperty(providerModel(provider), model.isBlank() ? defaultModelForProvider(provider) : model);
        System.setProperty(providerEndpoint(provider), defaultEndpointForProvider(provider));
        System.setProperty("app.scheduler.cron", schedulerCron);
        System.setProperty("app.crawl.retry_limit", String.valueOf(retryLimit));
        System.setProperty("app.data.retention_days", String.valueOf(retentionDays));

        JOptionPane.showMessageDialog(
            this,
            "Đã lưu cấu hình thành công. Màn hình phân tích sẽ dùng provider mới cho lần khởi tạo tiếp theo.",
            "Thành công",
            JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void resetDefaults() {
        cmbAiProvider.setSelectedItem("Claude");
        txtAiModel.setText(DEFAULT_CLAUDE_MODEL);
        txtApiKey.setText("");
        cmbSyncInterval.setSelectedItem("1 ngày 1 lần");
        spRetryLimit.setValue(3);
        cmbDataRetention.setSelectedItem("90 Ngày");
    }

    private void testConnectionAsync() {
        String provider = selectedProvider();
        String apiKey = new String(txtApiKey.getPassword()).trim();
        String model = txtAiModel.getText().trim();

        if (apiKey.isEmpty()) {
            showError("Vui lòng nhập API Key trước khi kiểm tra.");
            return;
        }

        setBusyState(true);
        SwingWorker<String, Void> worker = new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                AiProviderClient client = buildClient(provider, apiKey, model);
                return client.generate("Reply with only OK.");
            }

            @Override
            protected void done() {
                try {
                    String response = get();
                    JOptionPane.showMessageDialog(
                        SystemConfiguration.this,
                        "Kết nối thành công. Phản hồi: " + response,
                        "Thành công",
                        JOptionPane.INFORMATION_MESSAGE
                    );
                } catch (Exception ex) {
                    showError("Kết nối thất bại: " + ex.getMessage());
                    System.err.println("[API ERROR]: Kết nối thất bại" + ex.getMessage());
                } finally {
                    setBusyState(false);
                }
            }
        };
        worker.execute();
    }

    private void listModelsAsync() {
        String provider = selectedProvider();
        if (!isGeminiProvider(provider)) {
            showError("List Models chi ho tro cho Gemini.");
            return;
        }

        String apiKey = new String(txtApiKey.getPassword()).trim();
        if (apiKey.isEmpty()) {
            showError("Vui lòng nhập API Key trước khi lấy danh sách model.");
            return;
        }

        setBusyState(true);
        SwingWorker<String, Void> worker = new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                GeminiClient client = new GeminiClient(
                    HttpClient.newHttpClient(),
                    new Gson(),
                    URI.create(defaultEndpointForProvider(provider)),
                    apiKey,
                    txtAiModel.getText().trim().isBlank() ? DEFAULT_GEMINI_MODEL : txtAiModel.getText().trim()
                );
                java.util.List<String> models = client.listModels();
                if (models.isEmpty()) {
                    return "Khong co model nao.";
                }
                StringBuilder builder = new StringBuilder();
                for (String name : models) {
                    builder.append("- ").append(name).append('\n');
                }
                return builder.toString().trim();
            }

            @Override
            protected void done() {
                try {
                    String content = get();
                    JTextArea area = new JTextArea(content, 18, 50);
                    area.setEditable(false);
                    JOptionPane.showMessageDialog(
                        SystemConfiguration.this,
                        new JScrollPane(area),
                        "Gemini Models",
                        JOptionPane.INFORMATION_MESSAGE
                    );
                } catch (Exception ex) {
                    showError("Lay danh sach model that bai: " + ex.getMessage());
                } finally {
                    setBusyState(false);
                }
            }
        };
        worker.execute();
    }

    private AiProviderClient buildClient(String provider, String apiKey, String model) {
        if (isOpenAiProvider(provider)) {
            return new OpenAiClient(
                HttpClient.newHttpClient(),
                new Gson(),
                URI.create(defaultEndpointForProvider(provider)),
                apiKey,
                model.isBlank() ? DEFAULT_OPENAI_MODEL : model
            );
        }

        if (isGeminiProvider(provider)) {
            return new GeminiClient(
                HttpClient.newHttpClient(),
                new Gson(),
                URI.create(defaultEndpointForProvider(provider)),
                apiKey,
                model.isBlank() ? DEFAULT_GEMINI_MODEL : model
            );
        }

        if (isGroqProvider(provider)) {
            return new GroqClient(
                HttpClient.newHttpClient(),
                new Gson(),
                URI.create(defaultEndpointForProvider(provider)),
                apiKey,
                model.isBlank() ? DEFAULT_GROQ_MODEL : model
            );
        }

        return new AnthropicClient(
            HttpClient.newHttpClient(),
            new Gson(),
            URI.create(defaultEndpointForProvider(provider)),
            apiKey,
            model.isBlank() ? DEFAULT_CLAUDE_MODEL : model
        );
    }

    private void updateDefaultModelForSelectedProvider() {
        String provider = selectedProvider();
        if (txtAiModel.getText().isBlank() || isDefaultModelValue(txtAiModel.getText())) {
            txtAiModel.setText(defaultModelForProvider(provider));
        }
    }

    private boolean isDefaultModelValue(String value) {
        return value.equals(DEFAULT_CLAUDE_MODEL)
            || value.equals(DEFAULT_OPENAI_MODEL)
            || value.equals(DEFAULT_GEMINI_MODEL)
            || value.equals(DEFAULT_GROQ_MODEL);
    }

    private void updateApiKeyLabel() {
        String provider = selectedProvider();
        if (isOpenAiProvider(provider)) {
            lblApiKey.setText("API Key OpenAI:");
        } else if (isGeminiProvider(provider)) {
            lblApiKey.setText("API Key Gemini:");
        } else if (isGroqProvider(provider)) {
            lblApiKey.setText("API Key Groq:");
        } else {
            lblApiKey.setText("API Key Claude:");
        }
        btnListModels.setEnabled(isGeminiProvider(provider));
    }

    private void setBusyState(boolean busy) {
        btnSave.setEnabled(!busy);
        btnReset.setEnabled(!busy);
        btnTestConnect.setEnabled(!busy);
        btnListModels.setEnabled(!busy && isGeminiProvider(selectedProvider()));
        cmbAiProvider.setEnabled(!busy);
        cmbSyncInterval.setEnabled(!busy);
        spRetryLimit.setEnabled(!busy);
        cmbDataRetention.setEnabled(!busy);
        txtAiModel.setEnabled(!busy);
        txtApiKey.setEnabled(!busy);
    }

    private String selectedProvider() {
        return String.valueOf(cmbAiProvider.getSelectedItem());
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

    private String providerKey(String provider) {
        if (isOpenAiProvider(provider)) {
            return PREF_OPENAI_KEY;
        }
        if (isGeminiProvider(provider)) {
            return PREF_GEMINI_KEY;
        }
        if (isGroqProvider(provider)) {
            return PREF_GROQ_KEY;
        }
        return PREF_CLAUDE_KEY;
    }

    private String providerModel(String provider) {
        if (isOpenAiProvider(provider)) {
            return PREF_OPENAI_MODEL;
        }
        if (isGeminiProvider(provider)) {
            return PREF_GEMINI_MODEL;
        }
        if (isGroqProvider(provider)) {
            return PREF_GROQ_MODEL;
        }
        return PREF_CLAUDE_MODEL;
    }

    private String providerEndpoint(String provider) {
        if (isOpenAiProvider(provider)) {
            return PREF_OPENAI_ENDPOINT;
        }
        if (isGeminiProvider(provider)) {
            return PREF_GEMINI_ENDPOINT;
        }
        if (isGroqProvider(provider)) {
            return PREF_GROQ_ENDPOINT;
        }
        return PREF_CLAUDE_ENDPOINT;
    }

    private String defaultModelForProvider(String provider) {
        if (isOpenAiProvider(provider)) {
            return DEFAULT_OPENAI_MODEL;
        }
        if (isGeminiProvider(provider)) {
            return DEFAULT_GEMINI_MODEL;
        }
        if (isGroqProvider(provider)) {
            return DEFAULT_GROQ_MODEL;
        }
        return DEFAULT_CLAUDE_MODEL;
    }

    private String defaultEndpointForProvider(String provider) {
        if (isOpenAiProvider(provider)) {
            return DEFAULT_OPENAI_ENDPOINT;
        }
        if (isGeminiProvider(provider)) {
            return DEFAULT_GEMINI_ENDPOINT;
        }
        if (isGroqProvider(provider)) {
            return DEFAULT_GROQ_ENDPOINT;
        }
        return DEFAULT_CLAUDE_ENDPOINT;
    }

    private String getStoredModelForProvider(String provider) {
        return preferences.get(providerModel(provider), defaultModelForProvider(provider));
    }

    private String getStoredKeyForProvider(String provider) {
        return preferences.get(providerKey(provider), "");
    }

    private String cronFromLabel(String label) {
        if (label == null) {
            return "1_DAY";
        }

        switch (label) {
            case "12 giờ 1 lần":
                return "12_HOURS";
            case "3 ngày 1 lần":
                return "3_DAYS";
            case "1 tuần 1 lần":
                return "1_WEEK";
            case "1 ngày 1 lần":
            default:
                return "1_DAY";
        }
    }

    private String labelFromCron(String cron) {
        if (cron == null) {
            return "1 ngày 1 lần";
        }

        switch (cron.trim().toUpperCase(Locale.ROOT)) {
            case "12_HOURS":
                return "12 giờ 1 lần";
            case "3_DAYS":
                return "3 ngày 1 lần";
            case "1_WEEK":
                return "1 tuần 1 lần";
            case "1_DAY":
            default:
                return "1 ngày 1 lần";
        }
    }

    private int retentionDaysFromLabel(String label) {
        if (label == null) {
            return 90;
        }

        if (label.startsWith("30")) {
            return 30;
        }
        if (label.startsWith("60")) {
            return 60;
        }
        if (label.startsWith("90")) {
            return 90;
        }
        return 0;
    }

    private String labelFromRetentionDays(int days) {
        switch (days) {
            case 30:
                return "30 Ngày";
            case 60:
                return "60 Ngày";
            case 0:
                return "Vĩnh viễn";
            case 90:
            default:
                return "90 Ngày";
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Lỗi", JOptionPane.ERROR_MESSAGE);
    }
}
