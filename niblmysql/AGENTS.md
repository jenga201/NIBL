---
id: nibl/niblmysql
name: niblmysql
group: NIBL
status: active
stack: [mysql-8, sql-scripts]
hosts: [hetzner]
docs: [.github/instructions/CODE.md]
related: [nibl/niblirc, nibl/nibl.co.uk]
keywords: [database, schema, shared backend, db users]
revision: 435df634d42f75238451eeb4fb656f0f39002908
reviewed: 2026-11-22
---

Common MySQL 8 back end (container `niblmysql`) shared by `nibl/niblirc` and
`nibl/nibl.co.uk`: schema and migration SQL scripts. DB user provisioning and
secrets conventions: `.github/instructions/CODE.md`. A schema-cleanup plan lives
in `Plans/NIBL-NIBLIRC-SCHEMA-CLEANUP/`.
