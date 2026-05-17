package domain.model;
import java.time.Instant;

public record EvaluationResult(
    Long id,
    Long userId,
    Instant periodFrom,
    Instant periodTo,
    Double totalScore,
    String skillLevel,
    String strengths,        
    String weaknesses,      
    String recommendation,
    Instant createdAt
) {}