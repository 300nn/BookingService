create table reservations
(
    id          bigserial primary key,
    user_id     bigint      not null,
    resource_id bigint      not null references resources (id),
    quantity    integer     not null check (quantity > 0),
    status      varchar(32) not null,
    expires_at  timestamptz not null,
    created_at  timestamptz not null default now(),
    updated_at  timestamptz not null default now()
);