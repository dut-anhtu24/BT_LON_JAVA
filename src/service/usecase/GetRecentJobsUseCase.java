package service.usecase;

import domain.model.ProcessingJob;
import domain.repository.ProcessingJobRepository;
import java.util.List;

public class GetRecentJobsUseCase {
    private final ProcessingJobRepository processingJobRepository;

    public GetRecentJobsUseCase(ProcessingJobRepository processingJobRepository) {
        this.processingJobRepository = processingJobRepository;
    }

    public List<ProcessingJob> execute(int limit) {
        return processingJobRepository.getRecentJobs(limit);
    }
}
