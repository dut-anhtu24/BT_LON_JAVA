package domain.model;

import java.time.Instant;

public record ProcessingJob(
    Instant createdAt,
    String jobType,
    String status
) {
}
