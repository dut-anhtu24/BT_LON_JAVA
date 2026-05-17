package infrastructure.ai.parser;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import java.util.ArrayList;
import service.dto.AnalysisResponse;

public class AnalysisResponseParser {
    
    public AnalysisResponse parse(String rawResponse) {
        return parse(rawResponse, "unknown", "unknown", "v1");
    }
   
    public AnalysisResponse parse(String rawResponse, String provider, String model, String schemaVersion) {
        JsonObject root = parseRootObject(rawResponse);
        return new AnalysisResponse(
            provider,
            model,
            schemaVersion,
            readStringArray(root, "algorithmTags"),
            readStringArray(root, "dataStructureTags"),
            readRequiredString(root, "complexityTime"),
            readRequiredString(root, "complexitySpace"),
            readRequiredDouble(root, "aiUsageScore"),
            readRequiredDouble(root, "confidenceScore")
        );
    }

    private JsonObject parseRootObject(String rawResponse) {
        String normalized = stripCodeFences(rawResponse);
        if (normalized.isBlank()) {
            throw new IllegalArgumentException("AI response is empty");
        }

        JsonElement element = JsonParser.parseString(normalized);
        if (!element.isJsonObject()) {
            throw new IllegalArgumentException("AI response must be a JSON object");
        }
        return element.getAsJsonObject();
    }

    private List<String> readStringArray(JsonObject root, String key) {
        if (!root.has(key) || root.get(key).isJsonNull()) {
            return List.of();
        }

        JsonArray array = root.getAsJsonArray(key);
        if (array == null) {
            throw new IllegalArgumentException("Field '" + key + "' must be an array");
        }

        List<String> values = new ArrayList<>();
        for (JsonElement element : array) {
            if (element == null || element.isJsonNull()) {
                continue;
            }
            values.add(element.getAsString());
        }
        return List.copyOf(values);
    }

    private String readRequiredString(JsonObject root, String key) {
        if (!root.has(key) || root.get(key).isJsonNull()) {
            throw new IllegalArgumentException("Missing required field '" + key + "'");
        }
        return root.get(key).getAsString();
    }

    private Double readRequiredDouble(JsonObject root, String key) {
        if (!root.has(key) || root.get(key).isJsonNull()) {
            throw new IllegalArgumentException("Missing required field '" + key + "'");
        }
        return root.get(key).getAsDouble();
    }

    private String stripCodeFences(String rawResponse) {
        String trimmed = rawResponse == null ? "" : rawResponse.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNewline >= 0 && lastFence > firstNewline) {
                return trimmed.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return trimmed;
    }
}
