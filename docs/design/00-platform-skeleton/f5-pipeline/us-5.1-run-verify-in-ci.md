# US-5.1 Run verify in CI

- Feature: [F5 Pipeline](README.md)
- Design: [CI](../design.md#8-ci)

As a developer, I want a pipeline job to run `./mvnw verify` on Java 25, so that a broken common module fails before the next spec starts.

## Acceptance

- [x] `.gitlab-ci.yml` has one stage and one job, `verify`, on `eclipse-temurin:25-jdk`. The script is `./mvnw -B verify`. The job does not install Maven.
- [x] The cache stores `.m2/repository`. `MAVEN_OPTS` sets `maven.repo.local` to `$CI_PROJECT_DIR/.m2/repository`, so the cache and the repository Maven writes are the same directory.
- [x] On a merge request or the default branch, a change under `common/**/*`, `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/**/*`, or `.gitlab-ci.yml` selects the job.
- [x] The first push of the default branch selects the job when `CI_COMMIT_BEFORE_SHA` is `0000000000000000000000000000000000000000`.
- [x] A docs-only change does not select the job. A branch pipeline that is neither a merge request nor the default branch does not run it.
- [x] Compose is not started. The job does not add path filters for future services.
