package domain.repository;

import domain.model.ProcessingJob;
import java.util.List;

public interface ProcessingJobRepository {
    List<ProcessingJob> getRecentJobs(int limit);
}
