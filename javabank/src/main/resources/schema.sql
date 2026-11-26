CREATE TABLE IF NOT EXISTS customers (
    customer_id   INTEGER PRIMARY KEY AUTOINCREMENT,
    full_name     TEXT NOT NULL,
    email         TEXT NOT NULL,
    phone         TEXT NOT NULL,
    address       TEXT,
    created_at    TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS accounts (
    account_id     INTEGER PRIMARY KEY AUTOINCREMENT,
    account_number TEXT NOT NULL UNIQUE,
    customer_id    INTEGER NOT NULL,
    account_type   TEXT NOT NULL CHECK (account_type IN ('SAVINGS','CHECKING')),
    balance        NUMERIC NOT NULL DEFAULT 0 CHECK (balance >= 0),
    status         TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE','INACTIVE')),
    created_at     TEXT NOT NULL,
    FOREIGN KEY (customer_id) REFERENCES customers(customer_id)
);

CREATE TABLE IF NOT EXISTS transactions (
    transaction_id   INTEGER PRIMARY KEY AUTOINCREMENT,
    reference_number TEXT NOT NULL,
    account_id       INTEGER NOT NULL,
    type             TEXT NOT NULL CHECK (type IN ('DEPOSIT','WITHDRAWAL','TRANSFER_SENT','TRANSFER_RECEIVED')),
    amount           NUMERIC NOT NULL CHECK (amount > 0),
    balance_after    NUMERIC NOT NULL,
    status           TEXT NOT NULL CHECK (status IN ('COMPLETED','FAILED')),
    description      TEXT,
    related_account_id INTEGER,
    created_at       TEXT NOT NULL,
    FOREIGN KEY (account_id) REFERENCES accounts(account_id),
    FOREIGN KEY (related_account_id) REFERENCES accounts(account_id)
);

CREATE INDEX IF NOT EXISTS idx_tx_reference ON transactions(reference_number);
CREATE INDEX IF NOT EXISTS idx_tx_account   ON transactions(account_id);
CREATE INDEX IF NOT EXISTS idx_tx_created   ON transactions(created_at);
