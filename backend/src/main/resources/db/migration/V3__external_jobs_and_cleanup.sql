-- V3__external_jobs_and_cleanup.sql
-- Support real, auto-synced external jobs (Remotive, Jobicy, Arbeitnow) without fake recruiter records,
-- and remove the initial demo/fake seeded job postings.

ALTER TABLE jobs
    MODIFY COLUMN company_id BIGINT NULL,
    ADD COLUMN source VARCHAR(30) NOT NULL DEFAULT 'DIRECT',
    ADD COLUMN external_id VARCHAR(191) NULL,
    ADD COLUMN external_url VARCHAR(1000) NULL,
    ADD COLUMN external_company_name VARCHAR(180) NULL,
    ADD COLUMN external_company_logo VARCHAR(500) NULL,
    ADD COLUMN published_at DATETIME(6) NULL;

ALTER TABLE jobs
    ADD CONSTRAINT uk_jobs_source_external UNIQUE (source, external_id),
    ADD INDEX idx_jobs_source (source);

-- Remove demo/fake seeded jobs created during initial prototyping
DELETE FROM applications WHERE job_id IN (
    SELECT id FROM jobs WHERE slug IN (
        'senior-java-backend-engineer-nexustech',
        'full-stack-engineer-react-spring-boot-nexustech',
        'payments-platform-engineer-finpay',
        'frontend-engineer-typescript-react-finpay',
        'devops-cloud-reliability-engineer-nexustech',
        'software-engineering-intern-backend-finpay'
    )
);

DELETE FROM saved_jobs WHERE job_id IN (
    SELECT id FROM jobs WHERE slug IN (
        'senior-java-backend-engineer-nexustech',
        'full-stack-engineer-react-spring-boot-nexustech',
        'payments-platform-engineer-finpay',
        'frontend-engineer-typescript-react-finpay',
        'devops-cloud-reliability-engineer-nexustech',
        'software-engineering-intern-backend-finpay'
    )
);

DELETE FROM jobs WHERE slug IN (
    'senior-java-backend-engineer-nexustech',
    'full-stack-engineer-react-spring-boot-nexustech',
    'payments-platform-engineer-finpay',
    'frontend-engineer-typescript-react-finpay',
    'devops-cloud-reliability-engineer-nexustech',
    'software-engineering-intern-backend-finpay'
);
