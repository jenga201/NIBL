# AGENTS.md — niblirc

The IRC bot "Ooinuza" for `#nibl`: Java 21, Maven, PircBotX, MySQL. Container `niblirc`.
How to run and test it: [README.md](README.md).

- `docker compose build niblirc` compiles the code and runs the tests. It must pass.
- Tests use H2 with invented data. Never point a test at a real database or IRC network.
- Do not start the bot to try a change: it joins the live network.
- When a pack list repeats a file name, the bot keeps the largest pack.
- After a real change to a pack list, the bot updates `last_processed`. The website uses it
  to decide what to index again.
- The bot does not own the database schema. Change it in the migrations of `nibl.co.uk`.
- The DCC and XDCC wire formats are described in
  [dcc-protocol](https://github.com/jenga201/dcc-protocol).
