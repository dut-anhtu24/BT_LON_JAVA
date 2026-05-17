package infrastructure.ai.provider;

import infrastructure.ai.client.AIClient;
import infrastructure.ai.parser.AnalysisResponseParser;
import infrastructure.ai.prompt.PromptTemplateFactory;
import com.google.gson.Gson;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.Objects;
import service.dto.AnalysisRequest;
import service.dto.AnalysisResponse;

public class OpenAIProviderClient implements AIClient {
    private final PromptTemplateFactory promptTemplateFactory;
    private final AiProviderClient aiProviderClient;
    private final AnalysisResponseParser analysisResponseParser;
    private final String providerName;
    private final String modelName;
    private final String schemaVersion;

    public OpenAIProviderClient(
        PromptTemplateFactory promptTemplateFactory,
        AnalysisResponseParser analysisResponseParser
    ) {
        this(
            promptTemplateFactory,
            createDefaultProviderClient(),
            analysisResponseParser,
            "Claude",
            defaultIfBlank(readConfigValue("codeai.claude.model", "ANTHROPIC_MODEL"), "claude-3-5-haiku-latest"),
            "v1"
        );
    }

    public OpenAIProviderClient(
        PromptTemplateFactory promptTemplateFactory,
        AiProviderClient aiProviderClient,
        AnalysisResponseParser analysisResponseParser
    ) {
        this(promptTemplateFactory, aiProviderClient, analysisResponseParser, "Claude", "unknown", "v1");
    }

    public OpenAIProviderClient(
        PromptTemplateFactory promptTemplateFactory,
        AiProviderClient aiProviderClient,
        AnalysisResponseParser analysisResponseParser,
        String providerName,
        String modelName,
        String schemaVersion
    ) {
        this.promptTemplateFactory = Objects.requireNonNull(promptTemplateFactory, "promptTemplateFactory must not be null");
        this.aiProviderClient = aiProviderClient;
        this.analysisResponseParser = Objects.requireNonNull(analysisResponseParser, "analysisResponseParser must not be null");
        this.providerName = normalizeValue(providerName, "Claude");
        this.modelName = normalizeValue(modelName, "unknown");
        this.schemaVersion = normalizeValue(schemaVersion, "v1");
    }

    @Override
    public AnalysisResponse analyze(AnalysisRequest request) {
        if (aiProviderClient == null) {
            throw new IllegalStateException(
                "Claude provider is not configured. Set ANTHROPIC_API_KEY or codeai.claude.apiKey before calling analyze()."
            );
        }

        String prompt = promptTemplateFactory.buildAnalysisPrompt(request);
        String rawResponse = aiProviderClient.generate(prompt);
        return analysisResponseParser.parse(rawResponse, providerName, modelName, schemaVersion);
    }

    private static AiProviderClient createDefaultProviderClient() {
        String apiKey = readConfigValue("codeai.claude.apiKey", "ANTHROPIC_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            return null;
        }

        String model = defaultIfBlank(readConfigValue("codeai.claude.model", "ANTHROPIC_MODEL"), "claude-3-5-haiku-latest");
        String endpoint = defaultIfBlank(readConfigValue("codeai.claude.endpoint", "ANTHROPIC_ENDPOINT"), "https://api.anthropic.com/v1/messages");

        return new AnthropicClient(HttpClient.newHttpClient(), new Gson(), URI.create(endpoint), apiKey, model);
    }

    private static String readConfigValue(String propertyName, String envName) {
        String value = System.getProperty(propertyName);
        if (value == null || value.isBlank()) {
            value = System.getenv(envName);
        }
        return value;
    }

    private static String defaultIfBlank(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private String normalizeValue(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
