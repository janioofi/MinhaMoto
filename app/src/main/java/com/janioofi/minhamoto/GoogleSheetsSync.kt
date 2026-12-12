package com.janioofi.minhamoto

import android.content.Context
import android.net.Uri
import com.janioofi.minhamoto.data.MinhaMotoDatabase
import com.janioofi.minhamoto.data.MaintenanceItemEntity
import com.janioofi.minhamoto.data.AttachmentEntity
import com.janioofi.minhamoto.data.RecordEntity
import com.janioofi.minhamoto.data.ReminderEntity
import com.janioofi.minhamoto.data.VehicleEntity
import com.janioofi.minhamoto.data.nowIso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.io.IOException

internal class GoogleSheetsSync(
    private val context: Context,
    private val database: MinhaMotoDatabase
) {
    private val dao = database.dao()
    private val sheetNames = listOf(
        "Veiculos", "Lancamentos", "Abastecimentos", "Manutencoes",
        "ItensManutencao", "Despesas", "Lembretes", "Anexos", "Resumo"
    )

    suspend fun sync(token: String, requestedId: String): String = withContext(Dispatchers.IO) {
        require(token.isNotBlank()) { "Token Google ausente." }
        val sheetId = requestedId.ifBlank { storedSheetId() }.ifBlank { createSpreadsheet(token) }
        ensureTabs(token, sheetId)

        var vehicles = dao.allVehicles()
        var records = dao.allRecordsForSync()
        var reminders = dao.allReminders()

        val remoteVehicles = fetchRows(token, sheetId, "Veiculos!A1:I")
        val remoteVehicleMap = remoteVehicles.drop(1).mapNotNull(::vehicleFromRow).associateBy { it.id }
        remoteVehicleMap.values.forEach { cloud ->
            val local = vehicles.firstOrNull { it.id == cloud.id }
            if (local == null) dao.insertVehicle(cloud)
            else if (cloud.updatedAt > local.updatedAt) dao.updateVehicle(cloud)
        }

        val remoteRecords = fetchRows(token, sheetId, "Lancamentos!A1:AA")
        val remoteRecordMap = remoteRecords.drop(1).mapNotNull(::recordFromRow).associateBy { it.id }
        remoteRecordMap.values.forEach { cloud ->
            val local = records.firstOrNull { it.id == cloud.id }
            if (local == null) dao.insertRecord(cloud.copy(syncStatus = "SYNCED"))
            else if (cloud.updatedAt > local.updatedAt) dao.updateRecord(cloud.copy(syncStatus = "SYNCED"))
        }

        val remoteReminders = fetchRows(token, sheetId, "Lembretes!A1:K")
        val remoteReminderMap = remoteReminders.drop(1).mapNotNull(::reminderFromRow).associateBy { it.id }
        val locallyDeletedReminderIds = dao.pendingSyncOperations()
            .filter { it.entity == "reminders" && it.operation == "DELETE" }
            .map { it.entityId }
            .toSet()
        remoteReminderMap.values.forEach { cloud ->
            if (cloud.id in locallyDeletedReminderIds) return@forEach
            val local = reminders.firstOrNull { it.id == cloud.id }
            if (local == null || cloud.updatedAt > local.updatedAt) dao.insertReminder(cloud)
        }

        val knownItemIds = dao.allMaintenanceItems().map { it.id }.toSet()
        val remoteItems = fetchRows(token, sheetId, "ItensManutencao!A1:G")
            .drop(1).mapNotNull(::maintenanceItemFromRow)
            .filterNot { it.id in knownItemIds }
        if (remoteItems.isNotEmpty()) dao.insertMaintenanceItems(remoteItems)

        val knownAttachmentIds = dao.allAttachments().map { it.id }.toSet()
        val remoteAttachments = fetchRows(token, sheetId, "Anexos!A1:G")
            .drop(1).mapNotNull(::attachmentFromRow)
            .filterNot { it.id in knownAttachmentIds }
            .filter { it.driveFileId != null }
        remoteAttachments.forEach { attachment ->
            if (dao.record(attachment.recordId) != null) dao.insertAttachment(attachment)
        }

        vehicles = dao.allVehicles()
        records = dao.allRecordsForSync()
        reminders = dao.allReminders()

        dao.allAttachments().filter { it.driveFileId == null }.forEach { attachment ->
            val driveId = uploadAttachment(token, attachment)
            dao.updateAttachment(attachment.copy(driveFileId = driveId, uploadStatus = "SYNCED"))
        }

        replaceValues(token, sheetId, "Veiculos", vehicleRows(vehicles))
        replaceValues(token, sheetId, "Lancamentos", recordRows(records))
        replaceValues(token, sheetId, "Abastecimentos", fuelRows(records))
        replaceValues(token, sheetId, "Manutencoes", maintenanceRows(records))
        replaceValues(token, sheetId, "ItensManutencao", itemRows(dao.allMaintenanceItems()))
        replaceValues(token, sheetId, "Despesas", expenseRows(records))
        replaceValues(token, sheetId, "Lembretes", reminderRows(reminders))
        replaceValues(token, sheetId, "Anexos", attachmentRows(dao.allAttachments()))
        replaceValues(token, sheetId, "Resumo", summaryRows(records))
        dao.markRecordsSynced()
        dao.completePendingSyncOperations()
        storeSheetId(sheetId)
        sheetId
    }

    private fun storedSheetId(): String =
        context.getSharedPreferences("cloud", Context.MODE_PRIVATE).getString("sheet_id", "").orEmpty()

    private fun storeSheetId(id: String) {
        context.getSharedPreferences("cloud", Context.MODE_PRIVATE).edit().putString("sheet_id", id).apply()
    }

    private fun createSpreadsheet(token: String): String {
        val body = JSONObject().put("properties", JSONObject().put("title", "Minha Moto"))
            .put("sheets", JSONArray().apply {
                sheetNames.forEach { name ->
                    put(JSONObject().put("properties", JSONObject().put("title", name)))
                }
            })
        val response = request(token, "POST", "https://sheets.googleapis.com/v4/spreadsheets", body)
        return response.getString("spreadsheetId")
    }

    private fun ensureTabs(token: String, spreadsheetId: String) {
        val url = "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId?fields=sheets.properties.title"
        val data = request(token, "GET", url)
        val existing = data.optJSONArray("sheets") ?: JSONArray()
        val names = (0 until existing.length()).mapNotNull { index ->
            existing.optJSONObject(index)?.optJSONObject("properties")?.optString("title")
        }.toSet()
        val missing = sheetNames.filterNot(names::contains)
        if (missing.isNotEmpty()) {
            val requests = JSONArray().apply {
                missing.forEach { name ->
                    put(JSONObject().put("addSheet", JSONObject().put("properties", JSONObject().put("title", name))))
                }
            }
            request(token, "POST", "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId:batchUpdate",
                JSONObject().put("requests", requests))
        }
    }

    private fun fetchRows(token: String, spreadsheetId: String, range: String): List<List<String>> {
        val encoded = URLEncoder.encode(range, Charsets.UTF_8.name())
        val json = request(token, "GET", "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values/$encoded")
        val values = json.optJSONArray("values") ?: return emptyList()
        return (0 until values.length()).map { rowIndex ->
            val row = values.optJSONArray(rowIndex) ?: JSONArray()
            (0 until row.length()).map { colIndex -> row.optString(colIndex) }
        }
    }

    private fun replaceValues(token: String, spreadsheetId: String, tab: String, rows: List<List<Any?>>) {
        request(token, "POST", "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values/$tab!A:AZ:clear", JSONObject())
        val values = JSONArray().apply {
            rows.forEach { row ->
                put(JSONArray().apply { row.forEach { value -> put(value?.toString() ?: "") } })
            }
        }
        val encoded = URLEncoder.encode("$tab!A1", Charsets.UTF_8.name())
        request(
            token,
            "PUT",
            "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values/$encoded?valueInputOption=RAW",
            JSONObject().put("majorDimension", "ROWS").put("values", values)
        )
    }

    private fun vehicleRows(vehicles: List<VehicleEntity>) = listOf(
        listOf("id", "make", "model", "manufactureYear", "modelYear", "currentOdometerKm", "active", "createdAt", "updatedAt")
    ) + vehicles.map {
        listOf(it.id, it.make, it.model, it.manufactureYear, it.modelYear, it.currentOdometerKm, it.active, it.createdAt, it.updatedAt)
    }

    private fun recordRows(records: List<RecordEntity>) = listOf(
        listOf("id", "vehicleId", "type", "category", "occurredAt", "odometerKm", "amountCents", "description", "notes",
            "fuelType", "liters", "stationName", "fullTank", "workshop", "laborAmountCents", "warrantyUntil",
            "nextDueDate", "nextDueOdometerKm", "dueDate", "paidAt", "paymentStatus", "issuer", "documentNumber",
            "attachmentUri", "createdAt", "updatedAt", "deletedAt")
    ) + records.map {
        listOf(it.id, it.vehicleId, it.type, it.category, it.occurredAt, it.odometerKm, it.amountCents,
            it.description, it.notes, it.fuelType, it.liters, it.stationName, it.fullTank, it.workshop,
            it.laborAmountCents, it.warrantyUntil, it.nextDueDate, it.nextDueOdometerKm, it.dueDate,
            it.paidAt, it.paymentStatus, it.issuer, it.documentNumber, "", it.createdAt,
            it.updatedAt, it.deletedAt)
    }

    private fun fuelRows(records: List<RecordEntity>) = listOf(listOf("recordId", "fuelType", "liters", "stationName", "fullTank")) +
        records.filter { it.type == "FUEL" }.map { listOf(it.id, it.fuelType, it.liters, it.stationName, it.fullTank) }

    private fun maintenanceRows(records: List<RecordEntity>) = listOf(
        listOf("recordId", "workshop", "laborAmountCents", "warrantyUntil", "nextDueDate", "nextDueOdometerKm")
    ) + records.filter { it.type == "MAINTENANCE" }.map {
        listOf(it.id, it.workshop, it.laborAmountCents, it.warrantyUntil, it.nextDueDate, it.nextDueOdometerKm)
    }

    private fun itemRows(items: List<com.janioofi.minhamoto.data.MaintenanceItemEntity>) = listOf(
        listOf("id", "recordId", "description", "brand", "reference", "quantity", "unitCostCents")
    ) + items.map { listOf(it.id, it.recordId, it.description, it.brand, it.reference, it.quantity, it.unitCostCents) }

    private fun expenseRows(records: List<RecordEntity>) = listOf(
        listOf("recordId", "dueDate", "paidAt", "paymentStatus", "issuer", "documentNumber")
    ) + records.filter { it.type == "EXPENSE" }.map {
        listOf(it.id, it.dueDate, it.paidAt, it.paymentStatus, it.issuer, it.documentNumber)
    }

    private fun reminderRows(reminders: List<ReminderEntity>) = listOf(
        listOf("id", "vehicleId", "title", "description", "dueDate", "dueOdometerKm", "leadDays", "leadKm", "status", "createdAt", "updatedAt")
    ) + reminders.map {
        listOf(it.id, it.vehicleId, it.title, it.description, it.dueDate, it.dueOdometerKm, it.leadDays, it.leadKm, it.status, it.createdAt, it.updatedAt)
    }

    private fun attachmentRows(attachments: List<com.janioofi.minhamoto.data.AttachmentEntity>) = listOf(
        listOf("id", "recordId", "localUri", "driveFileId", "fileName", "mimeType", "uploadStatus")
    ) + attachments.map { listOf(it.id, it.recordId, "", it.driveFileId, it.fileName, it.mimeType, it.uploadStatus) }

    private fun summaryRows(records: List<RecordEntity>): List<List<Any?>> {
        val totals = records.filter { it.deletedAt == null }.groupBy { it.category }.mapValues { it.value.sumOf(RecordEntity::amountCents) }
        return listOf(listOf("category", "amountCents", "updatedAt")) +
            totals.map { (category, cents) -> listOf(category, cents, nowIso()) }
    }

    private fun uploadAttachment(token: String, attachment: com.janioofi.minhamoto.data.AttachmentEntity): String {
        val boundary = "MinhaMoto${System.currentTimeMillis()}"
        val connection = URL("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id")
            .openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.connectTimeout = 20_000
        connection.readTimeout = 60_000
        connection.doOutput = true
        connection.setChunkedStreamingMode(8192)
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.setRequestProperty("Content-Type", "multipart/related; boundary=$boundary")
        val metadata = JSONObject().put("name", attachment.fileName)
            .put("appProperties", JSONObject().put("minhaMotoRecordId", attachment.recordId))
        connection.outputStream.use { output ->
            output.write("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n".toByteArray())
            output.write(metadata.toString().toByteArray(Charsets.UTF_8))
            output.write("\r\n--$boundary\r\nContent-Type: ${attachment.mimeType}\r\n\r\n".toByteArray())
            val input = context.contentResolver.openInputStream(Uri.parse(attachment.localUri))
                ?: error("Não foi possível ler o comprovante ${attachment.fileName}.")
            input.use { it.copyTo(output) }
            output.write("\r\n--$boundary--".toByteArray())
        }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        connection.disconnect()
        if (code !in 200..299) throw IOException("Falha ao enviar comprovante ao Drive (HTTP $code): $text")
        return JSONObject(text).getString("id")
    }

    private fun vehicleFromRow(row: List<String>): VehicleEntity? = runCatching {
        VehicleEntity(
            id = row.getOrElse(0) { "" }, make = row.getOrElse(1) { "" }, model = row.getOrElse(2) { "" },
            manufactureYear = row.getOrElse(3) { "0" }.toInt(), modelYear = row.getOrElse(4) { "0" }.toInt(),
            currentOdometerKm = row.getOrNull(5)?.toIntOrNull(), active = row.getOrNull(6).toBoolean(),
            createdAt = row.getOrElse(7) { nowIso() }, updatedAt = row.getOrElse(8) { nowIso() }
        ).takeIf { it.id.isNotBlank() && it.make.isNotBlank() && it.model.isNotBlank() }
    }.getOrNull()

    private fun recordFromRow(row: List<String>): RecordEntity? = runCatching {
        RecordEntity(
            id = row[0], vehicleId = row[1], type = row[2], category = row[3], occurredAt = row[4],
            odometerKm = row[5].toInt(), amountCents = row[6].toLong(), description = row[7], notes = row.getOrElse(8) { "" },
            fuelType = row.getOrNull(9).blankToNull(), liters = row.getOrNull(10)?.toDoubleOrNull(),
            stationName = row.getOrNull(11).blankToNull(), fullTank = row.getOrNull(12)?.let { it.equals("true", true) },
            workshop = row.getOrNull(13).blankToNull(), laborAmountCents = row.getOrNull(14)?.toLongOrNull(),
            warrantyUntil = row.getOrNull(15).blankToNull(), nextDueDate = row.getOrNull(16).blankToNull(),
            nextDueOdometerKm = row.getOrNull(17)?.toIntOrNull(), dueDate = row.getOrNull(18).blankToNull(),
            paidAt = row.getOrNull(19).blankToNull(), paymentStatus = row.getOrNull(20).blankToNull(),
            issuer = row.getOrNull(21).blankToNull(), documentNumber = row.getOrNull(22).blankToNull(),
            attachmentUri = row.getOrNull(23).blankToNull(), createdAt = row.getOrElse(24) { nowIso() },
            updatedAt = row.getOrElse(25) { nowIso() }, deletedAt = row.getOrNull(26).blankToNull(), syncStatus = "SYNCED"
        ).takeIf { it.id.isNotBlank() && it.vehicleId.isNotBlank() }
    }.getOrNull()

    private fun reminderFromRow(row: List<String>): ReminderEntity? = runCatching {
        ReminderEntity(
            id = row[0], vehicleId = row[1], title = row[2], description = row.getOrElse(3) { "" },
            dueDate = row.getOrNull(4).blankToNull(), dueOdometerKm = row.getOrNull(5)?.toIntOrNull(),
            leadDays = row.getOrNull(6)?.toIntOrNull() ?: 0, leadKm = row.getOrNull(7)?.toIntOrNull() ?: 0,
            status = row.getOrElse(8) { "FUTURE" }, createdAt = row.getOrElse(9) { nowIso() },
            updatedAt = row.getOrElse(10) { row.getOrElse(9) { nowIso() } }
        )
    }.getOrNull()

    private fun maintenanceItemFromRow(row: List<String>): MaintenanceItemEntity? = runCatching {
        MaintenanceItemEntity(
            id = row[0],
            recordId = row[1],
            description = row[2],
            brand = row.getOrElse(3) { "" },
            reference = row.getOrElse(4) { "" },
            quantity = row.getOrElse(5) { "1" }.toDouble(),
            unitCostCents = row.getOrElse(6) { "0" }.toLong()
        )
    }.getOrNull()

    private fun attachmentFromRow(row: List<String>): AttachmentEntity? = runCatching {
        AttachmentEntity(
            id = row[0],
            recordId = row[1],
            localUri = "",
            driveFileId = row.getOrNull(3).blankToNull(),
            fileName = row.getOrElse(4) { "comprovante" },
            mimeType = row.getOrElse(5) { "application/octet-stream" },
            uploadStatus = row.getOrElse(6) { "SYNCED" }
        )
    }.getOrNull()

    private fun String?.blankToNull(): String? = this?.takeIf { it.isNotBlank() }

    private fun request(token: String, method: String, url: String, body: JSONObject? = null): JSONObject {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = method
        connection.connectTimeout = 20_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.setRequestProperty("Accept", "application/json")
        if (body != null) {
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        connection.disconnect()
        if (code !in 200..299) {
            val detail = runCatching { JSONObject(responseText).optJSONObject("error")?.optString("message") }.getOrNull()
            throw IOException("Google Sheets respondeu HTTP $code${detail?.takeIf { it.isNotBlank() }?.let { ": $it" } ?: ""}")
        }
        return if (responseText.isBlank()) JSONObject() else JSONObject(responseText)
    }
}
