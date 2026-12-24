package postgres

import (
	"context"
	"fmt"
)

// ExportAccount writes as JSON everything the account service holds of one User,
// also what the app does not show: phones where the person left, access records
// and audit facts. Secrets are digests that say nothing, so they stay out.
func (s *AccountStore) ExportAccount(ctx context.Context, user string) (string, error) {
	var data string
	err := s.pool.QueryRow(ctx, `SELECT jsonb_pretty(jsonb_build_object(
		'account',jsonb_build_object('id',u.id,'name',u.display_name,'email',u.email::text,'created_at',u.created_at,
			'active',u.panel_active,'deleted_at',u.deleted_at),
		'google',(SELECT jsonb_build_object('identifier',google_sub,'first_entry_at',created_at,'last_use_at',last_seen_at)
			FROM account_google_identities WHERE user_id=u.id),
		'phones',(SELECT COALESCE(jsonb_agg(jsonb_build_object('installation',device_id,'platform',platform,'model',label,
			'entered_at',created_at,'last_used_at',last_used_at,'expires_at',expires_at,'ended_at',revoked_at) ORDER BY created_at),'[]')
			FROM account_device_sessions WHERE user_id=u.id),
		'access_records',(SELECT COALESCE(jsonb_agg(jsonb_build_object('at',occurred_at,'address',host(source),'kind',kind) ORDER BY id),'[]')
			FROM account_access_records WHERE user_id=u.id),
		'audit',(SELECT COALESCE(jsonb_agg(jsonb_build_object('at',occurred_at,'event',event) ORDER BY id),'[]')
			FROM panel_audit WHERE actor_id=u.id OR subject_id=u.id)))
		FROM users u WHERE u.id=$1`, user).Scan(&data)
	if err = panelMissing(err); err != nil {
		return "", fmt.Errorf("export account: %w", err)
	}
	return data, nil
}
