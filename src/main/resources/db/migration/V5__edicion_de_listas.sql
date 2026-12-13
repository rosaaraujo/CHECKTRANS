update checklist_items
set code = 'AD-' || cast(id as varchar)
where code is null or trim(code) = '';

alter table checklist_items drop column observations;
