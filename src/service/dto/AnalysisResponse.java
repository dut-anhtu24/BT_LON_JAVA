package service.dto;

import java.util.List;

public record AnalysisResponse(
    String provider,
    String model,
    String schemaVersion,
    List<String> algorithmTags,
    List<String> dataStructureTags,
    String complexityTime,
    String complexitySpace,
    Double aiUsageScore,
    Double confidenceScore
) {
}
