ALTER TABLE account
    ADD CONSTRAINT ck_account_no_format
        CHECK (REGEXP_LIKE(account_no, '^[0-9]{20}$'));