# Code_Analyze_AI

📌 Project Description

AI Codeforces Analyzer is a full-stack system designed to collect, analyze, and evaluate competitive programming submissions from Codeforces.

The system crawls user submissions, stores structured data in a database, and applies algorithmic analysis combined with AI-based evaluation to assess code quality, performance, and optimization level.

It is built with a modular architecture including:

Crawling Layer: Automatically retrieves submissions, problem data, and user activity from Codeforces
Database Layer: Stores users, submissions, problems, and evaluation results with a well-structured schema
Service Layer: Handles business logic such as scoring, analysis, and data processing
AI Evaluation Module: Analyzes source code for complexity, optimization, and coding patterns
UI Layer: Provides visualization of results, rankings, and insights
🎯 Key Features
Crawl real-time submission data from Codeforces
Store and manage large-scale competitive programming datasets
Analyze algorithm complexity and detect optimization techniques
Score submissions based on performance and code quality
Provide insights for improving competitive programming skills
Visualize user progress and ranking
🧠 Scoring System

The evaluation system combines multiple factors:

Algorithm efficiency (time complexity)
Code optimization techniques
Execution performance
AI-based code quality assessment

Weighted scoring ensures a balanced and fair evaluation.

🛠 Tech Stack
Backend: Java / C (algorithm modules)
Database: SQL Server / MySQL
Crawler: Web scraping + DOM parsing
AI Module: Custom evaluation logic (ML/heuristics)
Frontend: (optional) Web UI / dashboard
🚀 Purpose

This project aims to:

Help students improve competitive programming skills
Provide automated code evaluation beyond traditional judging
Explore the integration of AI in code analysis systems
📈 Future Improvements
Real-time submission tracking
Advanced AI models for deeper code understanding
Integration with multiple competitive programming platforms
Visualization of algorithm patterns and learning paths

## Cài đặt nhanh

1. Cài Java 11+ và MySQL.
2. Tạo database `code_ai_analyzer` theo chuỗi kết nối trong `resources/application.properties`.
3. Đặt API Claude bằng một trong các cách sau:
	- Biến môi trường: `ANTHROPIC_API_KEY`
	- Hoặc trong màn hình `System Configuration` của ứng dụng
4. Nếu muốn đổi model Claude, dùng `claude-3-5-haiku-latest` làm mặc định hoặc cấu hình lại trong UI.
5. Chạy ứng dụng từ `ui.viewmodel.MainFrame`.

## Cách sử dụng

1. Mở `User Management` để thêm nick Codeforces/Vjudge vào hệ thống.
2. Chạy `Manual Grade` để crawl submission, gửi source code lên Claude và lưu kết quả vào DB.
3. Dùng `Dashboard` và `Report` để xem thống kê, đánh giá và lịch sử phân tích.
4. Scheduler nền sẽ tự crawl và phân tích theo chu kỳ đã cấu hình trong `System Configuration`.

## Cấu hình chính

- `ANTHROPIC_API_KEY` hoặc `codeai.claude.apiKey`
- `ANTHROPIC_MODEL` hoặc `codeai.claude.model`
- `ANTHROPIC_ENDPOINT` hoặc `codeai.claude.endpoint`
- `app.scheduler.cron` với các giá trị `12_HOURS`, `1_DAY`, `3_DAYS`, `1_WEEK`
- `app.crawl.retry_limit` để giới hạn số lần retry của crawler
