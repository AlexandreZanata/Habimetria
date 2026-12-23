-- Optional account with Google and its deletion. Existing Users are untouched:
-- no identity, access record or deletion is invented for them. To roll back,
-- stop offering the entry and keep this schema: deletions and audit facts stay.
ALTER TABLE users
  ADD COLUMN deleted_at TIMESTAMPTZ,
  -- Nothing personal survives, and no later change can make the row usable again.
  ADD CONSTRAINT account_deleted_identity CHECK (deleted_at IS NULL OR (
    NOT panel_active AND NOT panel_managed AND NOT panel_primary AND panel_role='user'
    AND panel_password IS NULL AND registration_started_at IS NULL AND email_verified_at IS NULL
    AND display_name='' AND email=('deleted-'||id::text||'@deleted.invalid')::citext));

-- Google compares sub as exact text, so it is never CITEXT.
CREATE TABLE account_google_identities (
  google_sub TEXT PRIMARY KEY CHECK (octet_length(google_sub) BETWEEN 1 AND 255),
  user_id UUID NOT NULL UNIQUE REFERENCES users(id),
  created_at TIMESTAMPTZ NOT NULL DEFAULT statement_timestamp(),
  last_seen_at TIMESTAMPTZ NOT NULL DEFAULT statement_timestamp()
);

-- Tokens already accepted, kept until none of them could be accepted again.
CREATE TABLE account_google_uses (
  nonce_digest BYTEA PRIMARY KEY CHECK (octet_length(nonce_digest)=32),
  expires_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX account_google_uses_expiry ON account_google_uses(expires_at);

-- Six months of access records, apart from the audit, which is immutable.
CREATE TABLE account_access_records (
  id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  occurred_at TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp(),
  user_id UUID NOT NULL REFERENCES users(id),
  source INET NOT NULL,
  kind TEXT NOT NULL CHECK (kind IN ('entry','renewal','sign_out','deletion'))
);
CREATE INDEX account_access_records_instant ON account_access_records(occurred_at);

ALTER TABLE panel_audit DROP CONSTRAINT panel_audit_known_event,
  ADD CONSTRAINT panel_audit_known_event CHECK (event IN (
    'account_created','account_updated','access_issued','permissions_updated',
    'signed_in','profile_updated','legacy_property_assigned','email_verified','password_reset',
    'account_deleted')) NOT VALID;
