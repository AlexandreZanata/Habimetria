-- pg_restore loads rows with an empty search_path. The CHECK of panel_audit then
-- did not find the function it calls, so no copy with an audit row came back
-- whole. No row or rule changes; going back would only break the copies again.
ALTER FUNCTION panel_audit_permissions_valid(TEXT, TEXT[]) SET search_path = pg_catalog, public, pg_temp;
