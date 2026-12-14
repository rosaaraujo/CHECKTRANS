ALTER TABLE checklist_template_items ADD COLUMN item_type_new VARCHAR(20);
UPDATE checklist_template_items SET item_type_new = item_type;
ALTER TABLE checklist_template_items DROP COLUMN item_type;
ALTER TABLE checklist_template_items RENAME COLUMN item_type_new TO item_type;
ALTER TABLE checklist_template_items ALTER COLUMN item_type SET NOT NULL;
ALTER TABLE checklist_template_items ADD CONSTRAINT checklist_template_items_item_type_check
    CHECK (item_type IN ('YES_NO_NA', 'TEXT', 'NUMBER', 'DATE', 'TIME', 'SELECT', 'SIGNATURE', 'PHOTO', 'DOCUMENT', 'GPS'));
