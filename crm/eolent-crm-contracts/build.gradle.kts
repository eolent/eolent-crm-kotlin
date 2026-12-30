plugins { id("eolent.kotlin-library") }

description = "Eolent CRM module, contracts: what other modules use (the operations other modules use, events)."

dependencies {
    // The kernel carries the outbox the contract takes and JSON for a request's data (hub ADR 0009: no other module's classes).
    api(libs.eolent.kernel)
}
