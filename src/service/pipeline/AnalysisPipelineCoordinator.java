package service.pipeline;

import domain.model.AnalysisResult;
import domain.model.Submission;
import domain.repository.AnalysisResultRepository;
import infrastructure.ai.client.AIClient;
import service.dto.AnalysisRequest;
import service.dto.AnalysisResponse;

public class AnalysisPipelineCoordinator {
    private final AIClient aiClient;
    
    private final AnalysisResultRepository analysisRepository;
    
    public AnalysisPipelineCoordinator(AIClient aiClient, AnalysisResultRepository analysisRepository) {
        this.aiClient = aiClient;
        this.analysisRepository = analysisRepository;
    }
    
    public void analyze(Submission submission) {
        AnalysisRequest request = new AnalysisRequest(
            submission.id(),
            submission.sourceCode(),
            submission.language(),
            submission.rating()
        );

        AnalysisResponse response = aiClient.analyze(request);
        AnalysisResult result = new AnalysisResult(
            null,
            submission.id(),
            response.provider(),
            response.model(),
            response.schemaVersion(),
            joinTags(response.algorithmTags()),
            joinTags(response.dataStructureTags()),
            response.complexityTime(),
            response.complexitySpace(),
            response.aiUsageScore(),
            response.confidenceScore(),
            "",
            java.time.Instant.now()
        );

        
        analysisRepository.insert(result);
    }

    private String joinTags(java.util.List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return "";
        }
        return String.join(", ", tags);
    }
}
