plugins { id("eolent.kotlin-library") }

description =
    "Eolent CRM module: leads, opportunities, activities, e-mail and consent on top of Parties. The artifact an application installs."

dependencies { api(project(":crm:eolent-crm-api")) }
