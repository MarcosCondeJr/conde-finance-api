create table if not exists recurring_expense (
	id serial not null,
	primary key(id),
	user_id int not null,
	description varchar(200) not null,
	amount decimal(18,2) not null,
	category_id int not null,
	account_id int not null,
	due_day int not null,
	start_month date not null,
	end_month date,
	active boolean not null default true,

	constraint fk_recurring_expense_user_id
	foreign key(user_id)
	references users(id),

	constraint fk_recurring_expense_category_id
	foreign key(category_id)
	references category(id),

	constraint fk_recurring_expense_account_id
	foreign key(account_id)
	references account(id),

	constraint ck_recurring_expense_amount
	check (amount > 0),

	constraint ck_recurring_expense_due_day
	check (due_day between 1 and 28)
);
