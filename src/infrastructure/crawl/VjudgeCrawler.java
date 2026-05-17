package infrastructure.crawl;

import com.google.gson.Gson;
import domain.model.Submission;
import infrastructure.crawl.dto.VjResponse;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public class VjudgeCrawler {

    private final HttpClient httpClient;
    private final Gson gson;
    private final int maxRetries;
    private final AtomicBoolean stopped = new AtomicBoolean(false);

    private static final String VJUDGE_COOKIE = "5A8BD720C310D8B5254B79817DF4547E"; 

    public VjudgeCrawler() {
        this(3);
    }

    public VjudgeCrawler(int maxRetries) {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.gson = new Gson();
        this.maxRetries = Math.max(1, maxRetries);
    }

    public List<Submission> fetchRecentSubmissions(Long userId, Long trackedAccountId, String handle, int limit) {
        stopped.set(false);
        System.out.println("[CRAWLER] Bat dau crawl Vjudge.");
        String url = String.format("https://vjudge.net/status/data?start=0&length=%d&un=%s", limit, handle);
        List<Submission> submissions = new ArrayList<>();

        int attempt = 0;
        while (attempt < maxRetries) {
            if (stopped.get()) {
                System.out.println("[CRAWLER] Crawl Vjudge da dung theo yeu cau.");
                break;
            }
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .header("User-Agent", "Mozilla/5.0")
                        .GET()
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

                if (response.statusCode() == 200) {
                    VjResponse vjResponse = gson.fromJson(response.body(), VjResponse.class);

                    if (vjResponse.data != null) {
                        for (var vjSub : vjResponse.data) {
                            if (stopped.get()) {
                                System.out.println("[CRAWLER] Dung xu ly submissions do stop duoc yeu cau.");
                                break;
                            }
                            String verdict = vjSub.statusCanonical;
                            if (verdict != null && (verdict.equals("AC") || verdict.equals("Accepted"))) {
                                submissions.add(mapToDomain(userId, trackedAccountId, vjSub));
                            }
                        }
                    }
                    break;
                } else {
                    System.err.println("[CRAWLER] Loi HTTP " + response.statusCode());
                }
            } catch (Exception e) {
                System.err.println("[CRAWLER] Loi ket noi (Lan thu " + (attempt + 1) + "): " + e.getMessage());
            }
            attempt++;
            if (!sleepInterruptibly(2000)) {
                System.out.println("[CRAWLER] Crawl Vjudge bi ngat khi dang retry.");
                break;
            }
        }
        if (stopped.get()) {
            System.out.println("[CRAWLER] Crawl Vjudge da dung an toan.");
        } else {
            System.out.println("[CRAWLER] Hoan tat crawl Vjudge.");
        }
        return submissions;
    }

    private Submission mapToDomain(Long userId, Long trackedAccountId, infrastructure.crawl.dto.VjSubmission vjSub) {
        String problemCode = vjSub.oj + "-" + vjSub.probNum; 
        String externalId = String.valueOf(vjSub.runId);
        
        String sourceCode = null;
        if (stopped.get()) {
            return buildSubmission(userId, trackedAccountId, vjSub, externalId, problemCode, null);
        }
        if ("AC".equals(vjSub.statusCanonical)) {
            sourceCode = scrapeSourceCode(externalId);
        }
        return buildSubmission(userId, trackedAccountId, vjSub, externalId, problemCode, sourceCode);
    }

    private String scrapeSourceCode(String runId) {
        if (stopped.get()) {
            return null;
        }
        String url = "https://vjudge.net/solution/data/" + runId;
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Cookie", VJUDGE_COOKIE)
                    .header("User-Agent", "Mozilla/5.0")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            if (response.statusCode() == 200) {
                 var jsonMap = gson.fromJson(response.body(), java.util.Map.class);
                 if (jsonMap.containsKey("code")) {
                     return (String) jsonMap.get("code");
                 }
            }
        } catch (Exception e) {
            System.err.println("[CRAWLER] Loi cao source code bai " + runId + ": " + e.getMessage());
        }
        return null;
    }

    public void stop() {
        stopped.set(true);
        System.out.println("[CRAWLER] Stop requested (Vjudge).");
    }

    private Submission buildSubmission(Long userId, Long trackedAccountId, infrastructure.crawl.dto.VjSubmission vjSub, String externalId, String problemCode, String sourceCode) {
        return new Submission(
            null,
            trackedAccountId,
            userId,
            "Vjudge",
            externalId,
            problemCode,
            vjSub.language,
            vjSub.statusCanonical,
            null,
            Instant.ofEpochMilli(vjSub.time),
            sourceCode,
            "NEW",
            null, null
        );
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
}