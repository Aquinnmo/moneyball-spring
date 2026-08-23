# Deploying on Raspberry Pi 5

Runs the API always-on via Docker, reachable at `https://api.adam-montgomery.ca` through a Cloudflare Tunnel (no port-forwarding, no static IP, no DDNS).

## 1. Install Docker
```bash
curl -fsSL https://get.docker.com | sh
sudo usermod -aG docker $USER
```
Log out and back in for the group change to apply.

## 2. Get the deploy files
No repo clone needed — the image is pulled prebuilt from GHCR. Just grab the two compose files:
```bash
mkdir moneyball-deploy && cd moneyball-deploy
curl -O https://raw.githubusercontent.com/Aquinnmo/moneyball-spring/main/docker-compose.yml
curl -O https://raw.githubusercontent.com/Aquinnmo/moneyball-spring/main/.env.example
```
`docker-compose.dev.yml` in the repo is for local development only (a lone Postgres with a published host port) — it is not needed on the Pi and should not be copied here.

## 3. Create the Cloudflare Tunnel
In the Cloudflare dashboard: **Zero Trust → Networks → Tunnels**
1. Create a tunnel, choose the **Docker** connector, copy the token it gives you.
2. Add a **Public Hostname**: subdomain `api`, domain `adam-montgomery.ca` → Service type `HTTP`, URL `app:8080`.
   (This auto-creates the DNS CNAME — no manual DNS edit needed.)

## 4. Configure the token and database
```bash
cp .env.example .env
```
Paste the tunnel token into `.env` as `TUNNEL_TOKEN=...`, and set `POSTGRES_PASSWORD` (also `POSTGRES_DB`/`POSTGRES_USER` if you want non-default names). The compose file's `postgres` service uses these to create the database on first boot; `app` picks up matching `SPRING_DATASOURCE_*` env automatically.

Optional ingestion knobs (defaults shown; only set these if you need something other than the default throttle/behavior):
```
INGEST_ENABLED=true        # set false to disable backfill/top-up entirely (e.g. local dev)
INGEST_DELAY_MS=8000       # ms slept between games during a backfill/top-up run
SEASON_START_DATE=         # override the auto-detected regular-season start date (YYYY-MM-DD)
```

## 5. Start it
```bash
docker compose pull
docker compose up -d
```
Pulls the prebuilt `arm64` image from GHCR — no compiling on the Pi. `postgres` starts first (named volume `pgdata`, survives container recreation/reboot); `app` waits for its healthcheck (`depends_on: condition: service_healthy`) before starting, then creates the schema itself on boot (`schema.sql`, idempotent).

On first boot, `app` kicks off a background backfill of every missing regular-season final for the current year. At the default `INGEST_DELAY_MS=8000` (~3 upstream calls per game, one game every ~8s) a full season backfill takes roughly 5.5 hours. It's single-threaded and rate-limit-safe by design — never reduce the delay to parallelize, that defeats the point. Progress persists as it goes (keyed by `game_pk`), so a restart mid-backfill just resumes; watch `docker compose logs -f app` for pacing and any backoff/abort messages.

If `docker compose pull` fails with a permission/manifest error, the GHCR package is still private (first push defaults to private). Go to **github.com/Aquinnmo/moneyball-spring → Packages → moneyball-spring → Package settings** and set visibility to Public, or `docker login ghcr.io` on the Pi with a PAT that has `read:packages`.

## 5b. Updating later
```bash
docker compose pull
docker compose up -d
```
Every push to `main` rebuilds the image via GitHub Actions (`.github/workflows/docker-publish.yml`); re-running the pull above grabs the new `latest` tag.

## 6. Verify
```bash
curl https://api.adam-montgomery.ca/are-you-happy
```
Should return `happy!`.

## 7. Boot persistence
Docker's `restart: unless-stopped` policy plus the Docker daemon starting on boot means the stack comes back after a reboot or crash with no extra setup. Confirm the daemon is enabled:
```bash
sudo systemctl enable docker
```

## 8. Uptime monitoring
Point UptimeRobot at `https://api.adam-montgomery.ca/are-you-happy`.

## 9. Frontend
Update the frontend's API base URL to `https://api.adam-montgomery.ca` (separate repo).
