package infrastructure.ai.provider;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public class AnthropicClient implements AiProviderClient {
    private static final String DEFAULT_ENDPOINT = "https://api.anthropic.com/v1/messages";
    private static final String DEFAULT_MODEL = "claude-3-5-haiku-latest";
    private static final String ANTHROPIC_VERSION = "2023-06-01";

    private final HttpClient httpClient;
    private final Gson gson;
    private final URI endpoint;
    private final String apiKey;
    private final String model;
    private final int maxTokens;

    public AnthropicClient(HttpClient httpClient, Gson gson, URI endpoint, String apiKey, String model) {
        this(httpClient, gson, endpoint, apiKey, model, 2048);
    }

    public AnthropicClient(
        HttpClient httpClient,
        Gson gson,
        URI endpoint,
        String apiKey,
        String model,
        int maxTokens
    ) {
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient must not be null");
        this.gson = Objects.requireNonNull(gson, "gson must not be null");
        this.endpoint = Objects.requireNonNull(endpoint, "endpoint must not be null");
        this.apiKey = requireNonBlank(apiKey, "apiKey must not be blank");
        this.model = requireNonBlank(model, "model must not be blank");
        this.maxTokens = Math.max(1, maxTokens);
    }

    public static AnthropicClient createDefault(HttpClient httpClient, Gson gson, String apiKey, String model) {
        return new AnthropicClient(
            httpClient,
            gson,
            URI.create(DEFAULT_ENDPOINT),
            apiKey,
            model == null || model.isBlank() ? DEFAULT_MODEL : model
        );
    }

    @Override
    public String generate(String prompt) {
        HttpRequest request = HttpRequest.newBuilder(endpoint)
            .header("x-api-key", apiKey)
            .header("anthropic-version", ANTHROPIC_VERSION)
            .header("content-type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(buildRequestBody(prompt), StandardCharsets.UTF_8))
            .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Anthropic request failed with status " + response.statusCode() + ": " + response.body());
            }
            return extractAssistantContent(response.body());
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to call Anthropic", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Anthropic request was interrupted", ex);
        }
    }

    private String buildRequestBody(String prompt) {
        JsonObject body = new JsonObject();
        body.addProperty("model", model);
        body.addProperty("max_tokens", maxTokens);
        body.addProperty("temperature", 0);
        body.addProperty(
            "system",
            "You are a strict JSON generator for competitive programming analysis. Return only valid JSON and nothing else."
        );

        JsonArray messages = new JsonArray();
        JsonObject userMessage = new JsonObject();
        userMessage.addProperty("role", "user");

        JsonArray content = new JsonArray();
        JsonObject textBlock = new JsonObject();
        textBlock.addProperty("type", "text");
        textBlock.addProperty("text", prompt);
        content.add(textBlock);
        userMessage.add("content", content);

        messages.add(userMessage);
        body.add("messages", messages);

        return gson.toJson(body);
    }

    private String extractAssistantContent(String responseBody) {
        JsonObject root = gson.fromJson(responseBody, JsonObject.class);
        JsonArray contentBlocks = root == null ? null : root.getAsJsonArray("content");
        if (contentBlocks == null || contentBlocks.isEmpty()) {
            throw new IllegalStateException("Anthropic response did not contain any content blocks: " + responseBody);
        }

        StringBuilder content = new StringBuilder();
        for (JsonElement element : contentBlocks) {
            if (element == null || element.isJsonNull() || !element.isJsonObject()) {
                continue;
            }

            JsonObject block = element.getAsJsonObject();
            if (block.has("type") && "text".equals(block.get("type").getAsString()) && block.has("text")) {
                content.append(block.get("text").getAsString());
            }
        }

        String text = content.toString().trim();
        if (text.isBlank()) {
            throw new IllegalStateException("Anthropic response did not contain assistant text: " + responseBody);
        }
        return stripCodeFences(text);
    }

    private String stripCodeFences(String content) {
        String trimmed = content == null ? "" : content.trim();
        if (trimmed.startsWith("```") ) {
            int firstNewline = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNewline >= 0 && lastFence > firstNewline) {
                return trimmed.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return trimmed;
    }

    private String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }
}