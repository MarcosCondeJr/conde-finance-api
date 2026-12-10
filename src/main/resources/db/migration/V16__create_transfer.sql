create table if not exists transfer (
	id serial not null,
	primary key(id),
	user_id int not null,
	transfer_type varchar(30) not null,
	from_account_id int,
	to_account_id int,
	transfer_date date not null,
	amount decimal(18,2) not null,
	reason varchar(200),

	constraint fk_transfer_user_id
	foreign key(user_id)
	references users(id),

	constraint fk_transfer_from_account_id
	foreign key(from_account_id)
	references account(id),

	constraint fk_transfer_to_account_id
	foreign key(to_account_id)
	references account(id),

	constraint ck_transfer_amount
	check (amount > 0),

	constraint ck_transfer_shape
	check (
		(transfer_type = 'ACCOUNT_TO_SAVINGS' and from_account_id is not null and to_account_id = from_account_id)
		or (transfer_type = 'SAVINGS_TO_ACCOUNT' and from_account_id is not null and to_account_id = from_account_id)
		or (transfer_type = 'ACCOUNT_TO_ACCOUNT' and from_account_id is not null and to_account_id is not null
			and from_account_id <> to_account_id)
	)
);
