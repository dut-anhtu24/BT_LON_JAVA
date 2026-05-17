package domain.model;
import java.time.Instant;

public record TrackedAccount(
    Long id,
    Long userId,
    String platform,
    String handle,
    boolean isActive,
    Instant createdAt,
    Instant updatedAt
) {}