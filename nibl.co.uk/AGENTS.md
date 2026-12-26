# AGENTS.md — nibl.co.uk

The public website: PHP 8.5, Laravel 13, Blade, Livewire, Tailwind 4, Vite, Apache.
Container `niblcouk`. Build, API, tests and known traps: [README.md](README.md).

- The JSON API is under `/api` (`routes/api.php`). Other programs use it: keep paths and
  response formats compatible.
- Every modern view has a full `_no_js` twin. Change both. The duplication is deliberate.
- "nibl alt" is the old look in `resources/views/legacy/`. A change to the modern site does
  not have to reach it, but it must keep working.
- Offline and informative bots are hidden everywhere. Use `Bot::active()` or `Bot::listable()`.
- An event with `broadcastAs()` needs a leading dot in its Echo listener.
- `REVERB_APP_ID` and `REVERB_APP_KEY` must be URL-safe. Use hex.
- The runtime image cannot run PHPUnit. Use the command in the README.
- Vite warnings about "use client" are harmless.
