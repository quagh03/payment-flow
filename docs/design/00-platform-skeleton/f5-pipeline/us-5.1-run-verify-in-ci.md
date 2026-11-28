# US-5.1 Run verify in CI

- Feature: [F5 Pipeline](README.md)
- Design: [CI](../design.md#8-ci)

As a developer, I want a pipeline job to run `./mvnw verify` on Java 25, so that a broken common module fails before the next spec starts.

## Acceptance

- [ ] `.gitlab-ci.yml` has one job, on `eclipse-temurin:25-jdk`, and the script is `./mvnw -B verify`.
- [ ] A change under `common/**/*` selects that job. So does a change to the root POM, the wrapper, or the CI file.
- [ ] A docs-only change does not select the job.
- [ ] Compose is not started in the job.
- [ ] The job does not add path filters for future services.
