package infrastructure.scheduler;

import domain.model.User;
import domain.repository.UserRepository;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import service.usecase.AnalyzeSubmissionsUseCase;
import service.usecase.CrawlSubmissionsUseCase;

public class ApplicationScheduler implements AutoCloseable {
    private final UserRepository userRepository;
    private final CrawlSubmissionsUseCase crawlSubmissionsUseCase;
    private final AnalyzeSubmissionsUseCase analyzeSubmissionsUseCase;
    private final long periodHours;
    private final ScheduledExecutorService executorService;

    public ApplicationScheduler(
        UserRepository userRepository,
        CrawlSubmissionsUseCase crawlSubmissionsUseCase,
        AnalyzeSubmissionsUseCase analyzeSubmissionsUseCase,
        long periodMinutes
    ) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository must not be null");
        this.crawlSubmissionsUseCase = Objects.requireNonNull(crawlSubmissionsUseCase, "crawlSubmissionsUseCase must not be null");
        this.analyzeSubmissionsUseCase = Objects.requireNonNull(analyzeSubmissionsUseCase, "analyzeSubmissionsUseCase must not be null");
        this.periodHours = 24L;
        this.executorService = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "codeai-scheduler");
            thread.setDaemon(true);
            return thread;
        });
    }

    public void start() {
        long initialDelayMillis = calculateInitialDelayMillis();
        System.out.println("[SCHEDULER] Scheduler started. Next run in " + initialDelayMillis + " ms.");
        executorService.scheduleAtFixedRate(this::runScheduledJob, initialDelayMillis, TimeUnit.HOURS.toMillis(periodHours), TimeUnit.MILLISECONDS);
    }

    public void runOnce() {
        runScheduledJob();
    }

    public void shutdown() {
        executorService.shutdownNow();
    }

    @Override
    public void close() {
        shutdown();
    }

    private void runScheduledJob() {
        if (!crawlSubmissionsUseCase.tryStartSession()) {
            System.out.println("[SCHEDULER] Crawl skipped because another crawl is running.");
            return;
        }

        try {
            System.out.println("[SCHEDULER] Scheduler triggered.");
            crawlAllUsers();
            drainAnalysisQueue();
            System.out.println("[SCHEDULER] Scheduler crawl finished.");
        } catch (RuntimeException ex) {
            System.err.println("[SCHEDULER] Background job failed: " + ex.getMessage());
        } finally {
            crawlSubmissionsUseCase.finishSession();
        }
    }

    private void crawlAllUsers() {
        List<User> users = userRepository.findAll();
        if (users == null || users.isEmpty()) {
            return;
        }

        for (User user : users) {
            if (user == null || user.id() == null) {
                continue;
            }

            try {
                crawlSubmissionsUseCase.execute(user.id());
            } catch (RuntimeException ex) {
                System.err.println("[SCHEDULER] Crawl failed for user " + user.id() + ": " + ex.getMessage());
            }
        }
    }

    private void drainAnalysisQueue() {
        final int batchSize = 100;
        while (true) {
            int processed = analyzeSubmissionsUseCase.execute(batchSize).size();
            if (processed < batchSize) {
                break;
            }
        }
    }

    private long calculateInitialDelayMillis() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextRun = now.with(LocalTime.of(12, 0, 0, 0));
        if (!nextRun.isAfter(now)) {
            nextRun = nextRun.plusDays(1);
        }
        return Duration.between(now, nextRun).toMillis();
    }
}