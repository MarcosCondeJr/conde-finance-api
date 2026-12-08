create table if not exists credit_card (
	id serial not null,
	primary key(id),
	user_id int not null,
	description varchar(200),
	account_id int not null,
	closing_day int not null,
	due_day int not null,
	active boolean not null default true,

	constraint fk_credit_card_user_id
	foreign key(user_id)
	references users(id),

	constraint fk_credit_card_account_id
	foreign key(account_id)
	references account(id),

	constraint ck_credit_card_closing_day
	check (closing_day between 1 and 28),

	constraint ck_credit_card_due_day
	check (due_day between 1 and 28)
);
