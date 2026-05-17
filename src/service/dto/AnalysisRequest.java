package service.dto;

public record AnalysisRequest(
    Long submissionId,
    String sourceCode,
    String language,
    Integer rating
) {
}
