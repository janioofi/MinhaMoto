package com.janioofi.minhamoto.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {
    suspend fun export(context: Context, uri: Uri, database: MinhaMotoDatabase) = withContext(Dispatchers.IO) {
        val dao = database.dao()
        val root = JSONObject()
            .put("format", "minha-moto-backup")
            .put("version", 1)
            .put("exportedAt", nowIso())
            .put("vehicles", JSONArray().apply { dao.allVehicles().forEach { put(it.toJson()) } })
            .put("records", JSONArray().apply { dao.allRecordsForSync().forEach { put(it.toJson()) } })
            .put("maintenanceItems", JSONArray().apply { dao.allMaintenanceItems().forEach { put(it.toJson()) } })
            .put("reminders", JSONArray().apply { dao.allReminders().forEach { put(it.toJson()) } })
            .put("attachments", JSONArray().apply { dao.allAttachments().forEach { put(it.toJson()) } })
        context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(root.toString(2)) }
            ?: error("Não foi possível gravar o arquivo de backup.")
    }

    suspend fun restore(context: Context, uri: Uri, database: MinhaMotoDatabase) = withContext(Dispatchers.IO) {
        val content = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: error("Não foi possível ler o arquivo selecionado.")
        val root = JSONObject(content)
        require(root.optString("format") == "minha-moto-backup") { "O arquivo não é um backup Minha Moto válido." }
        require(root.optInt("version") == 1) { "A versão deste backup não é compatível." }
        val vehicles = root.array("vehicles").map { it.toVehicle() }
        val records = root.array("records").map { it.toRecord().copy(syncStatus = "PENDING") }
        val maintenanceItems = root.array("maintenanceItems").map { it.toItem() }
        val reminders = root.array("reminders").map { it.toReminder() }
        val attachments = root.array("attachments").map { it.toAttachment() }
        require(vehicles.isNotEmpty()) { "O backup não contém veículos." }

        database.withTransaction {
            vehicles.forEach { database.dao().restoreVehicle(it) }
            records.forEach { database.dao().insertRecord(it) }
            if (maintenanceItems.isNotEmpty()) database.dao().insertMaintenanceItems(maintenanceItems)
            reminders.forEach { database.dao().insertReminder(it) }
            attachments.forEach { database.dao().insertAttachment(it) }
            database.dao().clearActiveVehicle()
            vehicles.firstOrNull { it.active }?.let { database.dao().activateVehicle(it.id) }
        }
    }

    private fun JSONObject.toVehicle() = VehicleEntity(
        id = getString("id"), make = getString("make"), model = getString("model"),
        manufactureYear = getInt("manufactureYear"), modelYear = getInt("modelYear"),
        currentOdometerKm = optNullableInt("currentOdometerKm"), active = optBoolean("active"),
        createdAt = optString("createdAt", nowIso()), updatedAt = optString("updatedAt", nowIso())
    )

    private fun JSONObject.toRecord() = RecordEntity(
        id = getString("id"), vehicleId = getString("vehicleId"), type = getString("type"),
        category = getString("category"), occurredAt = getString("occurredAt"), odometerKm = getInt("odometerKm"),
        amountCents = getLong("amountCents"), description = getString("description"), notes = optString("notes"),
        fuelType = optNullableString("fuelType"), liters = optNullableDouble("liters"),
        stationName = optNullableString("stationName"), fullTank = optNullableBoolean("fullTank"),
        workshop = optNullableString("workshop"), laborAmountCents = optNullableLong("laborAmountCents"),
        warrantyUntil = optNullableString("warrantyUntil"), nextDueDate = optNullableString("nextDueDate"),
        nextDueOdometerKm = optNullableInt("nextDueOdometerKm"), dueDate = optNullableString("dueDate"),
        paidAt = optNullableString("paidAt"), paymentStatus = optNullableString("paymentStatus"),
        issuer = optNullableString("issuer"), documentNumber = optNullableString("documentNumber"),
        attachmentUri = optNullableString("attachmentUri"), createdAt = optString("createdAt", nowIso()),
        updatedAt = optString("updatedAt", nowIso()), deletedAt = optNullableString("deletedAt"),
        syncStatus = optString("syncStatus", "PENDING")
    )

    private fun JSONObject.toItem() = MaintenanceItemEntity(
        id = getString("id"), recordId = getString("recordId"), description = getString("description"),
        brand = optString("brand"), reference = optString("reference"),
        quantity = optDouble("quantity", 1.0), unitCostCents = getLong("unitCostCents")
    )

    private fun JSONObject.toReminder() = ReminderEntity(
        id = getString("id"), vehicleId = getString("vehicleId"), title = getString("title"),
        description = optString("description"), dueDate = optNullableString("dueDate"),
        dueOdometerKm = optNullableInt("dueOdometerKm"), leadDays = optInt("leadDays"),
        leadKm = optInt("leadKm"), status = optString("status", "FUTURE"),
        createdAt = optString("createdAt", nowIso()), updatedAt = optString("updatedAt", nowIso())
    )

    private fun JSONObject.toAttachment() = AttachmentEntity(
        id = getString("id"), recordId = getString("recordId"), localUri = getString("localUri"),
        driveFileId = optNullableString("driveFileId"), fileName = getString("fileName"),
        mimeType = optString("mimeType", "application/octet-stream"),
        uploadStatus = optString("uploadStatus", "LOCAL")
    )

    private fun VehicleEntity.toJson() = JSONObject()
        .put("id", id).put("make", make).put("model", model)
        .put("manufactureYear", manufactureYear).put("modelYear", modelYear)
        .put("currentOdometerKm", currentOdometerKm).put("active", active)
        .put("createdAt", createdAt).put("updatedAt", updatedAt)

    private fun RecordEntity.toJson() = JSONObject()
        .put("id", id).put("vehicleId", vehicleId).put("type", type).put("category", category)
        .put("occurredAt", occurredAt).put("odometerKm", odometerKm).put("amountCents", amountCents)
        .put("description", description).put("notes", notes).put("fuelType", fuelType)
        .put("liters", liters).put("stationName", stationName).put("fullTank", fullTank)
        .put("workshop", workshop).put("laborAmountCents", laborAmountCents).put("warrantyUntil", warrantyUntil)
        .put("nextDueDate", nextDueDate).put("nextDueOdometerKm", nextDueOdometerKm)
        .put("dueDate", dueDate).put("paidAt", paidAt).put("paymentStatus", paymentStatus)
        .put("issuer", issuer).put("documentNumber", documentNumber).put("attachmentUri", attachmentUri)
        .put("createdAt", createdAt).put("updatedAt", updatedAt).put("deletedAt", deletedAt)
        .put("syncStatus", syncStatus)

    private fun MaintenanceItemEntity.toJson() = JSONObject()
        .put("id", id).put("recordId", recordId).put("description", description)
        .put("brand", brand).put("reference", reference).put("quantity", quantity)
        .put("unitCostCents", unitCostCents)

    private fun ReminderEntity.toJson() = JSONObject()
        .put("id", id).put("vehicleId", vehicleId).put("title", title).put("description", description)
        .put("dueDate", dueDate).put("dueOdometerKm", dueOdometerKm).put("leadDays", leadDays)
        .put("leadKm", leadKm).put("status", status).put("createdAt", createdAt).put("updatedAt", updatedAt)

    private fun AttachmentEntity.toJson() = JSONObject()
        .put("id", id).put("recordId", recordId).put("localUri", localUri).put("driveFileId", driveFileId)
        .put("fileName", fileName).put("mimeType", mimeType).put("uploadStatus", uploadStatus)

    private fun JSONObject.array(name: String): List<JSONObject> {
        val array = optJSONArray(name) ?: JSONArray()
        return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
    }

    private fun JSONObject.optNullableString(name: String): String? =
        if (has(name) && !isNull(name)) optString(name).takeIf { it.isNotBlank() } else null

    private fun JSONObject.optNullableInt(name: String): Int? =
        if (has(name) && !isNull(name)) optInt(name) else null

    private fun JSONObject.optNullableLong(name: String): Long? =
        if (has(name) && !isNull(name)) optLong(name) else null

    private fun JSONObject.optNullableDouble(name: String): Double? =
        if (has(name) && !isNull(name)) optDouble(name) else null

    private fun JSONObject.optNullableBoolean(name: String): Boolean? =
        if (has(name) && !isNull(name)) optBoolean(name) else null
}
