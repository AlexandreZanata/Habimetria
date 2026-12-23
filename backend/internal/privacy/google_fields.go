package privacy

func googleFields() []Field {
	return []Field{
		{"users", "deleted_at", "temporal", "server instant of the deletion; the row then holds no name, e-mail or Google id", "identity"},
		{"account_google_identities", "google_sub", "direct-identifier", "recognize the Google Account that enters; removed with the account", "identity"},
		{"account_google_identities", "user_id", "identity-link", "bind a Google Account to its own User", "identity"},
		{"account_google_identities", "created_at", "temporal", "server instant of the first entry with Google", "identity"},
		{"account_google_identities", "last_seen_at", "temporal", "last entry or renewal, to end unused accounts", "identity"},
		{"account_google_uses", "nonce_digest", "capability-digest", "refuse the second use of a sign-in token; names no person", "operational"},
		{"account_google_uses", "expires_at", "temporal", "server deadline of the single-use check", "operational"},
		{"account_access_records", "occurred_at", "temporal", "server instant of an access, kept for the six months of the law", "operational-log"},
		{"account_access_records", "user_id", "identity-link", "attribute an access to a random User id", "operational-log"},
		{"account_access_records", "source", "network-address", "address of an access, kept for the six months of the law and shown to nobody in the panel", "operational-log"},
		{"account_access_records", "kind", "event-code", "entry, renewal, sign-out or deletion", "operational-log"},
	}
}
