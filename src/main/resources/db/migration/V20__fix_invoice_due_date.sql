update invoice i
set due_date = (case when c.due_day > c.closing_day
		then i.reference_month
		else (i.reference_month + interval '1 month')::date
	end) + (c.due_day - 1)
from credit_card c
where c.id = i.credit_card_id
	and i.paid_at is null;
