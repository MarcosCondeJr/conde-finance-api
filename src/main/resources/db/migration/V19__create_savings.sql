-- Caixinhas passam a ter nome e saldo próprio. Dados antigos sem caixinha precisam ser limpos antes.
do $$
begin
	if exists (select 1 from account where savings_balance <> 0)
		or exists (select 1 from transfer where transfer_type in ('ACCOUNT_TO_SAVINGS', 'SAVINGS_TO_ACCOUNT')) then
		raise exception 'Existem saldo ou transferências de caixinha sem caixinha definida. Limpe esses dados antes de aplicar a V19';
	end if;
end $$;

create table if not exists savings (
	id serial not null,
	primary key(id),
	account_id int not null,
	name varchar(100) not null,
	balance decimal(18,2) not null default 0,
	active boolean not null default true,

	constraint fk_savings_account_id
	foreign key(account_id)
	references account(id),

	constraint uk_savings_account_name
	unique(account_id, name),

	constraint ck_savings_balance
	check (balance >= 0)
);

alter table account
	drop constraint ck_account_savings_balance;

alter table account
	drop column savings_balance;

alter table transfer
	add column from_savings_id int,
	add column to_savings_id int;

alter table transfer
	add constraint fk_transfer_from_savings_id
	foreign key(from_savings_id)
	references savings(id);

alter table transfer
	add constraint fk_transfer_to_savings_id
	foreign key(to_savings_id)
	references savings(id);

alter table transfer
	drop constraint ck_transfer_shape;

alter table transfer
	add constraint ck_transfer_shape
	check (
		(transfer_type = 'ACCOUNT_TO_SAVINGS'
			and from_account_id is not null and to_account_id = from_account_id
			and from_savings_id is null and to_savings_id is not null)
		or (transfer_type = 'SAVINGS_TO_ACCOUNT'
			and from_account_id is not null and to_account_id = from_account_id
			and from_savings_id is not null and to_savings_id is null)
		or (transfer_type = 'SAVINGS_TO_SAVINGS'
			and from_account_id is not null and to_account_id = from_account_id
			and from_savings_id is not null and to_savings_id is not null
			and from_savings_id <> to_savings_id)
		or (transfer_type = 'ACCOUNT_TO_ACCOUNT'
			and from_account_id is not null and to_account_id is not null
			and from_account_id <> to_account_id
			and from_savings_id is null and to_savings_id is null)
	);
