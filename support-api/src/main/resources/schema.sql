CREATE TABLE IF NOT EXISTS exchange_rates
(
    source_currency
    CHAR
(
    3
) NOT NULL,
    target_currency CHAR
(
    3
) NOT NULL,
    rate DECIMAL
(
    16,
    8
) NOT NULL CHECK
(
    rate >
    0
),
    updated_by VARCHAR
(
    200
) NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
                             PRIMARY KEY (source_currency,target_currency),
    CHECK
(
    source_currency
    <>
    target_currency
)
    );
CREATE TABLE IF NOT EXISTS conversions
(
    id
    VARCHAR
(
    36
) PRIMARY KEY,
    user_id BIGINT NOT NULL CHECK
(
    user_id >
    0
),
    user_name VARCHAR
(
    200
) NOT NULL,
    requested_by VARCHAR
(
    200
) NOT NULL,
    initial_amount DECIMAL
(
    24,
    4
) NOT NULL CHECK
(
    initial_amount >
    0
),
    final_amount DECIMAL
(
    24,
    4
) NOT NULL CHECK
(
    final_amount
    >=
    0
),
    source_currency CHAR
(
    3
) NOT NULL,
    target_currency CHAR
(
    3
) NOT NULL,
    applied_rate DECIMAL
(
    16,
    8
) NOT NULL CHECK
(
    applied_rate >
    0
),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
                             CHECK (source_currency <> target_currency)
    );
CREATE INDEX IF NOT EXISTS idx_conversions_actor ON conversions(requested_by);
