alter table pdf_layouts add column version_number integer;

update pdf_layouts set version_number = (
    select max(v.version_number) from checklist_versions v where v.checklist_id = pdf_layouts.checklist_id
);
