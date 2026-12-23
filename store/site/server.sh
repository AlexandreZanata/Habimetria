#!/bin/sh
# Puts the public pages on the owner's server and takes them away again. The
# server is shared with other live sites: this changes only what is Habimetria's.
# HOST is a name of ~/.ssh/config that comes in as root.
#
#   server.sh publish HOST   build the pages and put them there as a new release
#   server.sh enable HOST    the site file of Caddy and its import line; an
#                            invalid configuration is undone and never loaded
#   server.sh back HOST      show the release before the current one
#   server.sh disable HOST   remove the import line; the files stay
#
# It installs and deletes nothing there, and does not touch Cloudflare.
set -eu

NAME=habimetria.comerc.app.br
ROOT=/srv/habimetria
SITE=/etc/caddy/habimetria.caddy
CADDYFILE=/etc/caddy/Caddyfile
cd "$(dirname "$0")"

if [ $# -ne 2 ]; then
    sed -n '2,13p' "$0" >&2
    exit 2
fi
case "$2" in
'' | -* | *[!A-Za-z0-9._-]*) echo "not an SSH name: $2" >&2; exit 2 ;;
esac
host=$2

remote() {
    ssh -o BatchMode=yes "$host" "NAME=$NAME ROOT=$ROOT SITE=$SITE CADDYFILE=$CADDYFILE; set -eu; $1"
}

# Loads the edited Caddyfile, or puts back what was there.
LOAD='
load() {
    if caddy validate --config "$CADDYFILE" --adapter caddyfile >/dev/null 2>&1 && systemctl reload caddy; then
        return 0
    fi
    cp -p "$CADDYFILE.before-habimetria" "$CADDYFILE"
    if [ -f "$SITE.before" ]; then cp -p "$SITE.before" "$SITE"; fi
    echo "Caddy refused the configuration: the former one is back" >&2
    exit 1
}'

case "$1" in
publish)
    if ! git diff --quiet HEAD -- . ../pt-BR || [ -n "$(git ls-files --others --exclude-standard . ../pt-BR)" ]; then
        echo "the pages differ from the last commit: commit first" >&2
        exit 1
    fi
    python3 build.py --publish
    release=$(date -u +%Y-%m-%d-%H%M%S)-$(git rev-parse --short HEAD)
    tar -C build/publicar --owner=0 --group=0 -cf - . |
        remote "mkdir -p \$ROOT/releases/$release && tar -xf - -C \$ROOT/releases/$release"
    remote "cd \$ROOT; test -f releases/$release/index.html; chmod -R u=rwX,go=rX releases/$release
        ln -sfn releases/$release current.new; mv -T current.new current; echo \"current: $release\""
    ;;
enable)
    remote 'test -f $ROOT/current/index.html || { echo "publish first" >&2; exit 1; }
        getent hosts $NAME >/dev/null || { echo "$NAME has no DNS record yet" >&2; exit 1; }'
    remote 'cat >$SITE.new' <habimetria.caddy
    remote "$LOAD"'
        cp -p $CADDYFILE $CADDYFILE.before-habimetria
        rm -f $SITE.before
        if [ -f $SITE ]; then cp -p $SITE $SITE.before; fi
        chmod 0644 $SITE.new; mv $SITE.new $SITE
        grep -qxF "import $SITE" $CADDYFILE ||
            printf "\n# habimetria: public pages of the app; removable as one line.\nimport %s\n" $SITE >>$CADDYFILE
        load; echo "Caddy serves $NAME"'
    ;;
back)
    remote 'cd $ROOT; now=$(basename "$(readlink current)")
        old=$(ls releases | sort | awk -v now="$now" "\$0 == now { print last } { last = \$0 }")
        test -n "$old" || { echo "there is no release before $now" >&2; exit 1; }
        ln -sfn releases/$old current.new; mv -T current.new current; echo "current: $old"'
    ;;
disable)
    remote "$LOAD"'
        grep -qxF "import $SITE" $CADDYFILE || { echo "it is not enabled" >&2; exit 1; }
        cp -p $CADDYFILE $CADDYFILE.before-habimetria; rm -f $SITE.before
        grep -vxF "import $SITE" $CADDYFILE.before-habimetria |
            grep -vF "# habimetria: public pages of the app" >$CADDYFILE.new
        cat $CADDYFILE.new >$CADDYFILE; rm $CADDYFILE.new
        load; echo "Caddy no longer serves $NAME"'
    ;;
*)
    sed -n '2,13p' "$0" >&2
    exit 2
    ;;
esac
