---
id: nibl/nibl.co.uk
name: nibl.co.uk
group: NIBL
status: active
stack: [php-8.5, laravel-13, blade, tailwind, vite, apache]
hosts: [hetzner]
docs: [Notes/KnowledgeBackup/LARAVEL.md, Notes/KnowledgeBackup/RESTFUL.md, Notes/KnowledgeBackup/REACT.md]
related: [nibl/niblmysql]
keywords: [website, latest releases, livewire, reverb, json api, alt skin, no-js]
revision: a7335dda064aaf11d41272a5616ccb87ce729100
reviewed: 2026-12-14
---

Public website, container `niblcouk`. The "Latest releases" home table
live-updates via Laravel Reverb + Livewire (echo listeners need the leading dot
with `broadcastAs`; Reverb app id/key must be URL-safe hex). JS and no-JS views
are split twins — every modern view has a full `_no_js` counterpart (duplication
is deliberate; keep the pattern). JSON API lives under `/nibl/*` (RESTFUL.md).
"nibl alt" = the legacy skin; its UI styling must match nibl main. Junk
crawler/scraper bots are restricted; the download FAQ recommends ZoiteChat.
PHPUnit tests target SQLite and cannot run in the stock Docker image;
Playwright E2E lives in `tests/e2e/`. Local dev routes through the swag reverse
proxy. Vite "use client" warnings are benign.
