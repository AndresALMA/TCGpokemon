---
name: tcg-deploy
description: Use when changes to this Pokemon TCG project must be pushed to GitHub or deployed to https://tcg.lmstores.com, especially after FE or BE edits to preview /partida-test.
---

# TCG Deploy

## Overview
Deploy this repository to `https://tcg.lmstores.com/partida-test` safely. The TCG game is not `pokemon.lmstores.com`; it runs on `leito@100.73.32.33` through `pokemon-tcg-api.service`, serving Angular static files from `/home/leito/pokemon-tcg-web/` and the Spring Boot jar from `/home/leito/pokemon-tcg-api/app.jar`.

Never paste secrets from remote systemd units, `.env`, or config files into chat, commits, docs, or scripts.

## When to Use
- After FE changes under `FE/` that should be visible on `/partida-test`.
- After BE changes under `BE/` that should run on the TCG server.
- Before saying that `tcg.lmstores.com` is updated.
- When asked to push changes to GitHub for this project.

## Preflight
Run these first:

```powershell
git status --short --branch
git diff --stat
git diff -- . ':!*.lock'
```

Stop and ask if:
- The branch is `main` or `develop`.
- There are unrelated user changes in files you must edit.
- The diff includes `.env`, credentials, tokens, passwords, private keys, or remote service env values.
- The remote service or directories do not match the values in this skill.

## Decide What To Deploy
Use `git diff --name-only HEAD` after edits.

| Changed paths | Deploy |
| --- | --- |
| `FE/**` only | Frontend |
| `BE/**` only | Backend |
| `FE/**` and `BE/**` | Backend, then Frontend |
| docs/scripts only | No server deploy |

If unsure, deploy both. Do not deploy `pokemon.lmstores.com`; that is a different app.

## Frontend Deploy
Build locally:

```powershell
cd FE
npm run build
```

Expected Angular output is under `FE/dist/FE/browser/`. If that directory is absent, inspect `FE/angular.json` before deploying.

Package and upload from repo root:

```powershell
tar -czf "$env:TEMP\pokemon-tcg-web.tar.gz" -C "FE\dist\FE\browser" .
scp "$env:TEMP\pokemon-tcg-web.tar.gz" leito@100.73.32.33:/tmp/pokemon-tcg-web.tar.gz
ssh leito@100.73.32.33 "set -e; ts=$(date +%Y%m%d%H%M%S); cp -a /home/leito/pokemon-tcg-web /home/leito/pokemon-tcg-web.bak-$ts; rm -rf /home/leito/pokemon-tcg-web/*; tar -xzf /tmp/pokemon-tcg-web.tar.gz -C /home/leito/pokemon-tcg-web; rm /tmp/pokemon-tcg-web.tar.gz; systemctl --user status >/dev/null 2>&1 || true"
ssh leito@100.73.32.33 "sudo systemctl restart pokemon-tcg-api"
```

If `sudo` prompts or fails, use the already approved server access pattern from the infrastructure notes, but do not write the password into files.

## Backend Deploy
Build locally:

```powershell
cd BE
mvn clean package
```

Expected jar: `BE/target/tpi-pokemon-0.0.1-SNAPSHOT.jar`.

Upload and restart from repo root:

```powershell
scp "BE\target\tpi-pokemon-0.0.1-SNAPSHOT.jar" leito@100.73.32.33:/tmp/pokemon-tcg-app.jar
ssh leito@100.73.32.33 "set -e; ts=$(date +%Y%m%d%H%M%S); cp /home/leito/pokemon-tcg-api/app.jar /home/leito/pokemon-tcg-api/app.jar.bak-$ts; mv /tmp/pokemon-tcg-app.jar /home/leito/pokemon-tcg-api/app.jar"
ssh leito@100.73.32.33 "sudo systemctl restart pokemon-tcg-api"
```

Flyway migrations run on service startup. If BE deploy fails after restart, inspect logs before making another change.

## Verification
After any deploy:

```powershell
ssh leito@100.73.32.33 "systemctl is-active pokemon-tcg-api cloudflared"
curl.exe -s -o NUL -w "tcg partida-test: %{http_code}`n" https://tcg.lmstores.com/partida-test
```

Expected: both services `active`, public route `200`.

If verification fails:

```powershell
ssh leito@100.73.32.33 "journalctl -u pokemon-tcg-api -n 80 --no-pager"
```

Summarize logs without exposing secrets.

## GitHub Push
Before staging:

```powershell
git status --short --branch
git diff
git log --oneline -10
```

Stage only intended files. Commit with Conventional Commits, no `Co-Authored-By` trailer:

```powershell
git add <intended-files>
git commit -m "feat(fe): refine partida test board"
git push origin HEAD
```

Choose scope based on changes: `feat(fe)`, `fix(fe)`, `feat(be)`, `fix(be)`, `chore(deploy)`, or `docs`.

## Common Mistakes
| Mistake | Fix |
| --- | --- |
| Deploying `pokemon.lmstores.com` | Use `tcg.lmstores.com` and `pokemon-tcg-api.service`. |
| Only deploying FE after BE changes | Use changed paths table; deploy BE too. |
| Restarting without backup | Copy current web dir or jar first. |
| Claiming success after upload | Verify service active and `/partida-test` returns `200`. |
| Documenting remote env values | Omit secrets; say "remote config contains sensitive env". |

## Red Flags
- "It is just CSS, skip build." Run FE build.
- "The server already has a backup." Create a fresh timestamped backup.
- "The public route loaded before deploy." Verify after deploy.
- "Commit everything." Stage intended files only.
- "Use the pokemon store deploy." Wrong service; stop.
