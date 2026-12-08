# GTO-G

GTO-G is a poker training web app. It has two parts:

- **Trainer**: plays preflop hands against a simple villain.
- **Study**: a read-only browser of the preflop action tree: pick a format, walk the actions and see each spot's
  strategy as a 13×13 hand grid.

| Part     | Stack                                                  | Location        |
|----------|--------------------------------------------------------|-----------------|
| Backend  | Spring Boot 4, Java 21, Maven, Flyway, MySQL 8.4       | `src/backend/`  |
| Frontend | React 19, strict TypeScript, Vite, Tailwind CSS 4      | `src/frontend/` |
| Solver   | Java 21, Maven; offline command-line tool (in progress) | `src/solver/`   |

Everything runs locally with Docker Compose.

## Run

```bash
cp env.example .env              # then set real passwords in .env
docker compose up --build -d     # db :3306, app :8080, frontend :8000 (all bound to 127.0.0.1)
```

Open <http://localhost:8000> (set `FRONTEND_PORT` in `.env` if 8000 is taken). On first start Flyway creates the
schema and fills a new database with the initial data. The menu, positions, formats and spots then come from the
database. Study reads the spots of each format. Every data change is a migration applied when the backend starts; there is nothing to import by hand.

Seed data lives in `src/backend/src/main/resources/db/seed/` and is applied once to each database:
`V1_1__seed_data.sql` adds the `MMAIN` menu, the six positions and an open-raise (RFI) chart for every position except
BB. `V2_1__rfi_to_spots.sql` renames the 6-max positions to LJ, HJ, CO, BTN, SB, BB, adds the 9-max positions and copies
the open charts into the first-in spots of the `cash-6max-100bb` format; schema migration `V3` then drops the old
range tables. The charts are approximate 100 BB raise-or-fold ranges. `V3_1`–`V3_50` are written by the solver and
replace them: `V3_1`–`V3_6` hold the solved push/fold spots of the tournament formats at 6, 8 and 10 BB (6- and 9-max),
and `V3_7`–`V3_17` the full trees of the 11 formats that open (cash 6-max 100 BB, tournaments at 15–100 BB), with the
SB limp, 3-bets, squeezes, 4-bets and pots of up to 3 players. `V3_18`–`V3_27` replaced the 10 tournament trees with
solves made with realization v4, and `V3_28`–`V3_32` and `V3_35`–`V3_39` replace them again with realization v5 (there
is no `V3_33` or `V3_34`). The older tournament migrations stay because databases have applied them; each format's last
migration wins. `V3_40` replaces the cash spots with the whole cash tree: all 7,772 spots, so every choice in Study
leads somewhere (only 103 of them are reached at least 0.1 % of the time; Study flags the others as rarely or never
reached, since the solver barely trains them). `V3_41`–`V3_48` do the same for the tournaments: the whole trees of the
five 6-max formats and of 9-max at 15, 20 and 30 BB. 9-max at 50 and 100 BB keep only the spots reached at least 0.1 %
of the time (`V3_38`, `V3_39`): their whole trees have 124,021 spots, about 300 MB each. `V3_49` replaces the cash
tree again, solved to match reference cash solutions: their sizes (SB open 3.5; 3-bets of 8 in position, 11 from the
SB, 13.5 from the BB; 4-bets of 21.5 out of position and 28.5 in position), with realization v6, whose heads-up flop
values are fitted to the reference EVs. `V3_50` replaces it with realization v7 (the same fit with a rake of 5 % up to
0.6 BB taken out, and the preflop raiser's initiative), and with no all-in before the 4-bet, as the reference
solutions never use one: 6,468 spots, 83 of them reached at least 0.1 % of the time. All 17 formats are solved: 50,595
spots in all.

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

### Solver

The preflop solver (`src/solver/`) is an offline command-line tool, not part of the web app. It computes the default
ranges and will write them as Flyway migrations in `db/seed`. It needs no database.

```bash
cd src/solver
docker run --rm -u "$(id -u):$(id -g)" -v gtog-m2:/m2 -v "$PWD":/app -w /app \
    -e MAVEN_CONFIG=/m2 maven:3.9-eclipse-temurin-21 mvn -B -Dmaven.repo.local=/m2/repository verify
```

`mvn verify` runs the tests (including all 133,784,560 seven-card hands against the known category counts) and the
Spotless check. The exact heads-up equity table, `data/hu-equity.csv`, is committed; regenerate it (about six minutes
on 12 cores) with:

```bash
docker run --rm -u "$(id -u):$(id -g)" -v "$PWD":/app -w /app eclipse-temurin:21-jre \
    java -jar target/gtog-solver.jar equity
```

Solve the push/fold formats and write them as migrations `V3_<n>` from the number given (the first run also builds the
three-way equity cache in `data/cache/`, about three minutes). `V3_1`–`V3_50` are already applied, and Flyway rejects
a changed migration or one numbered below the last applied, so a new solve starts at the next free number:

```bash
docker run --rm -u "$(id -u):$(id -g)" -v "$PWD/..":/src -w /src/solver eclipse-temurin:21-jre \
    java -Xmx8g -jar target/gtog-solver.jar pushfold 51     # writes V3_51 ... V3_56
```

Solve the SB vs BB game (everyone else folded) of the formats that open, with the full sizes (limp, isolation, 3-bets,
4-bets, 5-bet all-ins), and print each spot's strategy. It writes nothing: these spots are stored with the full trees.
A few seconds per format; give a format code to solve only that one:

```bash
docker run --rm -u "$(id -u):$(id -g)" -v "$PWD/..":/src -w /src/solver eclipse-temurin:21-jre \
    java -Xmx8g -jar target/gtog-solver.jar blinds cash-6max-100bb
```

Solve the full trees of the formats that open (12 BB and deeper; pots of up to 3 players), or one format. Each solve
saves its strategies in `data/cache/solved/` (ignored by Git) for `export`, and prints the first-in
raise per position, the 3-bet, squeeze and cold 4-bet averages, and the main spots. A 6-max format takes 2–5 minutes,
a 9-max format 13–35 minutes (16 GB of memory for 9-max at 50 or 100 BB). `tree` prints the tree sizes without
solving, and `report` prints the validation numbers of the saved solves:

```bash
docker run --rm -u "$(id -u):$(id -g)" -v "$PWD/..":/src -w /src/solver eclipse-temurin:21-jre \
    java -Xmx16g -jar target/gtog-solver.jar full cash-6max-100bb
```

Write the saved solves as migrations: `export <first version> [format]` writes the format at index `i` of the opening
formats as `V3_<first version + i>` (`export 7` wrote `V3_7`–`V3_17`; `export 17` with each tournament format
wrote `V3_18`–`V3_27`; `export 27` wrote the v5 solves, and `export 32` the 9-max 100 and 50 BB ones as `V3_38` and
`V3_39`; `export 40 cash-6max-100bb all` wrote the whole cash tree as `V3_40`, and `export 40 <format> all` with each 6-max
tournament format and `export 38 <format> all` with 9-max at 30, 20 and 15 BB wrote `V3_41`–`V3_48`; `export 49
cash-6max-100bb all` wrote `V3_49`, and `export 50 cash-6max-100bb all` `V3_50`), with the spots reached at least 0.1 % of the time, or every spot of the tree when
`all` follows the format. Each format uses its realization model and rake: v7 and 5 % up to 0.6 BB for cash, v5 and
no rake for tournaments. Cash is solved with off-path training (`gtog.offPath`, 0.001): a line the opponents almost
never take is trained against a likely range instead of the empty one the solve reaches it with, so the players do not
learn to exploit lines nobody plays. It solves nothing, but measures the exploitability again (a few seconds per 6-max format, about three minutes per
9-max format at 50 or 100 BB). It refuses a solve saved with another realization model, and it never replaces an
existing migration file (a database may have applied it; Flyway would then reject the changed checksum and the app
would not start). As above, a new export needs free version numbers:

```bash
docker run --rm -u "$(id -u):$(id -g)" -v "$PWD/..":/src -w /src/solver eclipse-temurin:21-jre \
    java -Xmx12g -jar target/gtog-solver.jar export 51
```

Print the saved strategy of any spot, reached or not, with `spot <format> "<path without folds>"` (each choice's share
of all hands and the play of a few strong hands), for example what the players do after an HJ 3-bet:

```bash
docker run --rm -u "$(id -u):$(id -g)" -v "$PWD/..":/src -w /src/solver eclipse-temurin:21-jre \
    java -Xmx8g -jar target/gtog-solver.jar spot mtt-6max-100bb "LJ:R2.2 HJ:R6.5"
```

To compare with other solutions: `dump <format> <file>` writes every spot of a saved solve as tab-separated lines (path,
position, choices, then each hand's frequencies), and `values <format> "<path with folds>"` prints each hand's strategy
and the EV of each choice relative to folding:

```bash
docker run --rm -u "$(id -u):$(id -g)" -v "$PWD/..":/src -w /src/solver eclipse-temurin:21-jre \
    java -Xmx16g -jar target/gtog-solver.jar values cash-6max-100bb "LJ:F HJ:F CO:R2.5"
```

## API

| Method | Route                                                | Description                                          |
|--------|------------------------------------------------------|------------------------------------------------------|
| GET    | `/api/health`                                        | Health check.                                        |
| GET    | `/api/menus/{code}`                                  | Items of a menu, sorted (`MMAIN` is the header menu). |
| GET    | `/api/positions?tableSize=6`                         | Table positions, sorted; `tableSize` 6 (default) or 9. |
| GET    | `/api/formats`                                       | The 17 formats; `available` is false while a format has no spots. |
| GET    | `/api/formats/{code}/spot?path=`                     | One spot of a format by action path (`LJ:F HJ:R2.5`; empty for the first to act): actor, pot, choices and the 169-hand strategy. Sent with an `ETag`. |

Errors are returned as `{"detail": "..."}` with the matching HTTP status.
