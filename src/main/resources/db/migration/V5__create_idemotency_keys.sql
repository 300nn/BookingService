create table idempotency_keys (
    id bigserial primary key,
    operation varchar(100) not null,
    idempotency_key varchar(255) not null,
    request_hash varchar(128) not null,
    status varchar(50) not null,
    response_json text,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    constraint uk_idempotency_operation_key unique (operation, idempotency_key)
);