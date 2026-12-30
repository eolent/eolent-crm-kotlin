# eolent-crm-kotlin

The **CRM** add-on module of [Eolent](https://github.com/eolent/eolent) for Kotlin and Spring Boot, on PostgreSQL and MySQL: leads, the lifecycle of people and companies, opportunities and pipelines, activities, e-mail and consent, on top of Parties.

It is the Kotlin implementation of the specification in the hub (PRD `docs/prd/crm.md`, ERD `docs/erd/crm.md`, [ADR 0013](https://github.com/eolent/eolent/blob/main/docs/adr/0013-add-on-modules.md)); the C# implementation is [eolent-crm-dotnet](https://github.com/eolent/eolent-crm-dotnet) and the screens are [eolent-crm-react](https://github.com/eolent/eolent-crm-react), shared by both.

It builds on the released artifacts of [eolent-kotlin](https://github.com/eolent/eolent-kotlin) (Maven Central, group `com.eolentislabs.eolent`): the kernel, Parties, the identity contracts (the principal directory), the files contracts, the mail module, the jobs module and the settings module.

## Status

Alpha, in development. The repository has its build, CI, the module manifest and the layer projects; the module itself is added in small pull requests (plan K5 of `KOTLIN-ADDONS-PLAN.md` in the strategy repository). Nothing is released or published yet.

## Build

JDK 25 and Docker (the data tests start PostgreSQL and MySQL with Testcontainers).

```bash
./gradlew build                     # compile (warnings are errors), ktlint, detekt, tests on PostgreSQL 18
./gradlew test -Peolent.db=mysql:9.7
```

Licence: Apache-2.0.
