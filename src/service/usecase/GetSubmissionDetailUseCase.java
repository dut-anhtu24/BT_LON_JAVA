package service.usecase;

import domain.model.AnalysisResult;
import domain.repository.AnalysisResultRepository;
import java.util.List;

public class GetSubmissionDetailUseCase {
    private final AnalysisResultRepository analysisResultRepository;

    public GetSubmissionDetailUseCase(AnalysisResultRepository analysisResultRepository) {
        this.analysisResultRepository = analysisResultRepository;
    }

    public AnalysisResult execute(Long submissionId) {
        if (submissionId == null) {
            throw new IllegalArgumentException("SubmissionId không hợp lệ.");
        }

        List<AnalysisResult> results = analysisResultRepository.findBySubmissionId(submissionId);
        if (results == null || results.isEmpty()) {
            return null;
        }
        return results.get(0);
    }
}
