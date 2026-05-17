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
import java.util.ArrayList;
import java.util.List;

public class GeminiClient implements AiProviderClient {
    private final HttpClient httpClient;
    private final Gson gson;
    private final URI endpointBase;
    private final String apiKey;
    private final String model;
    private final int maxTokens;

    public GeminiClient(HttpClient httpClient, Gson gson, URI endpointBase, String apiKey, String model) {
        this(httpClient, gson, endpointBase, apiKey, model, 2048);
    }

    public GeminiClient(
        HttpClient httpClient,
        Gson gson,
        URI endpointBase,
        String apiKey,
        String model,
        int maxTokens
    ) {
        this.httpClient = Objects.requireNonNull(httpClient, "httpClient must not be null");
        this.gson = Objects.requireNonNull(gson, "gson must not be null");
        this.endpointBase = Objects.requireNonNull(endpointBase, "endpointBase must not be null");
        this.apiKey = requireNonBlank(apiKey, "apiKey must not be blank");
        this.model = requireNonBlank(model, "model must not be blank");
        this.maxTokens = Math.max(1, maxTokens);
    }

    @Override
    public String generate(String prompt) {
        URI endpoint = buildEndpoint();
        HttpRequest request = HttpRequest.newBuilder(endpoint)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(buildRequestBody(prompt), StandardCharsets.UTF_8))
            .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Gemini request failed with status " + response.statusCode() + ": " + response.body());
            }
            return extractAssistantContent(response.body());
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to call Gemini", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Gemini request was interrupted", ex);
        }
    }

    public List<String> listModels() {
        URI endpoint = buildListModelsEndpoint();
        HttpRequest request = HttpRequest.newBuilder(endpoint)
            .header("Content-Type", "application/json")
            .GET()
            .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Gemini listModels failed with status " + response.statusCode() + ": " + response.body());
            }
            return extractModelNames(response.body());
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to call Gemini listModels", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Gemini listModels was interrupted", ex);
        }
    }

    private URI buildEndpoint() {
        String base = endpointBase.toString();
        if (!base.endsWith("/")) {
            base = base + "/";
        }
        return URI.create(base + model + ":generateContent?key=" + apiKey);
    }

    private URI buildListModelsEndpoint() {
        String base = endpointBase.toString();
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return URI.create(base + "?key=" + apiKey);
    }

    private String buildRequestBody(String prompt) {
        JsonObject body = new JsonObject();

        JsonArray contents = new JsonArray();
        JsonObject user = new JsonObject();
        user.addProperty("role", "user");

        JsonArray parts = new JsonArray();
        JsonObject textPart = new JsonObject();
        textPart.addProperty("text", prompt);
        parts.add(textPart);

        user.add("parts", parts);
        contents.add(user);
        body.add("contents", contents);

        JsonObject generationConfig = new JsonObject();
        generationConfig.addProperty("temperature", 0);
        generationConfig.addProperty("maxOutputTokens", maxTokens);
        body.add("generationConfig", generationConfig);

        return gson.toJson(body);
    }

    private String extractAssistantContent(String responseBody) {
        JsonObject root = gson.fromJson(responseBody, JsonObject.class);
        JsonArray candidates = root == null ? null : root.getAsJsonArray("candidates");
        if (candidates == null || candidates.isEmpty()) {
            throw new IllegalStateException("Gemini response did not contain any candidates: " + responseBody);
        }

        JsonObject firstCandidate = candidates.get(0).getAsJsonObject();
        JsonObject content = firstCandidate.getAsJsonObject("content");
        if (content == null || !content.has("parts")) {
            throw new IllegalStateException("Gemini response did not contain content parts: " + responseBody);
        }

        JsonArray parts = content.getAsJsonArray("parts");
        StringBuilder builder = new StringBuilder();
        for (JsonElement part : parts) {
            if (part != null && part.isJsonObject()) {
                JsonObject partObj = part.getAsJsonObject();
                if (partObj.has("text")) {
                    builder.append(partObj.get("text").getAsString());
                }
            }
        }

        String text = builder.toString().trim();
        if (text.isBlank()) {
            throw new IllegalStateException("Gemini response did not contain assistant text: " + responseBody);
        }
        return stripCodeFences(text);
    }

    private List<String> extractModelNames(String responseBody) {
        JsonObject root = gson.fromJson(responseBody, JsonObject.class);
        JsonArray models = root == null ? null : root.getAsJsonArray("models");
        List<String> names = new ArrayList<>();
        if (models == null) {
            return names;
        }

        for (JsonElement element : models) {
            if (element == null || !element.isJsonObject()) {
                continue;
            }
            JsonObject modelObj = element.getAsJsonObject();
            if (modelObj.has("name")) {
                names.add(modelObj.get("name").getAsString());
            }
        }
        return names;
    }

    private String stripCodeFences(String content) {
        String trimmed = content == null ? "" : content.trim();
        if (trimmed.startsWith("```")) {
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
