create table resources
(
    id         bigserial primary key,
    code       varchar(64)  not null unique,
    name       varchar(255) not null,
    type       varchar(32)  not null,
    status     varchar(32)  not null,
    start_time timestamptz  not null,
    created_at timestamptz  not null default now()
);