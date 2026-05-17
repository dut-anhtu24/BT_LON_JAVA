CREATE DATABASE CODE_AI_ANALYZER;
USE CODE_AI_ANALYZER;

-- =========================================
-- 1. USERS
-- =========================================
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    display_name VARCHAR(120),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- =========================================
-- 2. TRACKED ACCOUNTS
-- =========================================
CREATE TABLE tracked_accounts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    platform VARCHAR(30) NOT NULL,
    handle VARCHAR(80) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_tracked_accounts_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT uq_platform_handle UNIQUE (platform, handle)
);

CREATE INDEX idx_tracked_accounts_user_id
ON tracked_accounts(user_id);

-- =========================================
-- 3. SUBMISSIONS
-- =========================================
CREATE TABLE submissions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tracked_account_id BIGINT NOT NULL,

    platform VARCHAR(30) NOT NULL,
    external_submission_id VARCHAR(64) NOT NULL,

    problem_code VARCHAR(80),
    language VARCHAR(60),
    verdict VARCHAR(30),
    rating INT,

    submitted_at DATETIME NOT NULL,

    source_code_url TEXT,

    analysis_status VARCHAR(20) NOT NULL DEFAULT 'NEW',

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_submissions_account
        FOREIGN KEY (tracked_account_id)
        REFERENCES tracked_accounts(id)
        ON DELETE CASCADE,

    CONSTRAINT uq_submission UNIQUE (platform, external_submission_id)
);

CREATE INDEX idx_submissions_account_time
ON submissions(tracked_account_id, submitted_at DESC);

CREATE INDEX idx_submissions_verdict
ON submissions(verdict);

CREATE INDEX idx_submissions_rating
ON submissions(rating);

CREATE INDEX idx_submissions_status
ON submissions(analysis_status);

-- =========================================
-- 4. ANALYSIS RESULTS
-- =========================================
CREATE TABLE analysis_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    submission_id BIGINT NOT NULL,

    provider VARCHAR(40) NOT NULL,
    model VARCHAR(80) NOT NULL,
    schema_version VARCHAR(20) NOT NULL,

    complexity_time VARCHAR(30),
    complexity_space VARCHAR(30),

    ai_usage_score DECIMAL(5,2),
    confidence_score DECIMAL(5,2),

    raw_response TEXT,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_analysis_submission
        FOREIGN KEY (submission_id)
        REFERENCES submissions(id)
        ON DELETE CASCADE
);

CREATE INDEX idx_analysis_submission
ON analysis_results(submission_id);

-- =========================================
-- 5. ANALYSIS TAGS
-- =========================================
CREATE TABLE analysis_tags (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    submission_id BIGINT NOT NULL,

    tag_type VARCHAR(20) NOT NULL,
    tag_name VARCHAR(50) NOT NULL,

    CONSTRAINT fk_tags_submission
        FOREIGN KEY (submission_id)
        REFERENCES submissions(id)
        ON DELETE CASCADE
);

CREATE INDEX idx_tags_submission
ON analysis_tags(submission_id);

CREATE INDEX idx_tags_name
ON analysis_tags(tag_name);

-- =========================================
-- 6. EVALUATION RESULTS
-- =========================================
CREATE TABLE evaluation_results (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,

    period_from DATETIME,
    period_to DATETIME,

    total_score DECIMAL(6,2) NOT NULL,
    skill_level VARCHAR(30) NOT NULL,

    strengths TEXT,
    weaknesses TEXT,

    recommendation TEXT,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_evaluation_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE
);

CREATE INDEX idx_evaluation_user_time
ON evaluation_results(user_id, created_at DESC);

-- =========================================
-- 7. PROCESSING JOBS
-- =========================================
CREATE TABLE processing_jobs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    job_type VARCHAR(40) NOT NULL,
    status VARCHAR(20) NOT NULL,

    retry_count INT DEFAULT 0,
    priority INT DEFAULT 0,

    started_at DATETIME,
    finished_at DATETIME,

    payload TEXT,
    error_message TEXT,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_jobs_status_type
ON processing_jobs(status, job_type);