# US-5.1 Run verify in CI

- Feature: [F5 Pipeline](README.md)
- Design: [CI](../design.md#8-ci)

As a developer, I want a pipeline job to run `./mvnw verify` on Java 25, so that a broken common module fails before the next spec starts.

## Acceptance

- [x] `.github/workflows/verify.yml` has one job, `verify`, on `eclipse-temurin:25-jdk`. The script is `./mvnw -B verify`. The job does not install Maven.
- [x] The cache stores `.m2/repository`. `MAVEN_OPTS` sets `maven.repo.local` to `${{ github.workspace }}/.m2/repository`, so the cache and the repository Maven writes are the same directory.
- [x] On a pull request or `develop`, a change under `common/**`, `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/**`, or `.github/workflows/verify.yml` selects the job.
- [x] The first push of `develop` selects the job when that push includes one of those paths. GitHub sets `github.event.before` to forty zeros and still reports the files.
- [x] A docs-only change does not select the job. A branch push that is neither a pull request nor `develop` does not run it.
- [x] Compose is not started. The job does not add path filters for future services.
