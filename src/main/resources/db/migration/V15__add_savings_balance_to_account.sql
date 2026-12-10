alter table account
	add column savings_balance decimal(18,2) not null default 0;

alter table account
	add constraint ck_account_savings_balance
	check (savings_balance >= 0);
