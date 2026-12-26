# niblirc

The IRC bot for `#nibl` ("Ooinuza"). It collects pack lists from XDCC bots, writes them
to MySQL, and serves DCC chat. Java 21, Maven, PircBotX. Everything builds and runs in
Docker.

## Run

The service `niblirc` is defined in the `docker-compose.yml` at the repo root; there is
no per-project compose file. `niblmysql` starts first. From the repo root:

```bash
cp .env.example .env      # then set the IRC_*, SQL_* and other required values
docker compose up -d --build
```

The bot connects to the live IRC network as soon as it starts. The development overlay
(`scripts/start-dev.sh`) leaves it out unless you add `--profile irc`.

| Item | Value |
|---|---|
| Settings | `niblirc/config/`, mounted at `/config` |
| Bot lists | `data/niblirc/`, mounted at `/data/botlists` |
| Logs | `logs/niblirc/`, mounted at `/logs` |
| DCC ports | 46571–46573; `IRC_DCC_PORTS` must match the ports published in `docker-compose.yml` |
| Public address | found through `https://ipv4.icanhazip.com` (IPv4); set `IRC_PUBLIC_IP` to fix it |

Name, server, ports and database come from environment variables, which override
`config/config.txt`. That file is for fixed settings that are not secret. The database
user and tables are created by [`niblmysql`](../niblmysql/README.md) and the migrations
of [`nibl.co.uk`](../nibl.co.uk/README.md); the bot does not own the schema.

## Test

```bash
docker compose build niblirc    # runs mvn -B clean package
```

The unit tests (JUnit 5) run inside the image build. If one fails, there is no new
image. They use an in-memory H2 database in MySQL mode, seeded from
`src/test/resources/schema.sql` with invented data, and never touch MySQL or IRC.
Restarting a container does not run them again.
