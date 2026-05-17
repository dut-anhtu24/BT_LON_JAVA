package domain.repository;

import domain.model.Submission;
import java.util.List;

public interface SubmissionRepository {
    Submission save(Submission submission);
    Submission insert(Submission submission);
    Submission updateStatus(Submission submission);
    void deleteOldSubmissionsByAccount(Long trackedAccountId, int months);
    List<Submission> findPendingForAnalysis(int limit);
    List<Submission> findByUserId(Long userId);

    String getTopPlatformLast30Days();
}