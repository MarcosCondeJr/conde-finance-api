create table if not exists invoice (
	id serial not null,
	primary key(id),
	credit_card_id int not null,
	reference_month date not null,
	closing_date date not null,
	due_date date not null,
	total decimal(18,2) not null default 0,
	paid_at timestamp,
	paid_account_id int,

	constraint fk_invoice_credit_card_id
	foreign key(credit_card_id)
	references credit_card(id),

	constraint fk_invoice_paid_account_id
	foreign key(paid_account_id)
	references account(id),

	constraint uk_invoice_credit_card_month
	unique(credit_card_id, reference_month),

	constraint ck_invoice_payment
	check ((paid_at is null) = (paid_account_id is null))
);
