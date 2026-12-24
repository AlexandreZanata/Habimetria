#!/bin/sh
# What the account service needs regularly, run on its machine by the timers next
# to this file. Contract: docs/03-architecture/account_deletion.md
#
#   care.sh backup    encrypted copy of the database; copies end before 30 days
#   care.sh deleted   list of deleted ids, which only grows, apart from the copies
#   care.sh unused    ends accounts nobody used for 24 months and old records
set -eu
umask 077

STATE=/var/lib/habimetria-account
COPIES=/var/backups/habimetria-account
kube() { k3s kubectl -n habimetria-account "$@"; }

case "${1:-}" in
backup)
    # First of all: a copy that fails now does not make the old ones last longer.
    find "$COPIES" -name '*.dump.cms*' -mmin +41760 -delete # 29 days
    # Only the owner's private key, which is not on this machine, opens a copy.
    out=$COPIES/$(date -u +%Y-%m-%dT%H%M%SZ).dump.cms
    trap 'rm -f "$out.part" "$COPIES/.dump"' EXIT
    kube exec db-0 -- pg_dump -U postgres -Fc habimetria >"$COPIES/.dump"
    test "$(head -c 5 "$COPIES/.dump")" = PGDMP
    openssl cms -encrypt -binary -aes-256-cbc -outform DER -in "$COPIES/.dump" -out "$out.part" "$STATE/backup.crt"
    mv "$out.part" "$out"
    ;;
deleted)
    # An older database must never shorten the list: see "Backups and restore" in
    # docs/04-backend/account_service.md.
    kube exec deploy/api -- /account-delete deleted >"$STATE/deleted.new"
    touch "$STATE/deleted.txt"
    sort -u "$STATE/deleted.new" "$STATE/deleted.txt" >"$STATE/deleted.all"
    # One cut line would make replay refuse the file on the day it is needed.
    if grep -qvE '^[0-9a-f-]{36} [0-9T:.-]+Z$' "$STATE/deleted.all"; then
        echo "the list came with a line that is not an id and an instant: the former one stays" >&2
        exit 1
    fi
    mv "$STATE/deleted.all" "$STATE/deleted.txt"
    rm "$STATE/deleted.new"
    ;;
unused)
    kube exec deploy/api -- /account-delete inactive -months 24
    ;;
*)
    sed -n '2,8p' "$0" >&2
    exit 2
    ;;
esac
