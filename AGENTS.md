---
id: nibl/stack
name: NIBL production stack
group: NIBL
status: active
stack: [docker-compose, java-21, php-8.5, mysql-8]
hosts: [hetzner]
docs: [Notes/KnowledgeBackup/ARCHITECTURE.md, Notes/KnowledgeBackup/DOCKER.md, Notes/KnowledgeBackup/NIBL/README.md]
related: [nibl/niblirc, nibl/nibl.co.uk, nibl/niblmysql]
keywords: [production, hetzner, my-bridge, deployment, link-env]
revision: 8fef64f6cf8db6b9246f3118ed03157176971808
reviewed: 2026-12-13
---

Single git repo (remote `git@github.com:jenga201/NIBL.git`, branch `main` —
`develop` is stale and fully merged, ignore it) covering the production NIBL
stack on one Hetzner Linux VM: `niblirc/`, `nibl.co.uk/`, `niblmysql/`,
`scripts/`, `docker-compose.yml`, and the shared git-ignored `.env` symlinked
into each project by `scripts/link-env.sh`. All building and running happens in
Docker on the external `my-bridge` network — never on the host. Deep docs from
the knowledge store: `knowledge_get('architecture')` (design),
`knowledge_get('docker')` (commands), `knowledge_get('code')` (conventions);
snapshots in `Notes/KnowledgeBackup/`.
