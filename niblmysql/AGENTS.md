# AGENTS.md — niblmysql

The MySQL 8.4 back end. `niblirc` writes to it and `nibl.co.uk` reads from it.
How to run, restore and back up: [README.md](README.md).

- The schema belongs to the Laravel migrations in `nibl.co.uk/database/migrations`. Do not
  add schema files here.
- `bootstrap.sh` creates and updates the app user from the shared `.env`. Apps never use root.
- `backup.sh restore` overwrites every database. Never run it without an explicit request.
- Never commit a dump or real user data. `updatepacklist_bots.sql` is the one exception: it
  holds only the bot list.
