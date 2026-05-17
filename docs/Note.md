 # Đề xuất các bước tiếp theo (Thiết kế Logic)

Vì phần khung (`Interfaces` và các `Class` trống) dường như đã được Copilot tạo sẵn khá đầy đủ, bước tiếp theo là triển khai phần logic (`implementation`) bên trong các lớp này.

Để tránh bị ngợp, nên triển khai theo hướng **Bottom-Up** (từ tầng thấp lên tầng cao).

---

## Bước 1: Kết nối Cơ sở dữ liệu (Database Layer)

- Viết code cho `DatabaseConfig.java` để thiết lập kết nối cơ sở dữ liệu:
  - Có thể dùng:
    - `HikariCP`
    - hoặc `JDBC` thuần

- Triển khai các phương thức CRUD cho:
  - `JdbcUserRepository`
  - `JdbcSubmissionRepository`
  - và các repository khác

Ví dụ:
- `save()`
- `findById()`
- `findAll()`
- `deleteById()`

---

## Bước 2: Xây dựng Crawler (Crawl Layer)

Tập trung triển khai lớp:

```java
CodeforcesCrawler.java
```

### Công việc chính

- Gọi API của Codeforces:

```text
https://codeforces.com/api/user.status
```

- Nhận dữ liệu JSON trả về
- Parse JSON
- Mapping dữ liệu vào model:

```java
Submission
```

### Có thể sử dụng

- `HttpClient`
- `OkHttp`
- `Jackson`
- `Gson`

---

## Bước 3: Tích hợp AI (AI Layer)

### Cấu hình AI Provider

Triển khai:

```java
OpenAIProviderClient.java
```

Hoặc:
- Gemini
- Claude
- OpenRouter

### Chức năng

- Gửi request chứa source code bài nộp
- Nhận phản hồi từ AI

---

### Prompt Engineering

Triển khai:

```java
PromptTemplateFactory
```

Mục tiêu:
- Sinh prompt chuẩn
- Tối ưu cho việc phân tích code

Ví dụ:
- đánh giá độ phức tạp
- phát hiện anti-pattern
- chấm điểm clean code

---

### Parse phản hồi AI

Triển khai:

```java
AnalysisResponseParser
```

Chức năng:
- Parse JSON AI trả về
- Mapping thành object:

```java
AnalysisResult
```

---

## Bước 4: Ráp nối Logic (Use Cases & UI)

### Hoàn thiện Use Cases

Ví dụ:

```java
CrawlSubmissionsUseCase
```

Luồng xử lý:

```text
Crawler
    ↓
Repository
    ↓
AI Analysis
    ↓
Save Database
```

---

### Kết nối UI

Hoàn thiện luồng:

```text
Swing UI
    ↓
Controller
    ↓
UseCase
    ↓
Service/Repository
```

Ví dụ:
- Nút "Crawl"
- Nút "Analyze"
- Nút "View Result"

sẽ gọi xuống:
- `Controller`
- rồi tới `UseCase`
- rồi xử lý nghiệp vụ tương ứng

---

# Gợi ý thứ tự ưu tiên triển khai

```text
Database
    ↓
Crawler
    ↓
AI Integration
    ↓
Use Cases
    ↓
UI
```

Lý do:
- UI phụ thuộc toàn bộ logic bên dưới
- Nếu làm UI trước sẽ khó test và dễ phải sửa nhiều lần
```