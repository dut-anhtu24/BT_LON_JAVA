package domain.repository;
import domain.model.EvaluationResult;
import java.util.List;

public interface EvaluationResultRepository {
    EvaluationResult insert(EvaluationResult result);
    
    EvaluationResult findLatestByUserId(Long userId); 
    
    List<EvaluationResult> findAllByUserId(Long userId);

    Double getAverageScoreLast30Days();
}