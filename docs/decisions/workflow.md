# How work is split (owner + Claude + Gemini)

Claude decides per task and says which path it takes before starting.

## Claude does it directly
- Bug fixes and small changes (about 1–5 files, cause known or easy to find).
- Debugging, SQL / Supabase migrations and functions, Gradle and config, security-sensitive code.
- Anything where writing a brief and reviewing would cost more than the change itself.

## Gemini (Android Studio agent) via a brief, then Claude reviews
- New screens and features with many files or lots of routine UI code, previews and tests.
- Brief = an md file in the repo root with exact contracts, phases, one commit per phase, and the rules in AGENTS.md §0.16.
- Review is targeted: `git diff --stat`, check for deleted files (`git diff --name-status <base> HEAD | grep ^D`),
  search for stubs/empty functions, read only risky parts (data layer, sync, server calls, platform code).
  Never trust the agent's own summary — check files and commits.

## Owner
- Runs builds/tests on the Mac and reports the first error only.
- Does dashboard/console steps (Supabase, Firebase, Google Cloud, Apple) one step at a time; never pastes secrets in chat.
- Manages pushes; starts a new Claude chat per milestone (handover: AGENTS.md, supabase/README.md, docs/decisions/*.md).
