# Code Analyzer System - System Design

## 1. Muc tieu thiet ke

Tai lieu nay mo ta chi tiet cach he thong van hanh tu luc nhan user den luc sinh bao cao danh gia.

Muc tieu:
- Chuan hoa luong Crawl -> Analyze -> Evaluate.
- Dam bao co the scale khi so user va so submission tang.
- Tach ro domain logic va integration logic.

## 2. Context va pham vi

Thanh phan ngoai he thong:
- Codeforces API / Vjudge endpoint.
- AI provider API.
- Relational database (PostgreSQL/MySQL).

Thanh phan trong he thong:
- UI module.
- Application services (use-cases).
- Domain model + policies.
- Infrastructure adapters (crawl/ai/database/scheduler).

## 3. Use-case quan trong

### 3.1 Dang ky user theo doi
Input:
- platform
- handle

Output:
- user da duoc tao/cap nhat

### 3.2 Dong bo submission
Input:
- userId
- sinceTimestamp

Output:
- danh sach submission moi sau khi deduplicate

### 3.3 Phan tich code bang AI
Input:
- sourceCode
- metadata (language, tags, verdict, rating)

Output:
- analysisResult co cau truc

### 3.4 Danh gia nang luc
Input:
- tap hop analysisResult theo user

Output:
- evaluationResult (score, rank, strengths, weaknesses)

## 4. Luong xu ly chi tiet

1. User them handle qua UI.
2. Use-case RegisterUser luu thong tin vao DB.
3. Scheduler kick off CrawlSubmissions job.
4. Crawler lay submissions moi, parser ve model chuan.
5. SubmissionRepository luu batch vao DB voi unique constraint.
6. AnalyzeSubmissions use-case lay cac submission chua analyze.
7. AI adapter build prompt + call model + parse JSON output.
8. AnalysisRepository luu ket qua phan tich.
9. EvaluateUser use-case tinh diem tong hop va phan loai.
10. UI query bao cao tu read service de hien thi.

## 5. Sequence diagram

```mermaid
sequenceDiagram
    participant U as User
    participant UI as UI/Controller
    participant APP as Application Service
    participant C as Crawler Adapter
    participant AI as AI Adapter
    participant R as Repository
    participant DB as Database

    U->>UI: Register handle
    UI->>APP: registerUser(command)
    APP->>R: saveUser(user)
    R->>DB: INSERT/UPDATE user

    Note over APP: Scheduler triggers crawl job

    APP->>C: fetchSubmissions(handle, since)
    C-->>APP: submissions[]
    APP->>R: saveSubmissions(submissions)
    R->>DB: UPSERT submissions

    APP->>R: findPendingForAnalysis(limit)
    R->>DB: SELECT pending submissions
    R-->>APP: pending[]

    loop each submission
        APP->>AI: analyze(submission)
        AI-->>APP: analysisResult
        APP->>R: saveAnalysis(analysisResult)
        R->>DB: INSERT analysis
    end

    APP->>APP: evaluateUser(userId)
    APP->>R: saveEvaluation(result)
    R->>DB: INSERT evaluation

    UI->>APP: getUserReport(userId)
    APP->>R: queryReport(userId)
    R->>DB: SELECT report data
    APP-->>UI: report DTO
```

## 6. Design decisions

### 6.1 Idempotent ingestion
- Submission luu theo externalSubmissionId + platform unique key.
- Cho phep job chay lai khong tao ban ghi trung.

### 6.2 Async-friendly pipeline
- Service duoc thiet ke theo buoc nho de de dua vao queue sau nay.
- Analyze step tach biet voi crawl step.

### 6.3 Structured AI output
- Yeu cau AI tra JSON schema co version.
- Parser validate schema, fail-fast neu format sai.

### 6.4 Failure handling
- Retry co gioi han cho call API.
- Luu trang thai submission: NEW, ANALYZING, ANALYZED, FAILED.
- Co dead-letter table cho case loi lap lai.

## 7. Performance va scale

Toi uu can thiet:
- Batch insert submissions va analysis.
- Index theo userId, platform, submittedAt.
- Phan trang query report theo user.
- Cache metadata problem/rating.

## 8. Logging, metric, tracing

Log key:
- jobId
- userId
- submissionId
- provider/model

Metric key:
- crawl_duration_seconds
- ai_latency_ms
- ai_error_rate
- analyzed_submissions_count

## 9. Security

- API key luu trong environment variable.
- Tuyet doi khong commit secret vao git.
- Redact sourceCode trong log neu can.

## 10. Ke hoach phat trien tiep

- Them queue worker cho AI analysis.
- Them feature drift detection cho score.
- Them chi so confidence cho tung ket qua AI.