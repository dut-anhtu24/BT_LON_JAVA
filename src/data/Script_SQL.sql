-- =========================================
-- 1. USERS
-- =========================================
CREATE TABLE users (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    display_name NVARCHAR(120),
    created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
    updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
);

-- =========================================
-- 2. TRACKED ACCOUNTS
-- =========================================
CREATE TABLE tracked_accounts (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    user_id BIGINT NOT NULL,
    platform NVARCHAR(30) NOT NULL,
    handle NVARCHAR(80) NOT NULL,
    is_active BIT NOT NULL DEFAULT 1,
    created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
    updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),

    CONSTRAINT fk_tracked_accounts_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT uq_platform_handle UNIQUE (platform, handle)
);

CREATE INDEX idx_tracked_accounts_user_id
ON tracked_accounts(user_id);

-- =========================================
-- 3. SUBMISSIONS (KHÔNG PARTITION - SIMPLE)
-- =========================================
CREATE TABLE submissions (
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    tracked_account_id BIGINT NOT NULL,

    platform NVARCHAR(30) NOT NULL,
    external_submission_id NVARCHAR(64) NOT NULL,

    problem_code NVARCHAR(80),
    language NVARCHAR(60),
    verdict NVARCHAR(30),
    rating INT,

    submitted_at DATETIME2 NOT NULL,

    source_code_url NVARCHAR(MAX),

    analysis_status NVARCHAR(20) NOT NULL DEFAULT 'NEW',

    created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
    updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),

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
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    submission_id BIGINT NOT NULL,

    provider NVARCHAR(40) NOT NULL,
    model NVARCHAR(80) NOT NULL,
    schema_version NVARCHAR(20) NOT NULL,

    complexity_time NVARCHAR(30),
    complexity_space NVARCHAR(30),

    ai_usage_score DECIMAL(5,2),
    confidence_score DECIMAL(5,2),

    raw_response NVARCHAR(MAX),

    created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),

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
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    submission_id BIGINT NOT NULL,

    tag_type NVARCHAR(20) NOT NULL,
    tag_name NVARCHAR(50) NOT NULL,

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
    id BIGINT IDENTITY(1,1) PRIMARY KEY,
    user_id BIGINT NOT NULL,

    period_from DATETIME2,
    period_to DATETIME2,

    total_score DECIMAL(6,2) NOT NULL,
    skill_level NVARCHAR(30) NOT NULL,

    strengths NVARCHAR(MAX),
    weaknesses NVARCHAR(MAX),

    recommendation NVARCHAR(MAX),

    created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),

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
    id BIGINT IDENTITY(1,1) PRIMARY KEY,

    job_type NVARCHAR(40) NOT NULL,
    status NVARCHAR(20) NOT NULL,

    retry_count INT DEFAULT 0,
    priority INT DEFAULT 0,

    started_at DATETIME2,
    finished_at DATETIME2,

    payload NVARCHAR(MAX),
    error_message NVARCHAR(MAX),

    created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
);

CREATE INDEX idx_jobs_status_type
ON processing_jobs(status, job_type);

-- =========================================
-- TRIGGER AUTO UPDATE updated_at
-- =========================================
GO

CREATE TRIGGER trg_users_updated_at
ON users
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE users
    SET updated_at = SYSDATETIME()
    WHERE id IN (SELECT id FROM inserted);
END;
GO

CREATE TRIGGER trg_accounts_updated_at
ON tracked_accounts
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE tracked_accounts
    SET updated_at = SYSDATETIME()
    WHERE id IN (SELECT id FROM inserted);
END;
GO

CREATE TRIGGER trg_submissions_updated_at
ON submissions
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE submissions
    SET updated_at = SYSDATETIME()
    WHERE id IN (SELECT id FROM inserted);
END;
GO