package service.dto;

import java.time.Instant;

public record DashboardJobActivity(
    Instant createdAt,
    String jobType,
    String status
) {
}
