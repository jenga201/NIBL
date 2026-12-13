---
id: nibl/niblmysql
name: niblmysql
group: NIBL
status: active
stack: [mysql-8, sql-scripts]
hosts: [hetzner]
docs: [Notes/KnowledgeBackup/CODE.md]
related: [nibl/niblirc, nibl/nibl.co.uk]
keywords: [database, schema, shared backend, db users]
revision: 435df634d42f75238451eeb4fb656f0f39002908
reviewed: 2026-12-13
---

Common MySQL 8 back end (container `niblmysql`) shared by `nibl/niblirc` and
`nibl/nibl.co.uk`: schema and migration SQL scripts. DB user provisioning and
secrets conventions: `knowledge_get('code')` (snapshot: `Notes/KnowledgeBackup/CODE.md`). A schema-cleanup plan lives
in `Plans/NIBL-NIBLIRC-SCHEMA-CLEANUP/`.
