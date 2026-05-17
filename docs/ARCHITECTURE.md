# Code Analyzer System - Architecture

## 1. Muc tieu he thong

He thong duoc thiet ke de phan tich nang luc giai thuat cua lap trinh vien thong qua du lieu submission tu cac OJ nhu Codeforces/Vjudge.

Muc tieu chinh:
- Quan ly danh sach user can theo doi.
- Dong bo submission theo lich.
- Phan tich code bang AI (thuat toan, do phuc tap, dau hieu AI-assisted).
- Tinh diem va tao nhan xet nang luc.
- Luu vet ket qua de truy van va hien thi.

## 2. Kieu kien truc

src/main/java/vn/edu/dut/codeanalyzer/
├── domain/                  # Không phụ thuộc bất kỳ library nào ngoài Java core
│   ├── model/               # User, Submission, AnalysisResult, EvaluationResult
│   ├── repository/          # UserRepository, SubmissionRepository (Interfaces)
│   ├── service/             # ScoreCalculator, SkillLevelClassifier (Logic tính điểm)
│   └── policy/              # Các rule đánh giá
├── application/             # Nơi chứa Use Case, điều phối luồng
│   ├── usecase/             # AnalyzeSubmissionsUseCase, EvaluateUserUseCase
│   └── dto/                 # Data Transfer Objects
├── infrastructure/          # Chứa các implementation cụ thể
│   ├── ai/                  # OpenAIClient, PromptBuilder, JsonParser
│   ├── crawl/               # CodeforcesCrawler, VjudgeCrawler
│   ├── persistence/         # JpaUserRepository, Postgres config
│   └── scheduler/           # Cron jobs (thực thi định kỳ 1 ngày/lần)
└── ui/                      # Giao diện (JavaFX/Swing) hoặc REST Controllers
    └── controller/          # Lắng nghe request và gọi Use Case

He thong ap dung kien truc huong layer voi nguyen tac Clean Architecture:

UI -> Application Service -> Domain <- Infrastructure -> Data

Nguyen tac cot loi:
- Domain la trung tam nghiep vu, khong phu thuoc framework, DB hay API ngoai.
- Infrastructure chi implement contract do Domain/Application dat ra.
- Moi luong di qua service/use-case, tranh goi cheo khong kiem soat.

## 3. Layer va trach nhiem

### 3.1 UI Layer

Thu muc: ui

Trach nhiem:
- Nhan input (username, khoang thoi gian, che do phan tich).
- Hien thi ket qua (score, xu huong, thong ke).
- Goi xuong service layer qua controller/use-case facade.

Khong duoc:
- Truy cap DB truc tiep.
- Chua nghiep vu tinh diem/phan loai.
- Goi API AI hoac crawler truc tiep.

### 3.2 Application Service Layer

Thu muc: service

Trach nhiem:
- Dieu phoi use-case: them user, dong bo submission, phan tich, danh gia.
- Quan ly transaction boundary va idempotency o muc use-case.
- Chuyen doi du lieu qua DTO giua UI va Domain.

Use-case chinh:
- RegisterUserUseCase
- CrawlSubmissionsUseCase
- AnalyzeSubmissionsUseCase
- EvaluateUserUseCase
- BuildUserReportUseCase

### 3.3 Domain Layer

Thu muc: domain

Trach nhiem:
- Chua model nghiep vu, rule tinh diem, policy phan loai.
- Dinh nghia repository interface va gateway contract.
- Chua cac service nghiep vu khong phu thuoc cong nghe.

Thanh phan:
- model: User, Submission, AnalysisResult, EvaluationResult
- repository: UserRepository, SubmissionRepository, AnalysisRepository, EvaluationRepository
- service: ScoreCalculator, SkillLevelClassifier, AnalysisQualityPolicy

### 3.4 Infrastructure Layer

Thu muc: infrastructure

Trach nhiem:
- Tich hop he thong ben ngoai (OJ API, AI provider, DB, scheduler).
- Implement repository/gateway interface tu domain.
- Chua adapter, mapper, parser, retry/backoff.

Module:
- crawl: CodeforcesCrawler, VjudgeCrawler, submission parser
- ai: prompt builder, provider client, response parser, guardrail
- database: JDBC config, repository implementation, migration runner
- scheduler: cron job, lock tranh chay trung

### 3.5 Data Layer

Thu muc: data

Trach nhiem:
- Chua script schema/migration va seed data.
- Dinh nghia index, constraint, strategy luu tru.

## 4. Dependency Rule

Huong phu thuoc hop le:
- UI -> service
- service -> domain
- infrastructure -> domain (implements interface)
- data duoc infrastructure su dung de khoi tao DB

Huong phu thuoc khong hop le:
- domain -> infrastructure
- domain -> ui
- ui -> database truc tiep

## 5. Luong nghiep vu tong quat

Luong pipeline chuan:
1. User duoc dang ky vao he thong.
2. Scheduler kich hoat crawl submissions moi.
3. Submission duoc luu tam va deduplicate theo submissionId.
4. AI phan tich code, trich xuat dac trung.
5. Domain service tinh score va xep hang muc nang luc.
6. Ket qua duoc persist va phuc vu truy van/report.

## 6. Non-functional requirements

Yeu cau ve chat luong:
- Reliability: co retry/backoff cho crawl va AI call.
- Observability: log theo requestId/jobId, metric cho latency va error rate.
- Scalability: tach pipeline crawl/analyze bang queue khi tai cao.
- Security: quan ly API key qua env/secret manager, khong hardcode.
- Testability: domain co the unit test doc lap khong can DB/API.

## 7. Cau truc de xuat cho du an AI

src/
- domain/
	- model/
	- repository/
	- service/
- service/
	- dto/
	- usecase/
	- pipeline/
- infrastructure/
	- ai/
		- client/
		- prompt/
		- parser/
		- provider/
	- crawl/
	- database/
		- repository/
		- migration/
	- scheduler/
- ui/
	- controller/
	- viewmodel/
- data/
	- schema.sql

## 8. Dinh huong mo rong

- Ho tro nhieu AI provider (OpenAI, local LLM, Azure OpenAI) qua Strategy.
- Bo sung queue cho asynchronous pipeline (crawl -> analyze -> evaluate).
- Them dashboard tong hop xu huong theo tuan/thang.
- Ho tro them OJ: LeetCode, AtCoder, Kattis.