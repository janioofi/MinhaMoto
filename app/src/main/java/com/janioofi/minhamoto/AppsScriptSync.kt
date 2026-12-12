package com.janioofi.minhamoto

import com.janioofi.minhamoto.data.MinhaMotoDatabase
import com.janioofi.minhamoto.data.RecordEntity
import com.janioofi.minhamoto.data.nowIso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

internal class AppsScriptSync(
    private val database: MinhaMotoDatabase
) {
    private val dao = database.dao()

    suspend fun sync(endpoint: String, token: String, spreadsheetId: String) = withContext(Dispatchers.IO) {
        val endpointUri = runCatching { URL(endpoint) }.getOrNull()
        require(
            endpointUri?.protocol == "https" &&
                endpointUri.host == "script.google.com" &&
                endpointUri.path.startsWith("/macros/s/") &&
                endpointUri.path.endsWith("/exec")
        ) {
            "Use a URL implantada do Apps Script que termina em /exec; links /dev ou de edição não funcionam."
        }
        require(token.isNotBlank()) { "Informe a chave de acesso configurada no Apps Script." }
        require(spreadsheetId.isNotBlank()) { "Informe o ID da planilha configurado no Apps Script." }

        val vehicles = dao.allVehicles()
        val records = dao.allRecordsForSync()
        val items = dao.allMaintenanceItems()
        val reminders = dao.allReminders()
        val attachments = dao.allAttachments()

        val sheets = JSONObject()
            .put("Veiculos", tab(
                listOf("id", "make", "model", "manufactureYear", "modelYear", "currentOdometerKm", "active", "createdAt", "updatedAt"),
                vehicles.map { listOf(it.id, it.make, it.model, it.manufactureYear, it.modelYear, it.currentOdometerKm, it.active, it.createdAt, it.updatedAt) }
            ))
            .put("Lancamentos", tab(
                listOf("id", "vehicleId", "type", "category", "occurredAt", "odometerKm", "amountCents", "description", "notes",
                    "fuelType", "liters", "stationName", "fullTank", "workshop", "laborAmountCents", "warrantyUntil",
                    "nextDueDate", "nextDueOdometerKm", "dueDate", "paidAt", "paymentStatus", "issuer", "documentNumber",
                    "createdAt", "updatedAt", "deletedAt"),
                records.map {
                    listOf(it.id, it.vehicleId, it.type, it.category, it.occurredAt, it.odometerKm, it.amountCents,
                        it.description, it.notes, it.fuelType, it.liters, it.stationName, it.fullTank, it.workshop,
                        it.laborAmountCents, it.warrantyUntil, it.nextDueDate, it.nextDueOdometerKm, it.dueDate,
                        it.paidAt, it.paymentStatus, it.issuer, it.documentNumber, it.createdAt, it.updatedAt, it.deletedAt)
                }
            ))
            .put("Abastecimentos", tab(
                listOf("recordId", "fuelType", "liters", "stationName", "fullTank"),
                records.filter { it.type == "FUEL" }.map { listOf(it.id, it.fuelType, it.liters, it.stationName, it.fullTank) }
            ))
            .put("Manutencoes", tab(
                listOf("recordId", "workshop", "laborAmountCents", "warrantyUntil", "nextDueDate", "nextDueOdometerKm"),
                records.filter { it.type == "MAINTENANCE" }.map {
                    listOf(it.id, it.workshop, it.laborAmountCents, it.warrantyUntil, it.nextDueDate, it.nextDueOdometerKm)
                }
            ))
            .put("ItensManutencao", tab(
                listOf("id", "recordId", "description", "brand", "reference", "quantity", "unitCostCents"),
                items.map { listOf(it.id, it.recordId, it.description, it.brand, it.reference, it.quantity, it.unitCostCents) }
            ))
            .put("Despesas", tab(
                listOf("recordId", "dueDate", "paidAt", "paymentStatus", "issuer", "documentNumber"),
                records.filter { it.type == "EXPENSE" }.map {
                    listOf(it.id, it.dueDate, it.paidAt, it.paymentStatus, it.issuer, it.documentNumber)
                }
            ))
            .put("Lembretes", tab(
                listOf("id", "vehicleId", "title", "description", "dueDate", "dueOdometerKm", "leadDays", "leadKm", "status", "createdAt", "updatedAt"),
                reminders.map { listOf(it.id, it.vehicleId, it.title, it.description, it.dueDate, it.dueOdometerKm, it.leadDays, it.leadKm, it.status, it.createdAt, it.updatedAt) }
            ))
            .put("Anexos", tab(
                listOf("id", "recordId", "fileName", "mimeType", "uploadStatus"),
                attachments.map { listOf(it.id, it.recordId, it.fileName, it.mimeType, it.uploadStatus) }
            ))
            .put("Resumo", summaryTab(records))

        val body = JSONObject()
            .put("token", token)
            .put("spreadsheetId", spreadsheetId)
            .put("sheets", sheets)
        val response = post(endpoint, body)
        if (!response.optBoolean("ok")) {
            throw IOException(response.optString("error").ifBlank { "O Apps Script não confirmou a publicação." })
        }
        response.optString("spreadsheetId", spreadsheetId)
    }

    private fun tab(headers: List<String>, rows: List<List<Any?>>): JSONObject =
        JSONObject()
            .put("headers", JSONArray(headers))
            .put("rows", JSONArray().apply {
                rows.forEach { row ->
                    put(JSONArray().apply { row.forEach { value -> put(value?.toString() ?: "") } })
                }
            })

    private fun summaryTab(records: List<RecordEntity>): JSONObject {
        val totals = records.filter { it.deletedAt == null }
            .groupBy { it.category }
            .mapValues { (_, categoryRecords) -> categoryRecords.sumOf(RecordEntity::amountCents) }
        return tab(
            listOf("category", "amountCents", "updatedAt"),
            totals.map { (category, cents) -> listOf(category, cents, nowIso()) }
        )
    }

    private fun post(endpoint: String, body: JSONObject): JSONObject {
        var connection = URL(endpoint).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = false
        connection.requestMethod = "POST"
        connection.connectTimeout = 20_000
        connection.readTimeout = 60_000
        connection.doOutput = true
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

        var code = connection.responseCode
        var redirect = connection.getHeaderField("Location")
        if (code !in 300..399) {
            val response = readResponse(connection, code)
            connection.disconnect()
            return parseResponse(response, code)
        }
        connection.disconnect()
        var redirects = 0
        while (code in 300..399 && !redirect.isNullOrBlank() && redirects < 5) {
            connection = URL(redirect).openConnection() as HttpURLConnection
            connection.instanceFollowRedirects = false
            connection.requestMethod = "GET"
            connection.connectTimeout = 20_000
            connection.readTimeout = 60_000
            code = connection.responseCode
            redirect = connection.getHeaderField("Location")
            redirects++
            if (code !in 300..399 || redirect.isNullOrBlank()) {
                val response = readResponse(connection, code)
                connection.disconnect()
                return parseResponse(response, code)
            }
            connection.disconnect()
        }
        throw IOException("Não foi possível seguir o redirecionamento do Apps Script.")
    }

    private fun readResponse(connection: HttpURLConnection, code: Int): String {
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        return stream?.bufferedReader()?.use { it.readText() }.orEmpty()
    }

    private fun parseResponse(response: String, code: Int): JSONObject {
        if (code !in 200..299) {
            val detail = response.take(240).replace(Regex("\\s+"), " ")
            throw IOException("Apps Script respondeu HTTP $code${detail.takeIf { it.isNotBlank() }?.let { ": $it" } ?: ""}")
        }
        return try {
            JSONObject(response)
        } catch (error: Exception) {
            val looksLikeHtml = response.trimStart().startsWith("<") ||
                response.contains("<!DOCTYPE", ignoreCase = true) ||
                response.contains("<html", ignoreCase = true)
            if (looksLikeHtml) {
                throw IOException(
                    "O Google retornou uma página HTML, não a resposta do script. Confirme que implantou como App da Web, " +
                        "com 'Executar como: eu' e acesso 'Qualquer pessoa', e que informou a URL /exec. " +
                        "Depois, implante uma nova versão e atualize essa URL no app.",
                    error
                )
            }
            throw IOException("Resposta inválida do Apps Script: ${response.take(180)}", error)
        }
    }
}
