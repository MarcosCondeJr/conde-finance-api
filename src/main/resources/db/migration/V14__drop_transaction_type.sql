-- Aborta se algum lançamento tiver tipo diferente da categoria. Assim a coluna só sai com dados consistentes.
do $$
begin
	if exists (
		select 1
		from transactions t
		join category c on c.id = t.category_id
		where t.transaction_type <> c.category_type
	) then
		raise exception 'Existe lançamento com tipo diferente da categoria. Corrija antes de remover transaction_type';
	end if;
end $$;

alter table transactions
	drop constraint ck_transactions_origin;

alter table transactions
	add constraint ck_transactions_origin
	check (
		(credit_card_id is null and account_id is not null)
		or (
			credit_card_id is not null
			and account_id is null
			and invoice_id is not null
			and payment_method = 'CREDIT'
		)
	);

alter table transactions
	drop column transaction_type;
