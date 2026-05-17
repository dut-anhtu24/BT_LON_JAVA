package domain.repository;

import java.util.List;

public interface AnalysisTagRepository {
    List<String> findTopAlgorithmTagsByUserId(Long userId, int limit);

    List<String> getTopAlgorithmsLast30Days(int limit);
}
