# Unit test coverage

Coverage is measured with JaCoCo on **unit tests only** (Surefire, every test except `*IT*` / `*IntTest*`).

## How to measure

```bash
# JHipster's enforcer requires JDK 8–14
JAVA_HOME=<path to JDK 11> ./mvnw clean test
open target/jacoco/test/index.html
```

Reports are written to `target/jacoco/test/` as HTML (`index.html`), XML (`jacoco.xml`) and CSV (`jacoco.csv`).

Generated code is excluded: the JPA metamodel (`*_`), MapStruct implementations (`*MapperImpl`),
openapi-generator stubs (`org.liber.web.api`) and Lombok-generated methods (see `lombok.config`).

## Baseline — 2026-11-30 (commit 34c4353)

**Total: 10.9% lines (184/1682), 8.7% branches. 9 of 114 classes have any coverage.**

| Package                       | Lines covered | Line % | Branch % |
|-------------------------------|--------------:|-------:|---------:|
| `org.liber.service`           |         0/443 |   0.0% |     0.0% |
| `org.liber.web.rest`          |         0/335 |   0.0% |     0.0% |
| `org.liber.config`            |        17/174 |   9.8% |    27.8% |
| `org.liber.domain.entities`   |        47/150 |  31.3% |     0.0% |
| `org.liber.service.errors`    |         0/145 |   0.0% |     0.0% |
| `org.liber.converters`        |          0/68 |   0.0% |     0.0% |
| `org.liber.security.jwt`      |         47/67 |  70.1% |    75.0% |
| `org.liber.security`          |         18/48 |  37.5% |    50.0% |
| `org.liber.service.mapper`    |         37/37 | 100.0% |   100.0% |
| `org.liber`                   |          0/34 |   0.0% |     0.0% |
| `org.liber.domain.repository` |          0/31 |   0.0% |     0.0% |
| `org.liber.utils`             |          0/30 |   0.0% |     0.0% |
| `org.liber.service.dto`       |         18/30 |  60.0% |      n/a |
| `org.liber.config.audit`      |          0/29 |   0.0% |     0.0% |
| `org.liber.aop.logging`       |          0/27 |   0.0% |     0.0% |
| `org.liber.web.rest.vm`       |          0/24 |   0.0% |      n/a |
| `org.liber.domain.enums`      |          0/10 |   0.0% |      n/a |

All existing unit tests come from the JHipster template (JWT, security utils, user mapper, web config).
Business services and REST resources (`service`, `web.rest`, `converters`, `utils`) have no unit tests.
