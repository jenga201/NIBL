#!/usr/bin/env bash
#
# update.sh — unattended update of the production stack, on the host itself.
#
#   bash /opt/NIBL/scripts/update.sh
#
# It dumps the database, takes the newest `main` and the newest images (GitHub builds the
# website and the bot, see .github/workflows/images.yml), migrates, restarts what changed
# and checks the site. Nothing is built on the host.
#
# A new website first starts next to the live one, as "nibl-next", and must pass the page checks.
# Then it serves the visitors while the live container is replaced. A new version of SWAG or MySQL
# still interrupts the site for a short time.
#
# When a step or a check fails:
#   before the first change of a container  ->  the live site was not touched
#   no new migration  ->  the old code and the old images come back
#   a new migration   ->  nothing is put back, because the old code may not fit the new
#                         tables, and a restore loses the data since the dump. A person decides.
#
# Exit code 0: updated, or already current. 1: failed, the last lines say what runs now.
# `nibl.sh rebuild` stays as the way to build and deploy by hand.
#
# Settings (environment): SITE_URL, BRANCH
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SITE_URL="${SITE_URL:-https://www.nibl.co.uk}"
BRANCH="${BRANCH:-main}"
STATE="$ROOT/data/update"
MEILI="$ROOT/data/meilisearch"
NEXT=nibl-next
PROXY_NET=my-bridge
SITE_HOST=$(sed -E 's#^https?://##; s#[:/].*##' <<< "$SITE_URL")
OLD_COMMIT="" OLD_MIGRATIONS=""

log() { echo "update: $*"; }

migrations() {
  docker exec niblmysql sh -c \
    'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --socket=/tmp/mysql.sock -N -e "SELECT COUNT(*) FROM ooinuza.migrations"'
}

names() { docker compose ps -a --format '{{.Name}}'; }
image_of() { docker inspect -f '{{.Image}}' "$1" 2>/dev/null; }

# Every container of the project runs and is healthy.
healthy() {
  local c state end=$((SECONDS + 300))
  for c in $(cut -d' ' -f1 "$STATE/before"); do
    while :; do
      state=$(docker inspect -f '{{.State.Status}} {{if .State.Health}}{{.State.Health.Status}}{{else}}healthy{{end}}' "$c" 2>/dev/null || echo missing)
      [ "$state" = "running healthy" ] && break
      [ $SECONDS -lt $end ] || { log "$c is $state"; return 1; }
      sleep 3
    done
  done
}

# pages CURL-ARGUMENTS... BASE: each address must give this text. curl runs in the SWAG container,
# which reaches the site and the website containers from every place this script runs in.
pages() {
  local path want body base="${*: -1}"
  while read -r path want; do
    for _ in 1 2 3 4 5 6 7 8; do
      body=$(docker exec swag curl -fsS -m 20 "${@:1:$#-1}" "$base$path" 2>/dev/null </dev/null || true)
      grep -qF -- "$want" <<< "$body" && continue 2
      sleep 5
    done
    log "$path does not give the right answer ($base)"
    return 1
  done <<'CHECKS'
/ </title>
/api/bots "name"
/api/latest "name"
/api/search?query=subsplease&size=1 "name"
CHECKS
}

# The site as a visitor gets it, through SWAG.
site() { pages --resolve "$SITE_HOST:443:127.0.0.1" --resolve "$SITE_HOST:80:127.0.0.1" "$SITE_URL"; }

# One website container, without SWAG in between.
container_pages() {
  local ip
  ip=$(docker inspect -f "{{(index .NetworkSettings.Networks \"$PROXY_NET\").IPAddress}}" "$1") || return 1
  pages -H "Host: $SITE_HOST" -H "X-Forwarded-Proto: https" "http://$ip"
}

# SWAG keeps the address of the website for 30 seconds. A reload makes it ask again.
reload_proxy() { docker exec swag nginx -s reload 2>/dev/null; }

website_changes() {
  local new
  new=$(docker compose config --hash niblcouk | cut -d' ' -f2)
  [ "$(docker inspect -f '{{index .Config.Labels "com.docker.compose.config-hash"}}' niblcouk)" != "$new" ] ||
    [ "$(docker image inspect -f '{{.Id}}' "$(docker inspect -f '{{.Config.Image}}' niblcouk)")" != "$(image_of niblcouk)" ]
}

# The new website next to the live one. It has files of its own, and shares only the sessions.
test_next() {
  log "testing the new website next to the live one"
  cat > "$STATE/next.yml" <<YML
services:
  niblcouk:
    volumes: !override
      - /var/www/html/var
      - $ROOT/data/nibl.co.uk/framework/sessions:/var/www/html/var/framework/sessions
YML
  COMPOSE_FILE="${COMPOSE_FILE:-docker-compose.yml}:$STATE/next.yml" \
    docker compose run -d --no-deps --name "$NEXT" niblcouk >/dev/null || return 1
  container_pages "$NEXT" || { docker logs --tail 30 "$NEXT" 2>&1 || true; return 1; }
  log "the new website is good"
}

# Visitors go to nibl-next.
next_takes_over() {
  docker network disconnect "$PROXY_NET" "$NEXT"
  docker network connect --alias niblcouk "$PROXY_NET" "$NEXT"
  docker network disconnect "$PROXY_NET" niblcouk
  reload_proxy
}

# Visitors go back to niblcouk.
next_leaves() {
  docker inspect "$NEXT" >/dev/null 2>&1 || return 0
  container_pages niblcouk || return 1
  docker network disconnect "$PROXY_NET" "$NEXT" || return 1
  reload_proxy || return 1
  docker rm -fv "$NEXT" >/dev/null
}

# The index of a new Meilisearch cannot go back to an older version, so keep a copy of the old one.
save_search_index() {
  local new
  new=$(docker compose config --images meilisearch | head -n 1)
  [ "$(docker image inspect -f '{{.Id}}' "$new")" != "$(image_of niblmeili)" ] || return 0
  log "new Meilisearch: saving the index"
  touch "$STATE/touched"
  docker stop niblmeili >/dev/null
  rm -rf -- "$MEILI.previous"
  cp -a -- "$MEILI" "$MEILI.previous"
  touch "$STATE/meili-saved"
}

update() {
  local before tested=
  git fetch -q origin "$BRANCH"
  git reset -q --hard FETCH_HEAD
  log "code: $(git log -1 --format='%h %s')"
  docker compose pull -q
  website_changes || tested=not-needed
  # The new website migrates at its start, so with a new migration the test waits for the step below.
  if [ -z "$tested" ] && docker compose run -T --rm --no-deps niblcouk php artisan migrate:status --pending=1 >/dev/null; then
    tested=yes
  fi
  [ "$tested" != yes ] || test_next
  save_search_index
  touch "$STATE/touched"
  docker compose up -d --no-build niblmysql meilisearch
  before=$SECONDS
  until [ "$(docker inspect -f '{{.State.Health.Status}}' niblmysql)" = healthy ]; do
    [ $((SECONDS - before)) -lt 180 ] || { log "niblmysql is not healthy"; return 1; }
    sleep 3
  done
  bash niblmysql/bootstrap.sh
  docker compose run -T --rm --no-deps niblcouk php artisan migrate --force
  [ -n "$tested" ] || { test_next; tested=yes; }
  [ "$tested" != yes ] || next_takes_over
  # SWAG last, so that its short break is the only one.
  # shellcheck disable=SC2046
  docker compose up -d --no-build $(docker compose config --services | grep -vx swag)
  healthy
  next_leaves
  docker compose up -d --no-build --remove-orphans
  healthy
  docker compose run -T --rm --no-deps niblcouk php artisan meilisearch:sync
  site
}

# The old code, and the old images under their old names.
old_files() {
  local c service id ref
  git reset -q --hard "$OLD_COMMIT"
  while read -r c service id ref; do docker tag "$id" "$ref"; done < "$STATE/before"
}

# A website container that was not replaced can still be off the network of the proxy.
rejoin() { docker network connect --alias niblcouk "$PROXY_NET" niblcouk 2>/dev/null || true; }

put_back() {
  if [ -e "$STATE/meili-saved" ]; then
    docker stop niblmeili >/dev/null 2>&1 || true
    rm -rf -- "$MEILI.failed"
    mv -- "$MEILI" "$MEILI.failed"
    mv -- "$MEILI.previous" "$MEILI"
  fi
  docker compose up -d --no-build --remove-orphans
  rejoin
  healthy && next_leaves && site
}

main() {
  local c service id ref rc=0 now
  cd "$ROOT"
  mkdir -p "$STATE"
  exec 9> "$STATE/lock"
  flock -n 9 || { log "another update runs"; exit 1; }
  docker rm -fv "$NEXT" >/dev/null 2>&1 || true
  trap 'rejoin; docker rm -fv "$NEXT" >/dev/null 2>&1 || true' EXIT

  # 1. Remember what runs, and keep its images when a cleanup removes unused ones.
  OLD_COMMIT=$(git rev-parse HEAD)
  rm -f "$STATE/meili-saved" "$STATE/touched"
  : > "$STATE/before"
  for c in $(names); do
    service=$(docker inspect -f '{{index .Config.Labels "com.docker.compose.service"}}' "$c")
    id=$(image_of "$c")
    docker tag "$id" "nibl-previous/$service:latest" || { log "the image of $c is gone, nothing changed"; exit 1; }
    echo "$c $service $id $(docker inspect -f '{{.Config.Image}}' "$c")" >> "$STATE/before"
  done
  [ -s "$STATE/before" ] || { log "the stack does not run, nothing changed"; exit 1; }
  # "|| exit" and not only errexit: no change without these two.
  OLD_MIGRATIONS=$(migrations) || { log "the database does not answer, nothing changed"; exit 1; }
  bash niblmysql/backup.sh -f dump || { log "the database dump failed, nothing changed"; exit 1; }

  # 2. Update in a shell of its own: errexit does not work inside a condition.
  set +e
  ( set -e; update )
  rc=$?
  set -e
  if [ $rc = 0 ]; then
    while read -r c service id ref; do
      now=$(image_of "$c")
      [ "$now" = "$id" ] || log "UPDATED $service"
    done < "$STATE/before"
    log "OK"
    exit 0
  fi

  # 3. Way back.
  log "the update failed"
  now=$(migrations 2>/dev/null || echo unknown)
  if [ "$now" != "$OLD_MIGRATIONS" ]; then
    log "NEW MIGRATION: $OLD_MIGRATIONS before, $now now. Nothing is put back. Dump: $(cd niblmysql/backup && ls -1t all-databases-*.sql.gz | head -n 1)"
    exit 1
  fi
  old_files
  if [ ! -e "$STATE/touched" ]; then log "NOT TOUCHED: the new version failed its test, the live site kept running"; exit 1; fi
  if put_back; then log "PUT BACK: the old version runs again"; else log "BROKEN: the old version does not work either"; fi
  exit 1
}

# One block, read completely before it runs: the update replaces this file.
main "$@"; exit
