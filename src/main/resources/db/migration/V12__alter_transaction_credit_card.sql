alter table transactions
	add column credit_card_id int,
	add column invoice_id int;

alter table transactions
	alter column account_id drop not null;

alter table transactions
	add constraint fk_transactions_credit_card_id
	foreign key(credit_card_id)
	references credit_card(id);

alter table transactions
	add constraint fk_transactions_invoice_id
	foreign key(invoice_id)
	references invoice(id);

alter table transactions
	add constraint ck_transactions_origin
	check (
		(credit_card_id is null and account_id is not null)
		or (
			credit_card_id is not null
			and account_id is null
			and invoice_id is not null
			and payment_method = 'CREDIT'
			and transaction_type = 'EXPENSE'
		)
	);
