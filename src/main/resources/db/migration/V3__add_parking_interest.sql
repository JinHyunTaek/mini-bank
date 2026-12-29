CREATE SEQUENCE interest_payment_seq;
CREATE SEQUENCE interest_accrual_seq;

-- 기존 계좌는 NORMAL
ALTER TABLE account ADD (
    product_type VARCHAR2(20) DEFAULT 'NORMAL' NOT NULL,
    CONSTRAINT ck_account_product_type CHECK (product_type IN ('NORMAL', 'PARKING'))
);

-- Oracle은 CHECK 조건을 직접 수정할 수 없어 지우고 같은 이름으로 다시 만든다 (INTEREST 추가)
ALTER TABLE account_tx DROP CONSTRAINT ck_tx_type;
ALTER TABLE account_tx ADD CONSTRAINT ck_tx_type
    CHECK (tx_type IN ('DEPOSIT', 'WITHDRAW', 'TRANSFER', 'INTEREST'));

ALTER TABLE account_tx DROP CONSTRAINT ck_tx_amount_sign;
ALTER TABLE account_tx ADD CONSTRAINT ck_tx_amount_sign CHECK (
    (tx_type = 'DEPOSIT' AND amount > 0)
    OR (tx_type = 'WITHDRAW' AND amount < 0)
    OR (tx_type = 'TRANSFER' AND amount <> 0)
    OR (tx_type = 'INTEREST' AND amount > 0)
);

-- 지급 기록: accrued_through까지의 미지급 적립분을 지급한 결과
CREATE TABLE interest_payment (
    payment_id NUMBER(20) CONSTRAINT pk_interest_payment PRIMARY KEY,
    account_id NUMBER(20) CONSTRAINT fk_interest_payment_account REFERENCES account(account_id) NOT NULL,
    accrued_through DATE NOT NULL,
    gross_amount NUMBER(20) NOT NULL,
    income_tax NUMBER(20) NOT NULL,
    local_income_tax NUMBER(20) NOT NULL,
    net_amount NUMBER(20) NOT NULL,
    created_at TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT uq_interest_payment UNIQUE (account_id, accrued_through),
    CONSTRAINT ck_interest_payment_date CHECK (accrued_through = TRUNC(accrued_through)),
    CONSTRAINT ck_interest_payment_amount CHECK (
        gross_amount >= 0 AND income_tax >= 0 AND local_income_tax >= 0 AND net_amount >= 0
    ),
    CONSTRAINT ck_interest_payment_net CHECK (
        net_amount = gross_amount - income_tax - local_income_tax
    )
);

-- 일별 적립: payment_id가 NULL이면 미지급
-- annual_interest = 구간별 잔액 × 연이율. 오차가 없도록 365로 나누지 않고 저장하고, 지급할 때 합계를 나눈다
CREATE TABLE interest_accrual (
    accrual_id NUMBER(20) CONSTRAINT pk_interest_accrual PRIMARY KEY,
    account_id NUMBER(20) CONSTRAINT fk_interest_accrual_account REFERENCES account(account_id) NOT NULL,
    accrual_date DATE NOT NULL,
    closing_balance NUMBER(20) NOT NULL,
    annual_interest NUMBER(22, 2) NOT NULL,
    payment_id NUMBER(20) CONSTRAINT fk_interest_accrual_payment REFERENCES interest_payment(payment_id),
    created_at TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT uq_interest_accrual UNIQUE (account_id, accrual_date),
    CONSTRAINT ck_interest_accrual_date CHECK (accrual_date = TRUNC(accrual_date)),
    CONSTRAINT ck_interest_accrual_amount CHECK (closing_balance >= 0 AND annual_interest >= 0)
);
