create table inventory
(
    resource_id        bigint primary key references resources (id),
    total_quantity     integer     not null check (total_quantity >= 0),
    reserved_quantity  integer     not null default 0 check (reserved_quantity >= 0),
    confirmed_quantity integer     not null default 0 check (confirmed_quantity >= 0),
    version            bigint      not null default 0,
    created_at         timestamptz not null default now(),
    updated_at         timestamptz not null default now(),
    check (reserved_quantity + confirmed_quantity <= total_quantity)
);