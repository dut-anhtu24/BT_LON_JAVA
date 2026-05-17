package domain.model;

import java.time.Instant;

public record AnalysisResult(
		Long id,
	    Long submissionId,
	    String provider,
	    String model,
	    String schemaVersion,
	    String algorithmTags,    
	    String dataStructureTags, 
	    String complexityTime,
	    String complexitySpace,
	    Double aiUsageScore,
	    Double confidenceScore,
	    String rawResponse,    
	    Instant createdAt
) {
}
