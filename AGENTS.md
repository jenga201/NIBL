---
id: nibl/stack
name: NIBL production stack
group: NIBL
status: active
stack: [docker-compose, java-21, php-8.5, mysql-8]
hosts: [hetzner]
docs: [.github/instructions/ARCHITECTURE.md, .github/instructions/DOCKER.md, NIBL/README.md, Notes/Nibl_Docker_Run_Commands.md]
related: [nibl/niblirc, nibl/nibl.co.uk, nibl/niblmysql]
keywords: [production, hetzner, my-bridge, deployment, link-env]
revision: 6b94ff35810bf6894c201697426aa4bb91cdeebc
reviewed: 2026-11-22
---

Single git repo (remote `git@github.com:jenga201/NIBL.git`, branch `main` —
`develop` is stale and fully merged, ignore it) covering the production NIBL
stack on one Hetzner Linux VM: `niblirc/`, `nibl.co.uk/`, `niblmysql/`,
`scripts/`, `docker-compose.yml`, and the shared git-ignored `.env` symlinked
into each project by `scripts/link-env.sh`. All building and running happens in
Docker on the external `my-bridge` network — never on the host. Deep docs:
`.github/instructions/ARCHITECTURE.md` (design), `DOCKER.md` (commands),
`CODE.md` (conventions).
