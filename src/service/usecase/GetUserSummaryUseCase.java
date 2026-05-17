package service.usecase;

import domain.model.EvaluationResult;
import domain.model.Submission;
import domain.model.User;
import domain.repository.AnalysisTagRepository;
import domain.repository.EvaluationResultRepository;
import domain.repository.SubmissionRepository;
import domain.repository.UserRepository;
import java.util.List;
import service.dto.UserSummaryDto;

public class GetUserSummaryUseCase {
    private final UserRepository userRepository;
    private final SubmissionRepository submissionRepository;
    private final EvaluationResultRepository evaluationResultRepository;
    private final AnalysisTagRepository analysisTagRepository;

    public GetUserSummaryUseCase(
        UserRepository userRepository,
        SubmissionRepository submissionRepository,
        EvaluationResultRepository evaluationResultRepository,
        AnalysisTagRepository analysisTagRepository
    ) {
        this.userRepository = userRepository;
        this.submissionRepository = submissionRepository;
        this.evaluationResultRepository = evaluationResultRepository;
        this.analysisTagRepository = analysisTagRepository;
    }

    public UserSummaryDto execute(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("UserId không hợp lệ.");
        }

        User user = userRepository.findById(userId);
        List<Submission> submissions = submissionRepository.findByUserId(userId);
        EvaluationResult evaluationResult = evaluationResultRepository.findLatestByUserId(userId);
        List<String> topAlgorithms = analysisTagRepository.findTopAlgorithmTagsByUserId(userId, 5);

        return new UserSummaryDto(user, submissions, evaluationResult, topAlgorithms);
    }
}
