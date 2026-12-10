create table if not exists recurring_expense_month (
	id serial not null,
	primary key(id),
	recurring_expense_id int not null,
	reference_month date not null,
	status varchar(20) not null,
	transaction_id int,

	constraint fk_recurring_expense_month_recurring_expense_id
	foreign key(recurring_expense_id)
	references recurring_expense(id),

	constraint fk_recurring_expense_month_transaction_id
	foreign key(transaction_id)
	references transactions(id)
	on delete set null,

	constraint uk_recurring_expense_month
	unique(recurring_expense_id, reference_month),

	constraint ck_recurring_expense_month_status
	check (
		(status = 'GENERATED')
		or (status = 'SKIPPED' and transaction_id is null)
	)
);
