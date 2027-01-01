# 15-Minute City Analyser

[![CI](https://github.com/Karinaskol06/fifteen-minute-city/actions/workflows/ci.yml/badge.svg)](https://github.com/Karinaskol06/fifteen-minute-city/actions/workflows/ci.yml)

Enter an address in Poland and see how much of daily life (shops, healthcare, schools,
public transport, parks and more) is reachable within 15 minutes on foot or by bike.

## Tech stack

Java 21, Spring Boot 4.2, PostgreSQL + PostGIS, Flyway, Redis, Testcontainers, GitHub Actions.

## Run locally

You need a JDK (21 or newer) and Docker. On Windows, use `.\mvnw.cmd` instead of `./mvnw`.

Copy `.env.example` to `.env` and set both values. The app does not start without them.

- `NOMINATIM_CONTACT_EMAIL`: your email. The app sends it to Nominatim, the address search, so they
  can reach you.
- `ORS_API_KEY`: your free key from [openrouteservice](https://openrouteservice.org), which
  calculates travel times.

```bash
docker compose up -d --wait   # start PostGIS and Redis
./mvnw spring-boot:run        # start the app
```

- Health check: http://localhost:8080/actuator/health
- Swagger UI: http://localhost:8080/swagger-ui.html
- Try an address: http://localhost:8080/api/v1/preview?address=Narutowicza%2010,%20Lublin
- Choose the details: `POST /api/v1/analyses` in Swagger UI, for example
  `{"address": "Narutowicza 10, Lublin", "mode": "BIKE", "minutes": 10, "categories": ["GROCERIES"]}`.
  Only the address is required.

Both show up to 5 closest places per category, by default within a 15-minute walk. It can take up to
half a minute, because the free place search is slow at busy times.

Stop the containers with `docker compose down`. Add `-v` to delete the local data too.

## Run the tests

```bash
./mvnw clean verify
```

Docker must be running: the integration tests start their own PostGIS and Redis.
The coverage report is written to `target/site/jacoco/index.html`.

## Data and attribution

Map data © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright), available
under the [Open Database License (ODbL)](https://opendatacommons.org/licenses/odbl/).

Travel times and reachable areas © [openrouteservice.org](https://openrouteservice.org) by HeiGIT.
