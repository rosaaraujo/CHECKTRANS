create index idx_executions_start on checklist_executions (start_date_time);

create index idx_executions_checklist on checklist_executions (checklist_id);

create index idx_execution_phases_execution on checklist_execution_phases (execution_id);

create index idx_execution_headers_phase on checklist_execution_headers (execution_phase_id);

create index idx_execution_items_phase on checklist_execution_items (execution_phase_id);
