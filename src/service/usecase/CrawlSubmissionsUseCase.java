package service.usecase;

import domain.model.Submission;
import domain.model.TrackedAccount;
import domain.repository.SubmissionRepository;
import domain.repository.TrackedAccountRepository;
import infrastructure.crawl.CodeforcesCrawler;
import infrastructure.crawl.VjudgeCrawler;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CrawlSubmissionsUseCase {
    private static final int DEFAULT_LIMIT = 100;
    private static final java.util.concurrent.atomic.AtomicBoolean crawlRunning = new java.util.concurrent.atomic.AtomicBoolean(false);

    private final TrackedAccountRepository trackedAccountRepository;
    private final SubmissionRepository submissionRepository;
    private final CodeforcesCrawler codeforcesCrawler;
    private final VjudgeCrawler vjudgeCrawler;
    private final java.util.concurrent.atomic.AtomicBoolean stopped = new java.util.concurrent.atomic.AtomicBoolean(false);

    public CrawlSubmissionsUseCase(
        TrackedAccountRepository trackedAccountRepository,
        SubmissionRepository submissionRepository,
        CodeforcesCrawler codeforcesCrawler,
        VjudgeCrawler vjudgeCrawler
    ) {
        this.trackedAccountRepository = trackedAccountRepository;
        this.submissionRepository = submissionRepository;
        this.codeforcesCrawler = codeforcesCrawler;
        this.vjudgeCrawler = vjudgeCrawler;
    }

    public List<Submission> execute(Long userId) {
        return execute(userId, DEFAULT_LIMIT);
    }

    public List<Submission> execute(Long userId, int limit) {
        stopped.set(false);
        System.out.println("[CRAWLER] Bat dau crawl submissions.");
        List<TrackedAccount> trackedAccounts = trackedAccountRepository.findByUserId(userId);
        if (trackedAccounts == null || trackedAccounts.isEmpty()) {
            throw new IllegalStateException("Không tìm thấy tài khoản theo dõi nào cho user này.");
        }

        List<Submission> savedSubmissions = new ArrayList<>();
        int safeLimit = Math.max(1, limit);

        for (TrackedAccount account : trackedAccounts) {
            if (stopped.get()) {
                System.out.println("[CRAWLER] Crawl da dung theo yeu cau.");
                break;
            }
            if (account == null || !account.isActive()) {
                continue;
            }

            if (account.id() == null) {
                System.err.println("[CRAWLER] Bo qua tai khoan vi thieu trackedAccountId: " + account.handle());
                continue;
            }

            try {
                submissionRepository.deleteOldSubmissionsByAccount(account.id(), 3);
                List<Submission> fetchedSubmissions = fetchByPlatform(userId, account, safeLimit);
                for (Submission submission : fetchedSubmissions) {
                    if (stopped.get()) {
                        System.out.println("[CRAWLER] Dung luu submission vi stop duoc yeu cau.");
                        break;
                    }
                    try {
                        Submission savedSubmission = submissionRepository.insert(submission);
                        System.out.println("[CRAWLER] Luu submission thanh cong: " + savedSubmission.externalSubmissionId());
                        savedSubmissions.add(savedSubmission);
                    } catch (RuntimeException ex) {
                        System.err.println("[CRAWLER] Luu submission that bai: " + submission.externalSubmissionId() + ": " + ex.getMessage());
                    }
                }
            } catch (RuntimeException ex) {
                System.err.println("[CRAWLER] Loi crawl tai khoan " + account.handle() + ": " + ex.getMessage());
            }
        }

        if (stopped.get()) {
            System.out.println("[CRAWLER] Crawl submissions da dung an toan.");
        } else {
            System.out.println("[CRAWLER] Hoan tat crawl submissions.");
        }

        return savedSubmissions;
    }

    private List<Submission> fetchByPlatform(Long userId, TrackedAccount account, int limit) {
        String normalizedPlatform = normalizePlatform(account.platform());
        if (isCodeforces(normalizedPlatform)) {
            return codeforcesCrawler.fetchRecentSubmissions(userId, account.id(), account.handle(), limit);
        }

        if (isVjudge(normalizedPlatform)) {
            return vjudgeCrawler.fetchRecentSubmissions(userId, account.id(), account.handle(), limit);
        }

        throw new IllegalStateException("Nền tảng không được hỗ trợ: " + account.platform());
    }

    private String normalizePlatform(String platform) {
        return platform == null ? "" : platform.trim().toUpperCase(Locale.ROOT);
    }

    private boolean isCodeforces(String platform) {
        return "CODEFORCES".equals(platform) || "CF".equals(platform);
    }

    private boolean isVjudge(String platform) {
        return "VJUDGE".equals(platform) || "VJ".equals(platform);
    }

    public void stop() {
        stopped.set(true);
        System.out.println("[CRAWLER] Stop requested.");
        codeforcesCrawler.stop();
        vjudgeCrawler.stop();
    }

    public boolean tryStartSession() {
        return crawlRunning.compareAndSet(false, true);
    }

    public void finishSession() {
        crawlRunning.set(false);
    }
}
