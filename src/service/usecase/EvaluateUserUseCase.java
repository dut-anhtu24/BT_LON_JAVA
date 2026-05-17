package service.usecase;

import domain.model.AnalysisResult;
import domain.model.EvaluationResult;
import domain.model.Submission;
import domain.repository.AnalysisResultRepository;
import domain.repository.EvaluationResultRepository;
import domain.repository.SubmissionRepository;
import domain.service.ScoreCalculator;
import domain.service.SkillLevelClassifier;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class EvaluateUserUseCase {
    private final SubmissionRepository submissionRepository;
    private final AnalysisResultRepository analysisRepository;
    private final EvaluationResultRepository evaluationRepository;
    private final ScoreCalculator scoreCalculator;
    private final SkillLevelClassifier skillLevelClassifier;
    
    public EvaluateUserUseCase(
        SubmissionRepository submissionRepository,
        AnalysisResultRepository analysisRepository,
        EvaluationResultRepository evaluationRepository,
        ScoreCalculator scoreCalculator,
        SkillLevelClassifier skillLevelClassifier
    ) {
        this.submissionRepository = submissionRepository;
        this.analysisRepository = analysisRepository;
        this.evaluationRepository = evaluationRepository;
        this.scoreCalculator = scoreCalculator;
        this.skillLevelClassifier = skillLevelClassifier;
    }
    
    public EvaluationResult execute(Long userId) {
        List<Submission> submissions = submissionRepository.findByUserId(userId);
        List<AnalysisResult> analyses = new ArrayList<>();
        if (submissions != null) {
            for (Submission submission : submissions) {
                List<AnalysisResult> submissionAnalyses = analysisRepository.findBySubmissionId(submission.id());
                if (submissionAnalyses != null) {
                    analyses.addAll(submissionAnalyses);
                }
            }
        }

        double totalScore = scoreCalculator.calculateTotalScore(analyses);
        String skillLevel = skillLevelClassifier.classify(totalScore);

        Instant periodFrom = analyses.stream()
            .map(AnalysisResult::createdAt)
            .filter(java.util.Objects::nonNull)
            .min(Comparator.naturalOrder())
            .orElse(null);

        Instant periodTo = analyses.stream()
            .map(AnalysisResult::createdAt)
            .filter(java.util.Objects::nonNull)
            .max(Comparator.naturalOrder())
            .orElse(null);
        
        EvaluationResult result = new EvaluationResult(
            null,
            userId,
            periodFrom,
            periodTo,
            totalScore,
            skillLevel,
            "[]",
            "[]",
            "Can bo sung recommendation sau khi co them features.",
            Instant.now()
        );
        
        return evaluationRepository.insert(result);
    }
}
