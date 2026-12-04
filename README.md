# GTO-G

GTO-G is a poker training web app. It has two parts:

- **Trainer**: plays preflop hands against a simple villain.
- **Study**: lets you view and edit preflop range charts, as a 13×13 hand grid per position and situation.

| Part     | Stack                                                  | Location        |
|----------|--------------------------------------------------------|-----------------|
| Backend  | Spring Boot 4, Java 21, Maven, Flyway, MySQL 8.4       | `src/backend/`  |
| Frontend | React 19, strict TypeScript, Vite, Tailwind CSS 4      | `src/frontend/` |

Everything runs locally with Docker Compose.

## Run

```bash
cp env.example .env              # then set real passwords in .env
docker compose up --build -d     # db :3306, app :8080, frontend :8000 (all bound to 127.0.0.1)
```

Open <http://localhost:8000> (set `FRONTEND_PORT` in `.env` if 8000 is taken). On first start Flyway creates the
schema and fills a new database with the initial data. The menu, positions, formats and ranges then come from the
database. Every data change is a migration applied when the backend starts; there is nothing to import by hand.

Seed data lives in `src/backend/src/main/resources/db/seed/` and is applied once to each database:
`V1_1__seed_data.sql` adds the `MMAIN` menu, the six positions and an open-raise (RFI) chart for every position except
BB. `V2_1__rfi_to_spots.sql` renames the 6-max positions to LJ, HJ, CO, BTN, SB, BB, adds the 9-max positions and copies
the open charts into the first-in spots of the `cash-6max-100bb` format. The charts are approximate 100 BB
raise-or-fold ranges; the 16 tournament formats are listed as coming soon until they get spots.

The frontend container hot-reloads the bind-mounted source. After changing frontend dependencies, rebuild it and renew
its `node_modules` volume: `docker compose up --build -d -V frontend`.

```bash
docker compose logs -f app       # backend logs
docker compose down              # stop; data stays in the db_data volume
```

## Checks

### Frontend

Inside `src/frontend/` with Node 26:

```bash
npm ci
npm run lint                     # ESLint (also keeps the framework-free folders free of React and DOM code)
npm run typecheck                # strict TypeScript
npm run format:check             # Prettier (npm run format to fix)
npm run test                     # Vitest + React Testing Library; the API is mocked, no backend needed
npm run build                    # production build check
```

Without Node 26 installed, run each command in a container as your own user:

```bash
cd src/frontend
docker run --rm -u "$(id -u):$(id -g)" -e HOME=/tmp -v "$PWD":/app -w /app node:26-alpine npm run test
```

### Backend

The backend tests run against a separate MySQL test database (`db-test`, port 3307, in-memory storage). They never
touch the main database.

```bash
docker compose --profile test up -d db-test

cd src/backend
mvn verify                       # tests + Spotless format check
mvn spotless:apply               # format Java code
```

Without a local Maven or Java 21 installation, run the same command in a container:

```bash
cd src/backend
docker run --rm --network host -u "$(id -u):$(id -g)" -v gtog-m2:/m2 -v "$PWD":/app -w /app \
    -e MAVEN_CONFIG=/m2 maven:3.9-eclipse-temurin-21 mvn -B -Dmaven.repo.local=/m2/repository verify
```

## API

| Method | Route                                                | Description                                          |
|--------|------------------------------------------------------|------------------------------------------------------|
| GET    | `/api/health`                                        | Health check.                                        |
| GET    | `/api/menus/{code}`                                  | Items of a menu, sorted (`MMAIN` is the header menu). |
| GET    | `/api/positions?tableSize=6`                         | Table positions, sorted; `tableSize` 6 (default) or 9. |
| GET    | `/api/formats`                                       | The 17 formats; `available` is false while a format has no spots. |
| GET    | `/api/formats/{code}/spot?path=`                     | One spot of a format by action path (`LJ:F HJ:R2.5`; empty for the first to act): actor, pot, choices and the 169-hand strategy. Sent with an `ETag`. |
| GET    | `/api/study/ranges?heroPositionId={id}`              | Ranges, optionally filtered by hero position.        |
| GET    | `/api/study/ranges/{rangeId}/actions`                | Actions of every hand in a range.                    |
| PUT    | `/api/study/ranges/{rangeId}/hands/{handId}/actions` | Replaces the actions of one hand. Body: `[{"action": "raise", "frequency": 100}]`. The frequencies must add up to 100. |

Errors are returned as `{"detail": "..."}` with the matching HTTP status.
