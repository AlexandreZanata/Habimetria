#!/bin/sh
# Puts the account service on the owner's machine and takes it away again. The
# machine is shared with other live services: this changes only the namespace
# habimetria-account and the files named habimetria-account. README.md explains.
# HOST is a name of ~/.ssh/config that comes in as root.
#
#   server.sh publish HOST   build the last commit, send it and start it
#   server.sh status HOST    what runs, the last care tasks and the copies
#   server.sh back HOST      return to the version before the current one
#   server.sh stop HOST      nobody reaches the API; the data and the care stay
#   server.sh start HOST     the way back after a stop
#
# publish needs GOOGLE_SIGN_IN_CLIENT_ID, and the first time BACKUP_CERT, the file
# of the public certificate that closes the copies. The proxy is separate: the
# site file of store/site.
set -eu
cd "$(dirname "$0")"

usage() { sed -n '2,15p' server.sh >&2; exit 2; }
[ $# -eq 2 ] || usage
case "$2" in
'' | -* | *[!A-Za-z0-9._-]*) echo "not an SSH name: $2" >&2; exit 2 ;;
esac
host=$2

remote() {
    ssh -o BatchMode=yes "$host" "set -eu; umask 077
        STATE=/var/lib/habimetria-account; COPIES=/var/backups/habimetria-account
        LIB=/usr/local/lib/habimetria-account
        # The address opens a moment after the pod says that it is ready.
        READY='curl -fsS -m 5 --retry 10 --retry-delay 1 --retry-connrefused http://127.0.0.1:30260/readyz'
        kube() { k3s kubectl -n habimetria-account \"\$@\"; }
        $1"
}

case "$1" in
publish)
    case "${GOOGLE_SIGN_IN_CLIENT_ID:-}" in
    *[!a-z0-9.-]* | '') echo "GOOGLE_SIGN_IN_CLIENT_ID is missing or wrong" >&2; exit 2 ;;
    *.apps.googleusercontent.com) ;;
    *) echo "GOOGLE_SIGN_IN_CLIENT_ID is not the id of a Google client" >&2; exit 2 ;;
    esac
    if [ -n "$(git status --porcelain -- . ../../backend)" ]; then
        echo "the server differs from the last commit: commit first" >&2
        exit 1
    fi
    image=docker.io/library/habimetria-account:$(git rev-parse --short=12 HEAD)

    # A machine that opens node ports to the world would open the API too.
    remote 'systemctl cat k3s | grep -q "nodeport-addresses=127.0.0.1/32" ||
        { echo "node ports of this machine are not limited to 127.0.0.1" >&2; exit 1; }
        install -d -m 0700 $STATE $COPIES; install -d -m 0755 $LIB
        install -d -m 0700 -o 70 -g 70 $STATE/postgres'
    if [ -n "${BACKUP_CERT:-}" ]; then
        openssl x509 -in "$BACKUP_CERT" | remote 'cat >$STATE/backup.crt'
    fi
    remote 'openssl x509 -in $STATE/backup.crt -noout -checkend 2592000 >/dev/null ||
        { echo "BACKUP_CERT is needed: no valid certificate for the copies" >&2; exit 1; }'

    docker build --quiet --tag "$image" ../../backend >/dev/null
    docker save "$image" | gzip -1 | remote 'gunzip | k3s ctr --namespace k8s.io images import -' >/dev/null

    # The passwords are made there once and never leave the machine.
    remote 'k3s kubectl create namespace habimetria-account --dry-run=client -o yaml | k3s kubectl apply -f - >/dev/null
        kube get secret db >/dev/null 2>&1 ||
            printf "superuser=%s\napi=%s\n" "$(openssl rand -hex 32)" "$(openssl rand -hex 32)" |
            kube create secret generic db --from-env-file=/dev/stdin >/dev/null'
    sed -e "s|@IMAGE@|$image|" -e "s|@CLIENT_ID@|$GOOGLE_SIGN_IN_CLIENT_ID|" service.yaml |
        remote 'k3s kubectl apply -f - >/dev/null'
    remote 'kube rollout status statefulset/db --timeout=120s; kube rollout status deployment/api --timeout=120s
        $READY; echo'

    tar --owner=0 --group=0 -cf - care.sh habimetria-account* | remote '
        tmp=$(mktemp -d); tar -xf - -C $tmp
        install -m 0755 $tmp/care.sh $LIB/care.sh
        install -m 0644 $tmp/habimetria-account* /etc/systemd/system/
        rm -r $tmp; systemctl daemon-reload
        systemctl enable --now --quiet habimetria-account-backup.timer habimetria-account-deleted.timer habimetria-account-unused.timer'
    echo "running $image"
    ;;
status)
    remote 'kube get pods -o wide; curl -sS -m 5 http://127.0.0.1:30260/readyz || echo "nobody reaches the API"; echo
        systemctl list-timers "habimetria-account-*" --no-pager
        systemctl --failed --no-pager --plain | grep habimetria-account || echo "no failed care task"
        echo "deleted accounts listed: $(cat $STATE/deleted.txt 2>/dev/null | wc -l)"
        ls -l $COPIES | tail -5'
    ;;
back)
    remote 'kube rollout undo deployment/api; kube rollout status deployment/api --timeout=120s
        $READY; echo'
    ;;
stop | start)
    # The pod stays, because the care and a replay run in it.
    case "$1" in stop) app=nobody ;; start) app=api ;; esac
    remote "kube patch service api --type merge -p '{\"spec\":{\"selector\":{\"app\":\"$app\"}}}'"
    ;;
*) usage ;;
esac
