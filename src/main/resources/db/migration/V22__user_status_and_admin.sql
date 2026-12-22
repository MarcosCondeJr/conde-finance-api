-- Cadastro com aprovação: status substitui active, admin e data de criação
do $$
begin
    if exists (select 1 from users group by login having count(*) > 1) then
        raise exception 'V22: existem logins repetidos em users. Corrija antes de aplicar.';
    end if;

    if exists (select 1 from users group by lower(email) having count(*) > 1) then
        raise exception 'V22: existem e-mails repetidos em users. Corrija antes de aplicar.';
    end if;
end $$;

alter table users add column status varchar(20);

update users set status = case when coalesce(active, true) then 'ACTIVE' else 'BLOCKED' end;

alter table users
    alter column status set not null,
    add constraint ck_users_status check (status in ('PENDING', 'ACTIVE', 'REJECTED', 'BLOCKED')),
    drop column active,
    add column admin boolean not null default false,
    add column created_at timestamp not null default now();

create unique index ux_users_login on users (login);
create unique index ux_users_email on users (lower(email));
