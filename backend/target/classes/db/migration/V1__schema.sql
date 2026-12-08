-- Calderbridge Bank baseline schema.
-- The branch network, the customers registered at each branch, and everything
-- the branch has recorded about them.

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
    national_insurance_number VARCHAR(16),
    date_of_birth             DATE,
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
    PRIMARY KEY (id),
    CONSTRAINT uq_customer_ref UNIQUE (customer_ref),
    CONSTRAINT fk_customer_branch FOREIGN KEY (branch_id) REFERENCES branch (id)
) ENGINE = InnoDB;

-- Note: national_insurance_number is deliberately not unique. It is nullable, and
-- customers onboarded in branch before the digital forms went live do not all have one.
CREATE INDEX ix_customer_last_name ON customer (last_name);
CREATE INDEX ix_customer_branch_id ON customer (branch_id);
CREATE INDEX ix_customer_status ON customer (status);
CREATE INDEX ix_customer_ni ON customer (national_insurance_number);

CREATE TABLE customer_note (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    customer_id BIGINT        NOT NULL,
    type        VARCHAR(20)   NOT NULL,
    subject     VARCHAR(200)  NOT NULL,
    detail      VARCHAR(2000),
    occurred_at DATETIME(6)   NOT NULL,
    created_at  DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_note_customer FOREIGN KEY (customer_id) REFERENCES customer (id) ON DELETE CASCADE
) ENGINE = InnoDB;

CREATE INDEX ix_note_customer_id ON customer_note (customer_id);
CREATE INDEX ix_note_occurred_at ON customer_note (occurred_at);
