# NIBL

The NIBL stack: an XDCC pack index for the `#nibl` IRC channel. A website, an IRC
bot and a database, in one Git repository and one Docker Compose stack:

| Project | Directory | Service | Purpose |
|---|---|---|---|
| nibl.co.uk | `nibl.co.uk/` | `niblcouk` | Public website — Laravel 13 (PHP 8.5) on Apache, Tailwind + Vite frontend. |
| niblirc | `niblirc/` | `niblirc` | "niblirc" IRC bot for `#nibl`; collects XDCC pack listings into MySQL and handles DCC. Java 21 / Maven / PircBotX. |
| niblmysql | `niblmysql/` | `niblmysql` | Common MySQL 8 back end shared by the two apps above. |
| swag | `data/swag/` | `swag` | linuxserver/swag — Let's Encrypt TLS reverse proxy for `nibl.co.uk`. |

Supporting services in the same compose file: `meilisearch` (pack search index),
`niblscheduler` (keeps the index current), and `reverb` + `redis` (live updates on
the home page).

Everything is orchestrated by the single **`docker-compose.yml`** at the repo
root and configured by a single **`.env`** (copy `.env.example`).

## Requirements

- Docker with the Compose v2 plugin, on the deployment host.
- A single `.env` file at the repo root (see below).
- The external `my-bridge` network, created once per host.

## Quick start

```bash
# 1. Create the shared network (once per host)
docker network create -d bridge my-bridge

# 2. Create and populate .env from the template
cp .env.example .env
chmod 600 .env
# edit .env and fill in the real values (SQL_*, IRC_*, WEB_*, SWAG_*, MEILI_*, REVERB_*)

# 3. Build and start the whole stack
docker compose up -d --build
```

`docker compose up` starts everything in dependency order via `depends_on`:
`niblmysql` (waits healthy) → `niblirc` + `niblcouk` → `swag` (`meilisearch` starts independently on the same network).
The application DB user and schema are applied separately (which
`scripts/nibl.sh` automates both):
`niblmysql/bootstrap.sh` then
`docker compose run --rm niblcouk php artisan migrate --force`.
`bootstrap.sh` restores a database dump. Without a dump, create the user by hand:
see [`niblmysql/README.md`](niblmysql/README.md).

## Local development

```bash
bash scripts/start-dev.sh
```

starts the stack with the overlay `docker-compose.dev.yml`:

- The site is at `http://127.0.0.1:8080`, the WebSocket server at `http://127.0.0.1:8081`.
- The IRC bot and swag do **not** start. The bot connects to the live IRC network and
  swag requests real certificates. Start them on purpose with `--profile irc` or
  `--profile swag`.
- The overlay sets `APP_URL` and `REVERB_HOST` to the maintainer's own development
  address. Change them to yours.

## Configuration

All runtime configuration lives in the top-level `.env` (gitignored), templated
by **`.env.example`** — every variable is documented and grouped by subsystem:

- `SQL_*` — shared MySQL credentials and connection coordinates (database is `ooinuza`).
- `MYSQL_ROOT_PASSWORD`, `NIBLMYSQL_*` — MySQL container and host binding.
- `IRC_*` — niblirc identity, server, and DCC settings.
- `WEB_*` — nibl.co.uk Laravel app settings.
- `SWAG_*` — swag / Let's Encrypt reverse-proxy settings.
- `MEILI_*` — Meilisearch key and indexing settings.
- `REVERB_*` — WebSocket credentials and public address.

Compose interpolates these into each service; no `.env` is baked into any image
and there are no per-project `.env` files.

## Layout

```
NIBL/
├── .env               # secrets (gitignored — never committed)
├── .env.example       # documented template for .env
├── .gitignore         # single consolidated ignore file
├── docker-compose.yml # the whole stack
├── docker-compose.dev.yml # overlay for local development
├── nibl.co.uk/        # Laravel website (Dockerfile builds PHP + Node image)
├── niblirc/           # Java IRC bot (Dockerfile builds the fat jar)
├── niblmysql/         # MySQL bootstrap (backup restore + user provisioning), backup scripts
├── data/              # runtime host data (gitignored), one subdir per project
│   ├── niblmysql/     #   MySQL datadir
│   ├── nibl.co.uk/    #   Laravel var/ (cache, sessions, app data)
│   ├── niblirc/       #   bot lists
│   └── swag/          #   swag /config (committed proxy config + live certs)
├── logs/              # application logs (gitignored), one subdir per project
│   ├── niblmysql/     #   MySQL error log
│   ├── nibl.co.uk/    #   Laravel daily logs
│   ├── niblirc/       #   bot rolling log
│   └── swag/          #   nginx/php/fail2ban logs
└── scripts/           # nibl.sh (production management TUI), start-dev.sh
```

All runtime data and application logs live under the top-level `data/` and
`logs/` directories (relative to the repo root) and are gitignored, so the whole
stack is portable and self-contained. The exception is the two custom proxy
files in `data/swag/nginx/proxy-confs/`: they are committed so TLS routing is versioned.

## Deploying to production

```bash
bash scripts/nibl.sh
```

opens a small menu — pick **Deploy** (full pipeline), **Rebuild** (pull + build +
migrate/sync), **Logs** (`docker compose logs -f`) and others. For updates from a
schedule, `scripts/update.sh` takes the images that GitHub builds, tests them, and puts the old
version back if a check fails. See
[`scripts/README.md`](scripts/README.md) for the full procedure.

## Sub-projects

- [`nibl.co.uk/README.md`](nibl.co.uk/README.md) — website, JSON API, build & dev details.
- [`niblirc/README.md`](niblirc/README.md) — IRC bot and its tests.
- [`niblmysql/README.md`](niblmysql/README.md) — database, user, backups.
