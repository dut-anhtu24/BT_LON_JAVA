package infrastructure.scheduler;

import service.usecase.AnalyzeSubmissionsUseCase;

public class AnalysisScheduler {
    private final AnalyzeSubmissionsUseCase analyzeSubmissionsUseCase;

    public AnalysisScheduler(AnalyzeSubmissionsUseCase analyzeSubmissionsUseCase) {
        this.analyzeSubmissionsUseCase = analyzeSubmissionsUseCase;
    }

    public void runScheduledAnalysis() {
        analyzeSubmissionsUseCase.execute(100);
    }
}
