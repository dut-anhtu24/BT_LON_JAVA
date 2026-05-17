package domain.repository;
import domain.model.AnalysisResult;
import java.util.List;

public interface AnalysisResultRepository {
    AnalysisResult insert(AnalysisResult result);
    
    List<AnalysisResult> findBySubmissionId(Long submissionId);

    Double getAiUsageRatioLast30Days();
}