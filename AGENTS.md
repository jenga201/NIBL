# AGENTS.md

Guidance for AI agents and new contributors. What each part is and how to run it is in
the README files; read the one for the part you change.

| Part | What it is | Read |
|---|---|---|
| whole stack | Docker Compose stack for nibl.co.uk | [README.md](README.md) |
| `nibl.co.uk/` | Laravel website and JSON API | [README](nibl.co.uk/README.md), [AGENTS](nibl.co.uk/AGENTS.md) |
| `niblirc/` | Java IRC bot | [README](niblirc/README.md), [AGENTS](niblirc/AGENTS.md) |
| `niblmysql/` | MySQL back end | [README](niblmysql/README.md), [AGENTS](niblmysql/AGENTS.md) |
| `scripts/` | production management and local development | [README](scripts/README.md) |

## Data flow

1. `niblirc` collects bots and packs from IRC and writes them to MySQL.
2. `niblscheduler` runs `meilisearch:sync` every minute and re-indexes the bots that changed.
3. `nibl.co.uk` reads pack pages and search from Meilisearch. MySQL is the system of record.
4. `swag` ends TLS and passes requests to the website.

## Rules

- Build, run and test in Docker only. Do not use PHP, Composer, Node, Java or Maven from the host.
- All secrets come from the one `.env` at the repo root. Never read, print or commit it.
  Document every new variable in `.env.example`, without a real value.
- Never put a password, key or token in a committed file, a config file or a README.
- Pass each service only the variables it needs. Keep root credentials out of the app containers.
- The database schema belongs to the Laravel migrations in `nibl.co.uk/database/migrations`.
- `main` is the production branch.
- Update the README of a part in the same change as its code.
- Keep these files free of anything that exists on one person's machine only.
