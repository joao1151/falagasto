CREATE TABLE expenses (
    id          UUID PRIMARY KEY,
    wallet_id   UUID                     NOT NULL,
    amount      NUMERIC(9, 2)            NOT NULL CHECK (amount > 0),
    description VARCHAR(120)             NOT NULL,
    category    VARCHAR(20)              NOT NULL,
    spent_on    DATE                     NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX expenses_by_wallet_and_date ON expenses (wallet_id, spent_on);
