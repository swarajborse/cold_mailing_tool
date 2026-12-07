-- FounderReach PostgreSQL Initial Schema
-- Normalized schema with provenance, verification levels, and outreach tracking.

CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL DEFAULT 'USER',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE user_profiles (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    full_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    headline VARCHAR(255),
    location VARCHAR(255),
    career_goals TEXT,
    resume_file_name VARCHAR(255),
    resume_raw_text TEXT,
    resume_parse_status VARCHAR(40) NOT NULL DEFAULT 'NONE',
    resume_parsed_at TIMESTAMP WITH TIME ZONE,
    completeness_score INTEGER NOT NULL DEFAULT 0,
    onboarding_completed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE user_skills (
    id BIGSERIAL PRIMARY KEY,
    profile_id BIGINT NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL,
    category VARCHAR(80),
    proficiency VARCHAR(50),
    source VARCHAR(40) NOT NULL DEFAULT 'MANUAL',
    CONSTRAINT uq_user_skill UNIQUE (profile_id, name)
);

CREATE TABLE user_educations (
    id BIGSERIAL PRIMARY KEY,
    profile_id BIGINT NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
    institution VARCHAR(255) NOT NULL,
    degree VARCHAR(255),
    field_of_study VARCHAR(255),
    graduation_year VARCHAR(32),
    grade VARCHAR(64)
);

CREATE TABLE user_experiences (
    id BIGSERIAL PRIMARY KEY,
    profile_id BIGINT NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
    organization VARCHAR(255) NOT NULL,
    role_title VARCHAR(255) NOT NULL,
    duration VARCHAR(120),
    description TEXT,
    is_internship BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE user_projects (
    id BIGSERIAL PRIMARY KEY,
    profile_id BIGINT NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    tech_stack VARCHAR(500),
    project_url VARCHAR(500)
);

CREATE TABLE user_preferred_industries (
    profile_id BIGINT NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
    industry VARCHAR(255) NOT NULL,
    PRIMARY KEY (profile_id, industry)
);

CREATE TABLE user_preferred_locations (
    profile_id BIGINT NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
    location VARCHAR(255) NOT NULL,
    PRIMARY KEY (profile_id, location)
);

CREATE TABLE user_target_companies (
    profile_id BIGINT NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
    company_name VARCHAR(255) NOT NULL,
    PRIMARY KEY (profile_id, company_name)
);

CREATE TABLE startups (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    slug VARCHAR(255) NOT NULL UNIQUE,
    description TEXT NOT NULL,
    website VARCHAR(500) NOT NULL,
    domain VARCHAR(255),
    industry VARCHAR(160) NOT NULL,
    location VARCHAR(160) NOT NULL,
    stage VARCHAR(120),
    company_size VARCHAR(120),
    careers_page VARCHAR(500),
    linkedin_url VARCHAR(500),
    funding_info TEXT,
    public_contact_email VARCHAR(255),
    last_verified_date DATE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE startup_sources (
    id BIGSERIAL PRIMARY KEY,
    startup_id BIGINT NOT NULL REFERENCES startups(id) ON DELETE CASCADE,
    source_name VARCHAR(160) NOT NULL,
    source_url VARCHAR(600) NOT NULL,
    source_type VARCHAR(80) NOT NULL,
    verified_at DATE
);

CREATE TABLE founders (
    id BIGSERIAL PRIMARY KEY,
    startup_id BIGINT NOT NULL REFERENCES startups(id) ON DELETE CASCADE,
    name VARCHAR(255) NOT NULL,
    role VARCHAR(255),
    background TEXT,
    public_profile_url VARCHAR(500),
    source_url VARCHAR(600),
    last_verified_date DATE,
    CONSTRAINT uq_founder_per_startup UNIQUE (startup_id, name)
);

CREATE TABLE founder_emails (
    id BIGSERIAL PRIMARY KEY,
    founder_id BIGINT NOT NULL REFERENCES founders(id) ON DELETE CASCADE,
    email VARCHAR(255) NOT NULL,
    contact_type VARCHAR(60) NOT NULL DEFAULT 'FOUNDER_DIRECT',
    source_url VARCHAR(600),
    discovery_method VARCHAR(120) NOT NULL,
    verification_status VARCHAR(40) NOT NULL,
    confidence_level VARCHAR(30) NOT NULL,
    mx_records TEXT,
    notes TEXT,
    last_checked_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uq_founder_email UNIQUE (founder_id, email)
);

CREATE TABLE email_drafts (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    startup_id BIGINT NOT NULL REFERENCES startups(id) ON DELETE CASCADE,
    founder_id BIGINT NOT NULL REFERENCES founders(id) ON DELETE CASCADE,
    founder_email_id BIGINT REFERENCES founder_emails(id) ON DELETE SET NULL,
    subject VARCHAR(300) NOT NULL,
    body TEXT NOT NULL,
    word_count INTEGER NOT NULL,
    generation_mode VARCHAR(40) NOT NULL,
    model_name VARCHAR(120),
    grounding_verified BOOLEAN NOT NULL DEFAULT TRUE,
    grounding_notes TEXT,
    personalization_signals TEXT,
    generation_inputs_snapshot TEXT,
    status VARCHAR(40) NOT NULL DEFAULT 'DRAFT',
    last_test_recipient VARCHAR(255),
    last_test_delivery_mode VARCHAR(40),
    last_test_sent_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE TABLE outreach_records (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    startup_id BIGINT NOT NULL REFERENCES startups(id) ON DELETE CASCADE,
    founder_id BIGINT NOT NULL REFERENCES founders(id) ON DELETE CASCADE,
    email_draft_id BIGINT REFERENCES email_drafts(id) ON DELETE SET NULL,
    email_subject VARCHAR(300) NOT NULL,
    status VARCHAR(40) NOT NULL DEFAULT 'DRAFT',
    notes TEXT,
    is_simulated BOOLEAN NOT NULL DEFAULT TRUE,
    sent_at TIMESTAMP WITH TIME ZONE,
    next_follow_up_date DATE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_outreach_user_founder UNIQUE (user_id, founder_id)
);

-- Indexes for fast discovery, filtering, and user-scoped queries
CREATE INDEX idx_startups_industry ON startups(industry);
CREATE INDEX idx_startups_location ON startups(location);
CREATE INDEX idx_startups_stage ON startups(stage);
CREATE INDEX idx_founders_startup_id ON founders(startup_id);
CREATE INDEX idx_founder_emails_founder_id ON founder_emails(founder_id);
CREATE INDEX idx_email_drafts_user_id ON email_drafts(user_id);
CREATE INDEX idx_outreach_user_status ON outreach_records(user_id, status);
