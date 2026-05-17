package infrastructure.crawl;
import com.google.gson.Gson;
import domain.model.Submission;
import infrastructure.crawl.browser.BrowserManager;
import infrastructure.crawl.browser.EdgeDriverFactory;
import infrastructure.crawl.dto.CfResponse;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class CodeforcesCrawler {

    private final HttpClient httpClient;
    private final Gson gson;
    private final int maxRetries;
    private final AtomicBoolean stopped = new AtomicBoolean(false);
    private volatile WebDriver driver;
    
    public CodeforcesCrawler() {
        this(3);
    }

    public CodeforcesCrawler(int maxRetries) {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.gson = new Gson();
        this.maxRetries = Math.max(1, maxRetries);
    }

    public List<Submission> fetchRecentSubmissions(Long userId, Long trackedAccountId, String handle, int limit) {
        stopped.set(false);
        System.out.println("[CRAWLER] Bat dau crawl Codeforces.");
        String url = String.format("https://codeforces.com/api/user.status?handle=%s&from=1&count=%d", handle, limit);
        List<Submission> submissions = new ArrayList<>();

        int attempt = 0;
        while (attempt < maxRetries) {
            if (stopped.get()) {
                System.out.println("[CRAWLER] Crawl Codeforces da dung theo yeu cau.");
                break;
            }
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .GET()
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    CfResponse cfResponse = gson.fromJson(response.body(), CfResponse.class);

                    if ("OK".equals(cfResponse.status) && cfResponse.result != null) {
                        for (var cfSub : cfResponse.result) {
                            if (stopped.get()) {
                                System.out.println("[CRAWLER] Dung xu ly submissions do stop duoc yeu cau.");
                                break;
                            }
                            if (cfSub.verdict != null && "OK".equals(cfSub.verdict)) {
                                Submission sub = mapToDomain(userId, trackedAccountId, handle, cfSub);
                                submissions.add(sub);
                            }
                        }
                    }
                    break; 
                } else {
                    System.err.println("[CRAWLER] Loi HTTP " + response.statusCode() + " tu Codeforces.");
                }
            } catch (Exception e) {
                System.err.println("[CRAWLER] Loi ket noi (Lan thu " + (attempt + 1) + "): " + e.getMessage());
            }
            
            attempt++;
            if (!sleepInterruptibly(2000)) {
                System.out.println("[CRAWLER] Crawl Codeforces bi ngat khi dang retry.");
                break;
            }
        }

        if (stopped.get()) {
            System.out.println("[CRAWLER] Crawl Codeforces da dung an toan.");
        } else {
            System.out.println("[CRAWLER] Hoan tat crawl Codeforces.");
        }

        return submissions;
    }

    private Submission mapToDomain(Long userId, Long trackedAccountId, String handle, infrastructure.crawl.dto.CfSubmission cfSub) {

        String problemCode = cfSub.problem.contestId + cfSub.problem.index;
        String externalId = String.valueOf(cfSub.id);

        String sourceCode = null;
        if ("OK".equals(cfSub.verdict)) {
            sourceCode = scrapeSourceCode(cfSub.problem.contestId, externalId);
        }

        return new Submission(
            null,
            trackedAccountId,
            userId,
            "Codeforces",
            externalId,
            problemCode,
            cfSub.programmingLanguage,
            cfSub.verdict,
            cfSub.problem.rating,
            Instant.ofEpochSecond(cfSub.creationTimeSeconds),
            sourceCode,
            "NEW",
            null, null
        );
    }

    public void stop() {
        stopped.set(true);
        System.out.println("[CRAWLER] Stop requested (Codeforces).");
        stopBrowserIfNeeded();
    }
    
    private String scrapeSourceCode(int contestId, String submissionId) {
        if (stopped.get()) {
            System.out.println("[CRAWLER] Bo qua crawl source vi stop duoc yeu cau.");
            return null;
        }
        String sourceCode = scrapeSourceCodeWithSelenium(contestId, submissionId);
        if (sourceCode != null && !sourceCode.trim().isEmpty()) {
            return sourceCode;
        }

        System.err.println("[CRAWLER] Selenium that bai hoac source trong, fallback Jsoup.");
        return scrapeSourceCodeWithJsoup(contestId, submissionId);
    }

    private String scrapeSourceCodeWithSelenium(int contestId, String submissionId) {
        String url = buildSubmissionUrl(contestId, submissionId);

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            if (stopped.get()) {
                System.out.println("[CRAWLER] Dung Selenium crawl do stop duoc yeu cau.");
                return null;
            }
            if (attempt > 1) {
                System.out.println("[CRAWLER] Thu lai Selenium (lan " + attempt + ") cho submission " + submissionId + ".");
            }

            try {
                driver = EdgeDriverFactory.createEdgeDriver();

                System.out.println("[CRAWLER] Dang tai submission " + submissionId + " tu " + url + ".");
                driver.get(url);

                WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(15));
                wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("body")));

                Document doc = Jsoup.parse(driver.getPageSource());
                if (isInaccessibleSubmission(doc)) {
                    System.err.println("[CRAWLER] Submission khong truy cap duoc: " + submissionId + ".");
                    return null;
                }

                Element sourceElement = doc.selectFirst("pre.program-source");
                if (sourceElement != null) {
                    System.out.println("[CRAWLER] Da trich xuat source code cho submission " + submissionId + ".");
                    return sourceElement.text();
                }

                System.err.println("[CRAWLER] Khong tim thay source code cho submission " + submissionId + ".");
            } catch (WebDriverException e) {
                if (stopped.get()) {
                    System.out.println("[CRAWLER] Selenium da dong do stop duoc yeu cau.");
                    return null;
                }
                System.err.println("[CRAWLER] Loi Selenium khi crawl submission " + submissionId + ": " + e.getMessage());
            } catch (Exception e) {
                System.err.println("[CRAWLER] Loi Selenium khi crawl submission " + submissionId + ": " + e.getMessage());
            } finally {
                BrowserManager.safeQuit(driver);
                driver = null;
            }
        }

        return null;
    }

    private String scrapeSourceCodeWithJsoup(int contestId, String submissionId) {
        if (stopped.get()) {
            return null;
        }
        String url = buildSubmissionUrl(contestId, submissionId);
        try {
            Document doc = Jsoup.connect(url)
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .timeout(10000)
                .get();

            if (isInaccessibleSubmission(doc)) {
                System.err.println("[CRAWLER] Submission khong truy cap duoc: " + submissionId + ".");
                return null;
            }

            Element sourceElement = doc.selectFirst("pre.program-source");
            if (sourceElement != null) {
                System.out.println("[CRAWLER] Da trich xuat source code (Jsoup) cho submission " + submissionId + ".");
                return sourceElement.text();
            }

            Element legacyElement = doc.getElementById("program-source-text");
            if (legacyElement != null) {
                System.out.println("[CRAWLER] Da trich xuat source code (Jsoup legacy) cho submission " + submissionId + ".");
                return legacyElement.text();
            }
        } catch (Exception e) {
            System.err.println("[CRAWLER] Loi khi crawl Jsoup submission " + submissionId + ": " + e.getMessage());
        }
        return null;
    }

    private void stopBrowserIfNeeded() {
        if (driver == null) {
            return;
        }
        try {
            System.out.println("[CRAWLER] Dang dong trinh duyet Edge (Codeforces).");
            BrowserManager.safeQuit(driver);
            System.out.println("[CRAWLER] Da dong trinh duyet Edge (Codeforces).");
        } catch (Exception ex) {
            System.err.println("[CRAWLER] Loi khi dong trinh duyet Edge: " + ex.getMessage());
        } finally {
            driver = null;
        }
    }

    private boolean sleepInterruptibly(long millis) {
        try {
            Thread.sleep(millis);
            return true;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private String buildSubmissionUrl(int contestId, String submissionId) {
        return String.format("https://codeforces.com/contest/%d/submission/%s", contestId, submissionId);
    }

    private boolean isInaccessibleSubmission(Document doc) {
        if (doc == null) {
            return false;
        }
        String text = doc.text();
        return text.contains("Submission not found")
            || text.contains("You are not allowed to view this submission")
            || text.contains("You are not allowed to view the source code")
            || text.contains("You have no access");
    }
}