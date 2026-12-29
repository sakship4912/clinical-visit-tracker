-- The app has no way to edit entries. This also stops edits made directly in the database,
-- except by someone with the rights to remove the trigger.
create function reject_audit_change() returns trigger language plpgsql as $$
begin
    raise exception 'audit_entry is append-only';
end;
$$;

create trigger audit_entry_append_only
    before update or delete or truncate on audit_entry
    for each statement execute function reject_audit_change();
