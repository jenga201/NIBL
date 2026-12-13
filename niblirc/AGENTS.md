---
id: nibl/niblirc
name: niblirc (Ooinuza)
group: NIBL
status: active
stack: [java-21, maven, pircbotx, mysql]
hosts: [hetzner]
docs: [Notes/KnowledgeBackup/JAVA.md, Notes/KnowledgeBackup/DINOGA.md]
related: [nibl/niblmysql, irc/dcc-protocol, irc/iroffer-dinoga]
keywords: [irc bot, ooinuza, xdcc, pack listings, dcc, dedupe]
revision: 13aecdba8f85cc1beac24eead814c8d5398bc8b5
reviewed: 2026-12-13
---

"Ooinuza" IRC bot for `#nibl`: collects XDCC pack listings into MySQL and
handles DCC. Container `ooinuza`. Duplicate pack filenames are deduped on
ingest (keep the largest). Java conventions: `knowledge_get('java')` (snapshot:
`Notes/KnowledgeBackup/JAVA.md`).
Parts of the `irc/dcc-protocol` specs (XDCC/SXDCC/DCC/SDCC) will eventually
land here for production; `irc/iroffer-dinoga` is the Go proving ground.
IDE note: this directory is the only IntelliJ Java module (`niblirc`) with a
JDK, so `search_symbol`/inspections work here and nowhere else in PHP/Python.
