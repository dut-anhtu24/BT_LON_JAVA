package infrastructure.ai.client;

import service.dto.AnalysisRequest;
import service.dto.AnalysisResponse;

public interface AIClient {
    AnalysisResponse analyze(AnalysisRequest request);
}
