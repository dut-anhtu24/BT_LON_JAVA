package service.dto;

import domain.model.EvaluationResult;
import domain.model.Submission;
import domain.model.User;
import java.util.List;

public record UserSummaryDto(
    User user,
    List<Submission> submissions,
    EvaluationResult evaluationResult,
    List<String> topAlgorithms
) {
}
