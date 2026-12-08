-- Calderbridge Bank schema.
-- The branch network, the customers registered at each branch, everything the branch has recorded about them,
-- the people who can log in, and loan origination: applications, their stage history and their credit checks.

CREATE TABLE branch (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    branch_ref VARCHAR(16)  NOT NULL,
    name       VARCHAR(200) NOT NULL,
    town       VARCHAR(80),
    region     VARCHAR(20)  NOT NULL,
    sort_code  VARCHAR(8),
    opened_on  DATE,
    created_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_branch_ref UNIQUE (branch_ref)
) ENGINE = InnoDB;

CREATE TABLE customer (
    id                        BIGINT         NOT NULL AUTO_INCREMENT,
    customer_ref              VARCHAR(16)    NOT NULL,
    branch_id                 BIGINT         NOT NULL,
    first_name                VARCHAR(80)    NOT NULL,
    last_name                 VARCHAR(80)    NOT NULL,
    -- Never sent by the API. A credit check needs it; the API says only whether there is one.
    national_insurance_number VARCHAR(16),
    -- A calendar day. No time, no zone.
    date_of_birth             DATE,
    -- A signed-in customer sees the applications of the customer whose email is their login's email.
    email                     VARCHAR(160)   NOT NULL,
    phone                     VARCHAR(40),
    -- Pounds and pence. Never a float: money is counted, not measured.
    opening_deposit           DECIMAL(12, 2) NOT NULL,
    status                    VARCHAR(20)    NOT NULL,
    -- Internal only. Written by Financial Crime during screening. This column must
    -- never be returned by the API and must never appear on a screen in a branch.
    sanctions_screening_note  VARCHAR(500),
    onboarded_at              DATETIME(6),
    last_contacted_at         DATETIME(6),
    created_at                DATETIME(6)    NOT NULL,
    version                   BIGINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uq_customer_ref UNIQUE (customer_ref),
    CONSTRAINT fk_customer_branch FOREIGN KEY (branch_id) REFERENCES branch (id),
    CONSTRAINT ck_customer_deposit CHECK (opening_deposit >= 0)
) ENGINE = InnoDB;

-- Note: national_insurance_number is deliberately not unique. Customers onboarded in branch before the
-- digital forms went live do not all have one, and some were keyed in twice in different formats.
CREATE INDEX ix_customer_last_name ON customer (last_name);
CREATE INDEX ix_customer_branch_id ON customer (branch_id);
CREATE INDEX ix_customer_status ON customer (status);
CREATE INDEX ix_customer_email ON customer (email);

CREATE TABLE customer_note (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    customer_id BIGINT        NOT NULL,
    type        VARCHAR(20)   NOT NULL,
    subject     VARCHAR(200)  NOT NULL,
    detail      VARCHAR(2000),
    occurred_at DATETIME(6)   NOT NULL,
    created_at  DATETIME(6)   NOT NULL,
    -- The username of whoever logged it. Null for the notes carried over from the contractor's system.
    created_by  VARCHAR(80),
    PRIMARY KEY (id),
    CONSTRAINT fk_note_customer FOREIGN KEY (customer_id) REFERENCES customer (id) ON DELETE CASCADE
) ENGINE = InnoDB;

CREATE INDEX ix_note_customer_id ON customer_note (customer_id, occurred_at);

-- People who can log in. Staff are created by the platform team; customers register themselves.
CREATE TABLE app_user (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    username       VARCHAR(80)   NOT NULL,
    email          VARCHAR(160)  NOT NULL,
    password_hash  VARCHAR(100)  NOT NULL,
    display_name   VARCHAR(120)  NOT NULL,
    role           VARCHAR(20)   NOT NULL,
    -- The branch a BRANCH user works at, and only them.
    branch_id      BIGINT,
    -- A LENDING user who may approve above the officer limit, and only them.
    credit_manager BOOLEAN       NOT NULL DEFAULT FALSE,
    enabled        BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at     DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_app_user_username UNIQUE (username),
    CONSTRAINT uq_app_user_email UNIQUE (email),
    CONSTRAINT fk_app_user_branch FOREIGN KEY (branch_id) REFERENCES branch (id),
    CONSTRAINT ck_app_user_role CHECK (role IN ('LENDING', 'BRANCH', 'CUSTOMER')),
    CONSTRAINT ck_app_user_branch CHECK ((role = 'BRANCH') = (branch_id IS NOT NULL)),
    CONSTRAINT ck_app_user_manager CHECK (credit_manager = FALSE OR role = 'LENDING')
) ENGINE = InnoDB;

CREATE TABLE loan_application (
    id               BIGINT         NOT NULL AUTO_INCREMENT,
    application_ref  VARCHAR(16)    NOT NULL,
    customer_id      BIGINT         NOT NULL,
    -- PERSONAL_LOAN, CAR_LOAN, HOME_IMPROVEMENT or SMALL_BUSINESS.
    product          VARCHAR(20)    NOT NULL,
    requested_amount DECIMAL(12, 2) NOT NULL,
    term_months      INT            NOT NULL,
    purpose          VARCHAR(500)   NOT NULL,
    -- What underwriting agreed to lend. Never more than requested. Null until set.
    agreed_amount    DECIMAL(12, 2),
    stage            VARCHAR(20)    NOT NULL,
    -- BRANCH, LENDING or ONLINE.
    channel          VARCHAR(20)    NOT NULL,
    -- The username of whoever submitted it.
    created_by       VARCHAR(80)    NOT NULL,
    submitted_at     DATETIME(6)    NOT NULL,
    updated_at       DATETIME(6)    NOT NULL,
    -- The UK calendar day it was paid out.
    disbursed_on     DATE,
    version          BIGINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uq_application_ref UNIQUE (application_ref),
    CONSTRAINT fk_application_customer FOREIGN KEY (customer_id) REFERENCES customer (id),
    CONSTRAINT ck_application_amounts CHECK (requested_amount > 0
        AND (agreed_amount IS NULL OR (agreed_amount > 0 AND agreed_amount <= requested_amount))),
    CONSTRAINT ck_application_term CHECK (term_months > 0),
    CONSTRAINT ck_application_disbursed CHECK ((stage = 'DISBURSED') = (disbursed_on IS NOT NULL)),
    CONSTRAINT ck_application_approved CHECK (stage NOT IN ('APPROVED', 'DISBURSED') OR agreed_amount IS NOT NULL)
) ENGINE = InnoDB;

CREATE INDEX ix_application_customer ON loan_application (customer_id);
CREATE INDEX ix_application_stage ON loan_application (stage);
CREATE INDEX ix_application_submitted_at ON loan_application (submitted_at);

-- Every stage an application has been in, who moved it and why. Written once, never changed: the regulator
-- asked to see exactly this.
CREATE TABLE application_stage_change (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    application_id BIGINT        NOT NULL,
    -- Null for the entry that records the application being submitted.
    from_stage     VARCHAR(20),
    to_stage       VARCHAR(20)   NOT NULL,
    reason         VARCHAR(500),
    changed_by     VARCHAR(80)   NOT NULL,
    changed_at     DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_stage_change_application FOREIGN KEY (application_id) REFERENCES loan_application (id)
) ENGINE = InnoDB;

CREATE INDEX ix_stage_change_application ON application_stage_change (application_id, changed_at);

-- Creating triggers needs log_bin_trust_function_creators = 1 on MySQL with binary logging on (see the README).
CREATE TRIGGER trg_stage_change_no_update
    BEFORE UPDATE ON application_stage_change
    FOR EACH ROW
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'application_stage_change is append-only';

CREATE TRIGGER trg_stage_change_no_delete
    BEFORE DELETE ON application_stage_change
    FOR EACH ROW
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'application_stage_change is append-only';

-- One answer from the credit bureau. Every completed search is kept: each leaves a mark on the customer's
-- credit file. The score is for the Lending team only; branches see the band.
CREATE TABLE credit_check (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    application_id   BIGINT       NOT NULL,
    score            INT          NOT NULL,
    band             VARCHAR(20)  NOT NULL,
    bureau_reference VARCHAR(40)  NOT NULL,
    checked_by       VARCHAR(80)  NOT NULL,
    checked_at       DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_credit_check_application FOREIGN KEY (application_id) REFERENCES loan_application (id),
    CONSTRAINT ck_credit_check_score CHECK (score BETWEEN 300 AND 900)
) ENGINE = InnoDB;

CREATE INDEX ix_credit_check_application ON credit_check (application_id, checked_at);
