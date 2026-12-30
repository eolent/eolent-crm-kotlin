plugins { id("eolent.kotlin-library") }

description = "Eolent CRM module, application layer: the use cases and the store ports."

dependencies {
    api(project(":crm:eolent-crm-domain"))
    api(project(":crm:eolent-crm-contracts"))
    api(libs.eolent.kernel)
    // The principal directory (who holds a role, how to reach a person) is used only through the identity contracts (hub ADR 0009).
    api(libs.eolent.identity.contracts)
    // Parties is used only through its contracts (hub ADR 0009).
    api(libs.eolent.parties.contracts)
}
