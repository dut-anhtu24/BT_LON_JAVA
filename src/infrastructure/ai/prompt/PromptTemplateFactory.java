package infrastructure.ai.prompt;

import service.dto.AnalysisRequest;

public class PromptTemplateFactory {
    public String buildAnalysisPrompt(AnalysisRequest request) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("You are analyzing one competitive programming submission.\n");
        prompt.append("Return exactly one JSON object and nothing else.\n");
        prompt.append("Do not wrap the response in markdown, code fences, or extra commentary.\n");
        prompt.append("The JSON object must contain only these keys: algorithmTags, dataStructureTags, complexityTime, complexitySpace, aiUsageScore, confidenceScore.\n");
        prompt.append("algorithmTags and dataStructureTags must be arrays of strings.\n");
        prompt.append("complexityTime and complexitySpace must be strings.\n");
        prompt.append("aiUsageScore and confidenceScore must be numbers from 0.0 to 100.0.\n");
        prompt.append("If a value is uncertain, make your best estimate and lower confidenceScore.\n");
        prompt.append("Use concise canonical tags such as DP, Greedy, Binary Search, Graph, BFS, DFS, Segment Tree, Fenwick Tree, Trie, Hash Map, Math, Sorting, Two Pointers, or String when relevant.\n");
        prompt.append("\nSubmission metadata:\n");
        prompt.append("- language: ").append(nullSafe(request.language())).append('\n');
        prompt.append("- rating: ").append(request.rating() == null ? "unknown" : request.rating()).append('\n');
        prompt.append("- submission_id: ").append(request.submissionId() == null ? "unknown" : request.submissionId()).append('\n');
        prompt.append("- source_code:\n<<<SOURCE_CODE>>>\n");
        prompt.append(nullSafe(request.sourceCode())).append('\n');
        prompt.append("<<<END_SOURCE_CODE>>>\n");
        return prompt.toString();
    }

    private String nullSafe(String value) {
        return value == null || value.isBlank() ? "unknown" : value;
    }
}
