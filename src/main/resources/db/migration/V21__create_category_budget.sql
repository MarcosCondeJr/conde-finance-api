create table if not exists category_budget (
	id serial not null,
	primary key(id),
	category_id int not null,
	start_month date not null,
	amount decimal(18,2),

	constraint fk_category_budget_category_id
	foreign key(category_id)
	references category(id)
	on delete cascade,

	constraint uk_category_budget_category_month
	unique(category_id, start_month),

	constraint ck_category_budget_amount
	check (amount is null or amount >= 0),

	constraint ck_category_budget_start_month
	check (extract(day from start_month) = 1)
);
