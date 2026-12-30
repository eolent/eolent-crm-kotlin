# How this module proves it matches the contract

The module is the Kotlin implementation of a specification that lives in the hub ([eolent/eolent](https://github.com/eolent/eolent)): the PRD `docs/prd/crm.md`, the ERD `docs/erd/crm.md`, the API conventions and the ADRs. The React package `@eolent/crm` is shared with the .NET module, so a Kotlin host must answer it unchanged.

## Four checks

| # | Check | What it proves | Where |
|---|---|---|---|
| 1 | **The golden copies of the .NET module** (manifest and OpenAPI description, at the commit in `dotnet-ref.txt`) | Same operation ids, permissions, paths, events and error codes as eolent-crm-dotnet | a test and the CI job `dotnet copies` |
| 2 | **A test for every requirement of the PRD**, named in the test (`@Trait("requirement", "<id>")`) | Each requirement id of the PRD has a test | the CI job `requirements have tests` |
| 3 | **The data contract on PostgreSQL and on MySQL** | What the ERD says the database enforces | the infrastructure tests, both databases in CI |
| 4 | **Layer rules** | The domain and contracts import no framework; the application layer imports no Spring, JPA, JDBC or web type | `ArchitectureTest` |

The checks arrive with what they check: the manifest, the golden copies, the languages and the registry are in from the start; the pull requests that bring the code add check 2 (the CI job `requirements have tests`, without `--fail-on-missing` until the API, data and webhook requirements have their tests) and `ArchitectureTest`, and so on.

## Validation

There is no validation package in the Kotlin kernel and none is needed (see eolent-parties-kotlin and eolent-invoicing-kotlin, `docs/contract.md`): validation is done in the application layer, shape errors use the platform's items and rules of the module use `Crm.*` codes, races on a unique index are caught as `UniqueViolationException`, and the database is the last word.
