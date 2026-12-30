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
# When a step or a check fails:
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

# The site, through the proxy of this host. Each address must give this text.
site() {
  local host path want body
  host=$(sed -E 's#^https?://##; s#[:/].*##' <<< "$SITE_URL")
  while read -r path want; do
    for _ in 1 2 3 4 5 6; do
      body=$(curl -fsS -m 20 --resolve "$host:443:127.0.0.1" --resolve "$host:80:127.0.0.1" "$SITE_URL$path" 2>/dev/null || true)
      grep -qF -- "$want" <<< "$body" && continue 2
      sleep 5
    done
    log "$path does not give the right answer"
    return 1
  done <<'CHECKS'
/ </title>
/api/bots "name"
/api/latest "name"
/api/search?query=subsplease&size=1 "name"
CHECKS
}

# The index of a new Meilisearch cannot go back to an older version, so keep a copy of the old one.
save_search_index() {
  local new
  new=$(docker compose config --images meilisearch | head -n 1)
  [ "$(docker image inspect -f '{{.Id}}' "$new")" != "$(image_of niblmeili)" ] || return 0
  log "new Meilisearch: saving the index"
  docker stop niblmeili >/dev/null
  rm -rf -- "$MEILI.previous"
  cp -a -- "$MEILI" "$MEILI.previous"
  touch "$STATE/meili-saved"
}

update() {
  local before
  git fetch -q origin "$BRANCH"
  git reset -q --hard FETCH_HEAD
  log "code: $(git log -1 --format='%h %s')"
  docker compose pull -q
  save_search_index
  docker compose up -d --no-build niblmysql
  before=$SECONDS
  until [ "$(docker inspect -f '{{.State.Health.Status}}' niblmysql)" = healthy ]; do
    [ $((SECONDS - before)) -lt 180 ] || { log "niblmysql is not healthy"; return 1; }
    sleep 3
  done
  bash niblmysql/bootstrap.sh
  docker compose run -T --rm --no-deps niblcouk php artisan migrate --force
  docker compose up -d --no-build --remove-orphans
  healthy
  docker compose run -T --rm --no-deps niblcouk php artisan meilisearch:sync
  site
}

put_back() {
  local c service id file="$STATE/previous.yml"
  git reset -q --hard "$OLD_COMMIT"
  echo "services:" > "$file"
  while read -r c service id; do
    printf '  %s:\n    image: "%s"\n    pull_policy: never\n' "$service" "$id" >> "$file"
  done < "$STATE/before"
  if [ -e "$STATE/meili-saved" ]; then
    docker stop niblmeili >/dev/null 2>&1 || true
    rm -rf -- "$MEILI.failed"
    mv -- "$MEILI" "$MEILI.failed"
    mv -- "$MEILI.previous" "$MEILI"
  fi
  # The files of the project (docker-compose.yml, or COMPOSE_FILE), plus the old images on top.
  COMPOSE_FILE="${COMPOSE_FILE:-docker-compose.yml}:$file" docker compose up -d --no-build --remove-orphans
  healthy && site
}

main() {
  local c service id rc=0 now
  cd "$ROOT"
  mkdir -p "$STATE"
  exec 9> "$STATE/lock"
  flock -n 9 || { log "another update runs"; exit 1; }

  # 1. Remember what runs, and keep its images when a cleanup removes unused ones.
  OLD_COMMIT=$(git rev-parse HEAD)
  rm -f "$STATE/meili-saved"
  : > "$STATE/before"
  for c in $(names); do
    service=$(docker inspect -f '{{index .Config.Labels "com.docker.compose.service"}}' "$c")
    id=$(image_of "$c")
    docker tag "$id" "nibl-previous/$service:latest" || { log "the image of $c is gone, nothing changed"; exit 1; }
    echo "$c $service $id" >> "$STATE/before"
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
    while read -r c service id; do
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
  if put_back; then log "PUT BACK: the old version runs again"; else log "BROKEN: the old version does not work either"; fi
  exit 1
}

# One block, read completely before it runs: the update replaces this file.
main "$@"; exit
