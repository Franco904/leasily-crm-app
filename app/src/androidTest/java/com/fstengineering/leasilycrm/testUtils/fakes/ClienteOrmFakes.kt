package com.fstengineering.leasilycrm.testUtils.fakes

import android.content.ContentValues
import com.fstengineering.leasilycrm.core.infra.dataSources.database.AppDatabase
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.ClienteOrm

/**
 * Insere a linha do Cliente como está, sem passar pela factory do agregado, e devolve o seu id. Serve
 * aos testes que precisam de um estado que nenhum DataSource grava (ex.: data de criação no
 * passado, linha excluída).
 */
fun AppDatabase.insertClienteOrm(cliente: ClienteOrm): Long = insertRow(
    table = "lead_tenants",
    values = ContentValues().apply {
        cliente.id?.let { put("id", it) }
        put("create_date_time", cliente.createDateTime.toEpochMillisUTC())
        put("update_date_time", cliente.updateDateTime.toEpochMillisUTC())
        put("tag", cliente.tag)
        put("name", cliente.name)
        put("city", cliente.city)
        put("identity_document", cliente.identityDocument)
        put("phone", cliente.phone)
        put("email", cliente.email)
        put("contact_origin", cliente.contactOrigin)
        put("observations", cliente.observations)
        put("is_deleted", cliente.isDeleted)
        put("contract_version", cliente.contractVersion)
    },
)
