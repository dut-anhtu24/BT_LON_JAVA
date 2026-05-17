package service.usecase;

import domain.repository.AnalysisResultRepository;
import domain.repository.AnalysisTagRepository;
import domain.repository.EvaluationResultRepository;
import domain.repository.SubmissionRepository;
import service.dto.DashboardTrendDto;

import java.util.ArrayList;
import java.util.List;

public class GetDashboardTrendUseCase {
    private final EvaluationResultRepository evaluationResultRepository;
    private final AnalysisTagRepository analysisTagRepository;
    private final AnalysisResultRepository analysisResultRepository;
    private final SubmissionRepository submissionRepository;

    public GetDashboardTrendUseCase(EvaluationResultRepository evaluationResultRepository,
                                    AnalysisTagRepository analysisTagRepository,
                                    AnalysisResultRepository analysisResultRepository,
                                    SubmissionRepository submissionRepository) {
        this.evaluationResultRepository = evaluationResultRepository;
        this.analysisTagRepository = analysisTagRepository;
        this.analysisResultRepository = analysisResultRepository;
        this.submissionRepository = submissionRepository;
    }

    public DashboardTrendDto execute() {
        Double avg = null;
        List<String> topAlgos = new ArrayList<>();
        Double aiRatio = null;
        String topPlatform = null;

        try {
            avg = evaluationResultRepository.getAverageScoreLast30Days();
        } catch (Exception ex) {
            System.err.println("[GetDashboardTrendUseCase] Lỗi khi lấy avg: " + ex.getMessage());
        }

        try {
            topAlgos = analysisTagRepository.getTopAlgorithmsLast30Days(5);
        } catch (Exception ex) {
            System.err.println("[GetDashboardTrendUseCase] Lỗi khi lấy topAlgos: " + ex.getMessage());
        }

        try {
            aiRatio = analysisResultRepository.getAiUsageRatioLast30Days();
        } catch (Exception ex) {
            System.err.println("[GetDashboardTrendUseCase] Lỗi khi lấy aiRatio: " + ex.getMessage());
        }

        try {
            topPlatform = submissionRepository.getTopPlatformLast30Days();
        } catch (Exception ex) {
            System.err.println("[GetDashboardTrendUseCase] Lỗi khi lấy topPlatform: " + ex.getMessage());
        }

        double avgScore = (avg == null) ? 0.0 : avg;
        double aiUsageRatio = (aiRatio == null) ? 0.0 : aiRatio;
        if (topAlgos == null) topAlgos = new ArrayList<>();
        String topPlatformSafe = (topPlatform == null || topPlatform.isEmpty()) ? "N/A" : topPlatform;

        return new DashboardTrendDto(avgScore, topAlgos, aiUsageRatio, topPlatformSafe);
    }
}
