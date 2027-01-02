# nibl.co.uk

The nibl.co.uk website: Laravel 13 (PHP 8.5) on Apache, with Blade templates and a Tailwind CSS 4 + Vite frontend pipeline. Everything builds and runs in Docker — no host PHP, Composer, or Node required.

## Requirements

* Docker with the compose plugin
* The top-level `NIBL/.env` (copied from `NIBL/.env.example`) — see that file for the `WEB_*` and shared `SQL_*` variables this project uses
* The `niblmysql` stack running (start it first — the site reads bots/packs from the `ooinuza` database)

## Build & run

There is no per-project compose file — the `niblcouk` service is defined in the
top-level `NIBL/docker-compose.yml`. Run from the repo root:

```
docker compose up -d --build
```

Runs the `niblcouk` container (Apache, port 80 inside Docker) on the external `my-bridge` network. In production only the swag proxy reaches it. For local development use `scripts/start-dev.sh` in the repo root, which publishes the site at `http://127.0.0.1:8080`. The container has runtime data in `data/nibl.co.uk/` mounted at `/var/www/html/var` and daily logs in `logs/nibl.co.uk/` mounted at `/var/www/html/var/logs`. Laravel's storage path is `var/`.

The Dockerfile is the only build pipeline:

* **Node stage** — `npm ci` then `npm run build` compiles `resources/css` + `resources/js` (Tailwind 4 via `@tailwindcss/vite`) into `public/build/` with a Vite manifest. Built assets are **not** committed; they exist only inside the image.
* **PHP stage** — `composer install --no-dev -a` installs dependencies with an optimized, authoritative autoloader and runs `artisan package:discover`.

On every container start, `etc/docker/start-apache` creates the `var/framework/*` + `var/logs` directories, clears compiled views from previous images (OPcache runs with `validate_timestamps=0`), runs `artisan config:cache` and `artisan view:cache`, applies pending migrations (`artisan migrate --force`), and chowns everything to `www-data` (the host mount may be root-owned).

Two more services use the same image: `niblscheduler` runs the scheduler (`artisan schedule:work`) and the queue workers that keep Meilisearch current, and `reverb` is the WebSocket server.

## Configuration

All runtime configuration is injected as environment variables by the top-level `NIBL/docker-compose.yml` (the image contains no `.env` file); values come from the shared `NIBL/.env` (templated by `NIBL/.env.example`):

* `WEB_APP_KEY` (**required**) — Laravel application key, e.g. `base64:<openssl rand -base64 32 output>`.
* `SQL_USER` / `SQL_PASSWORD` (**required**) — mapped to `DB_USERNAME`/`DB_PASSWORD`; DB host/database default to `SQL_HOST`/`SQL_DATABASE` (`niblmysql`/`ooinuza`).
* Optional: `WEB_APP_URL`, `WEB_DATA_CACHE` (`apcu` or `array`), `WEB_LOG_LEVEL` (default `info`).

App-specific settings live in `config/nibl.php` and `config/meili.php`; sessions use the `file` driver with the legacy `nibl-web` cookie name.

## JSON API

The site serves the NIBL bot/pack API directly from the `ooinuza` database — it replaces the old `api.nibl.co.uk` service. Routes live in `routes/api.php` (mounted under the `/api` prefix). Pack listing and search endpoints return `{"data": [...]}` plus `meta` of the form `{"total", "per_page", "next", "prev"}` — **cursor pagination**, not page numbers. Lists page by keyset. A typo-tolerant search puts the best matches first and sorts only within equally good ones, so its cursor holds an offset.

Pack listings and search (`/api/packs/{botId}/page`, `/api/search/page`, `/api/search/{botId}/page`) are served from **Meilisearch** (`App\Infrastructure\Service\PackSearch`); MySQL remains the system of record and the `meilisearch:sync` worker (minute scheduler) re-indexes active bots only. Offline and `informative = 1` bots are excluded everywhere (`Bot::scopeActive()`); `/api/bots`, `/api/packs/{botId}` and the unpaginated searches read SQL.

| Route | Purpose |
|---|---|
| `GET /api/bots` | All active bots that have packs (with pack counts) |
| `GET /api/bots/{botId}` | A single bot |
| `GET /api/packs/{botId}` | All packs of a bot |
| `GET /api/packs/{botId}/page` | Keyset-paged bot packs (`cursor`, `size`, `sort`, `direction`, `episode_number`) |
| `GET /api/latest` | Latest packs, newest first (`size`, default 50) |
| `GET /api/search` | Search all packs — unpaginated (`query` required) |
| `GET /api/search/page` | Cursor-paged search (`query`, `cursor`, `size`, `sort`, `direction`) |
| `GET /api/search/{botId}` | Search within one bot — unpaginated |
| `GET /api/search/{botId}/page` | Cursor-paged search within one bot |

`sort` accepts `name`, `number`, `size`, `sizekbits`, `episode_number`, `last_modified`, `bot_id` and `id`; `direction` accepts `asc`/`desc`. To page, pass the opaque `cursor` from `meta.next`/`meta.prev` back as `cursor`; omit it for the first page and pass `cursor=last` for the final page (`size` default 50, max 1000). Search is tokenized and typo-tolerant (Meilisearch); `meta.total` counts the whole list, the same on every page; for a search it is an estimate.

## Updating dependencies

After changing `composer.json` or `package.json`, regenerate the lock files with:

```
scripts/update-locks.sh
```

It runs `composer update` and `npm install --package-lock-only` in throw-away Docker containers (no host toolchain), then rebuild with `docker compose build`.

## Two looks, with and without JavaScript

| Name | Meaning |
|---|---|
| nibl main | the modern site |
| nibl alt | the old look (cookie `nibl_view=legacy`, views in `resources/views/legacy/`) |

Every modern page has two files: `name.blade.php` and `name_no_js.blade.php`. A controller picks one with `$this->jsView('name', $data)`. The repeated markup is on purpose: two simple files instead of one file with conditions. The old look has no such pairs.

## Screen sizes and browsers

| Topic | Rule |
|---|---|
| Pack lists | Below 1024 pixels each pack is a card, above it a table row. The CSS for this is one block at the end of `resources/css/app.css`. It needs the `pack-*` classes on the cells, in Blade and in React |
| Filenames | They wrap. Never cut them: a touch screen shows no tooltip |
| Phone menu | Shown below 1024 pixels. Its logo goes to the home page. Only the desktop logo switches to the old look |
| Oldest browsers | Chrome 100, Firefox 100, Safari 15.4, set in `vite.config.js`. Lightning CSS writes fallbacks for the colors of Tailwind 4 |
| Scripts | `app.js` is on every page (menu, theme), `home.js` on the home page (live updates), `packlist.tsx` on search and bot pages |
| Cache | Files in `/build/assets/` are kept for one year. Their names change with every build |

## Live updates on the home page

The sync job runs every minute. When packs changed, it sends `PacksUpdated` through Reverb, and the table "Latest releases" loads again.

| Trap | Detail |
|---|---|
| The browser is connected, but the table never changes | An event with `broadcastAs()` needs a dot in the listener: `echo:packs,.PacksUpdated`. Without the dot nothing matches, and there is no error |
| Two addresses for Reverb | `REVERB_HOST`, `_PORT`, `_SCHEME` are for the browser. `REVERB_PUBLISH_*` are for the app inside Docker (`reverb:8080`) |
| `Laravel Echo cannot be found` on a page without JavaScript | Livewire adds its script to every page that shows a Livewire component. Such pages must include plain Blade instead |
| The newest row is hidden | A `sticky` table header inside `overflow-x-auto` covers the first row |
| Cache headers contradict each other | Livewire pages need `no-store`. `SetHttpCacheHeaders` leaves them alone |

## Tests

The image cannot run the PHP tests: it has no development packages and no SQLite. Use a throwaway container on a copy. Run from the repo root:

```bash
T=$(mktemp -d); git archive HEAD nibl.co.uk | tar x -C "$T"
docker run --rm -e APP_ENV=testing -e APP_KEY=base64:MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY= \
  -v "$T/nibl.co.uk":/src:ro -w /app php:8.5-cli bash -c '
  cp -r /src/. /app && apt-get update -qq && apt-get install -y -qq unzip >/dev/null
  php -r "copy(\"https://getcomposer.org/installer\", \"/tmp/c.php\");"
  php /tmp/c.php --quiet --install-dir=/usr/local/bin --filename=composer
  composer install --no-interaction --prefer-dist --no-scripts --ignore-platform-req=ext-apcu
  mkdir -p var/framework/views var/framework/cache var/logs
  php artisan package:discover && vendor/bin/phpunit'
```

- It tests the last commit, not uncommitted changes. The key above is a test value.
- Create the `var` folders before `package:discover`, or it fails.
- The cookies `nibl_view`, `nibl_js` and `theme` are not encrypted. In a test use `withUnencryptedCookie`.
- `tests/e2e/screen-sizes.spec.mjs` checks that all pack lists fit, from 320 to 1920 pixels. Run it after a layout change.
- The browser tests in `tests/e2e/` need a running development site. Set its address in `playwright.config.mjs` and `live-updates.spec.mjs`.

## Development

1. Frontend: edit `resources/js/`, `resources/css/app.css`, or the Blade views in `resources/views/`, then `bash scripts/start-dev.sh` from the repo root — assets recompile during the image build.
2. Routes are in `routes/web.php` (HTML pages) and `routes/api.php` (`/api` JSON API); controllers in `app/Http/Controllers/`. Bots and packs are read through the Eloquent models in `app/Models/`; domain logic (`app/Domain/`, `app/Infrastructure/`) is wired up in `app/Providers/AppServiceProvider.php`.
3. Health check: `GET /up`.
4. Code quality: `composer format` (Laravel Pint) and `composer psalm` require the dev dependencies that the runtime image omits (`--no-dev`). Run them in a one-off container when needed:

   ```
   docker run --rm -v "$PWD":/app -w /app composer:2 sh -c "composer install && composer format && composer psalm"
   ```
