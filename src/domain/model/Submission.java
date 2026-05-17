package domain.model;

import java.time.Instant;

public record Submission(
		Long id,
	    Long trackedAccountId,
	    Long userId,
	    String platform,
	    String externalSubmissionId,
	    String problemCode,
	    String language,
	    String verdict,
	    Integer rating,
	    Instant submittedAt,
	    String sourceCode,
	    String analysisStatus, 
	    Instant createdAt,
	    Instant updatedAt
) {
}
