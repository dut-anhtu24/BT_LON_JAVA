package ui.controller;

import domain.model.EvaluationResult;
import domain.repository.EvaluationResultRepository;
import java.util.Optional;

public class ReportController {
    private final EvaluationResultRepository evaluationRepository;

    public ReportController(EvaluationResultRepository evaluationRepository) {
        this.evaluationRepository = evaluationRepository;
    }

    public Optional<EvaluationResult> getLatestReport(Long userId) {
        return Optional.ofNullable(evaluationRepository.findLatestByUserId(userId));
    }
}
