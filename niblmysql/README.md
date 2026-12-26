# niblmysql

MySQL 8.4 back end shared by `niblirc` (writer) and `nibl.co.uk` (reader).

- `bootstrap.sh` - restore a backup into an empty DB, then provision the `ooinuza` user (`caching_sha2_password`).
- `backup.sh` - dump/restore the databases through the container.
- `backup/` - retained dumps (gitignored). The MySQL datadir is `data/niblmysql/` at the repo root.

The **schema is owned by `nibl.co.uk/database/migrations`** (`php artisan migrate --force`),
not by any SQL file here.

## Run

Defined in the top-level `NIBL/docker-compose.yml` as the `niblmysql` service;
there is no per-project compose file. Run from the repo root:

```bash
docker network create -d bridge my-bridge   # once per host
cp .env.example .env                         # then set MYSQL_ROOT_PASSWORD, SQL_*
docker compose up -d
```

Data persists in `data/niblmysql/` (gitignored); the MySQL error log is written to
`logs/niblmysql/`. 3306/33060 stay on the internal network; the admin port is
published loopback-only at `${NIBLMYSQL_BIND:-127.0.0.1}:${NIBLMYSQL_HOST_PORT:-3306}`.

## Schema & user

From the repo root:

```bash
bash niblmysql/bootstrap.sh                                               # restore backup if empty + provision user
docker compose run --rm niblcouk php artisan migrate --force    # apply migrations
```

`bootstrap.sh` stops with an error when the database is empty and `backup/` has no
`all-databases-*.sql.gz` dump. For a new installation without a dump, create the user
by hand, with the values of `SQL_USER` and `SQL_PASSWORD` from your `.env`, and then
run the migrations:

```bash
docker compose exec niblmysql sh -c 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD exec mysql -uroot --socket=/tmp/mysql.sock'
```

```sql
CREATE USER '<SQL_USER>'@'%' IDENTIFIED WITH caching_sha2_password BY '<SQL_PASSWORD>';
GRANT ALL PRIVILEGES ON ooinuza.* TO '<SQL_USER>'@'%';
```

Do not use a single quote in the passwords: `bootstrap.sh` puts them in SQL strings.

## Backups

`backup.sh` dumps and restores through the container; credentials never touch the host
(mysql/mysqldump run inside the container using its `MYSQL_ROOT_PASSWORD`). Run it from
`niblmysql/`.

```bash
./backup.sh            # interactive menu
./backup.sh dump       # all databases -> backup/all-databases-<timestamp>.sql.gz (keeps newest 7)
./backup.sh restore    # interactive picker; or: ./backup.sh restore backup/<file>.sql.gz
./backup.sh list       # list available backups
```

Add `-f`/`--force` to skip confirmation prompts.

## Bot list

`updatepacklist_bots.sql` keeps the XDCC bots and pack list links from 2026-12-26, so they
do not have to be configured again. Import it after the migrations, from the repo root. It
adds missing bots and does not change bots that are already there:

```bash
docker compose exec -T niblmysql sh -c 'MYSQL_PWD=$MYSQL_ROOT_PASSWORD exec mysql -uroot --socket=/tmp/mysql.sock ooinuza' < niblmysql/updatepacklist_bots.sql
```

## Notes

- The `ooinuza` user is created/kept current by `bootstrap.sh` (it has rights on `ooinuza.*` only); apps never use root.
- Start this stack before `niblirc` and `nibl.co.uk` (compose `depends_on` enforces this).
