CREATE SEQUENCE account_seq;
CREATE SEQUENCE account_tx_seq;
CREATE SEQUENCE transfer_no_seq;

create table account(
    account_id number(20) constraint pk_account primary key,
    account_no VARCHAR2(50) constraint uq_account_number unique not null,
    owner VARCHAR2(50 char) not null,
    status VARCHAR2(20) NOT NULL,
    created_at TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
    balance number(20) default 0 not null,
    CONSTRAINT ck_account_balance CHECK (balance >= 0),
--     정상(ACTIVE), 정지(SUSPENDED), 해지(CLOSED)
    CONSTRAINT ck_status check (
        status in ('ACTIVE','SUSPENDED','CLOSED')
        )
);

create table account_tx(
    transaction_id number(20) constraint pk_account_tx primary key,
    account_id number(20) constraint fk_account_id references account(account_id) not null,
    tx_type VARCHAR2(20) NOT NULL,
    amount number(20) not null,
    created_at TIMESTAMP DEFAULT SYSTIMESTAMP NOT NULL,
    counterpart_account_id number(20) constraint fk_counterpart_account_id references account(account_id),
    transfer_no number(20),
    CONSTRAINT ck_tx_type CHECK (tx_type IN ('DEPOSIT', 'WITHDRAW','TRANSFER')),
    CONSTRAINT ck_transfer_counterpart CHECK (
        (tx_type = 'TRANSFER' AND counterpart_account_id IS NOT NULL)
            OR
        (tx_type <> 'TRANSFER' AND counterpart_account_id IS NULL)
        ),
    CONSTRAINT ck_transfer_no_seq check (
        (tx_type = 'TRANSFER' and transfer_no is not null)
        or
        (tx_type <> 'TRANSFER' and transfer_no is null)
        ),
    CONSTRAINT ck_tx_amount_sign check (
        (tx_type = 'DEPOSIT' and amount > 0)
        or (tx_type = 'WITHDRAW' and amount < 0)
        or (tx_type = 'TRANSFER' and amount <> 0)
        ),
--     counterpart_account_id null일 때는 해당 조건 자체가 null이어서 통과
    CONSTRAINT ck_tx_counterpart_id check (
        account_id <> counterpart_account_id
        )
);

CREATE INDEX ix_account_tx_account_created
    ON account_tx (account_id, created_at);
