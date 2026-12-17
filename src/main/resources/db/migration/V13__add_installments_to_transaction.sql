alter table transactions
	add column installment_group_id varchar(36),
	add column installment_number int,
	add column installment_count int;

-- Parcelas ficam sempre juntas: ou todas as colunas são nulas (compra à vista), ou todas estão preenchidas.
alter table transactions
	add constraint ck_transactions_installment
	check (
		(installment_group_id is null and installment_number is null and installment_count is null)
		or (
			installment_group_id is not null
			and installment_count >= 2
			and installment_number between 1 and installment_count
			and credit_card_id is not null
		)
	);
