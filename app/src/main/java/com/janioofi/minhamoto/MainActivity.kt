package com.janioofi.minhamoto

import android.app.Activity
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.provider.OpenableColumns
import android.os.Build
import android.os.Bundle
import android.net.NetworkCapabilities
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.room.withTransaction
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import org.json.JSONObject
import com.janioofi.minhamoto.data.MaintenanceItemEntity
import com.janioofi.minhamoto.data.BackupManager
import com.janioofi.minhamoto.data.MinhaMotoDatabase
import com.janioofi.minhamoto.data.RecordEntity
import com.janioofi.minhamoto.data.ReminderEntity
import com.janioofi.minhamoto.data.SyncOperationEntity
import com.janioofi.minhamoto.data.VehicleEntity
import com.janioofi.minhamoto.data.nowIso
import com.janioofi.minhamoto.data.selectVehicle
import com.janioofi.minhamoto.domain.VehicleCalculations
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeParseException
import java.time.format.DateTimeFormatter
import java.util.UUID

private val Graphite = Color(0xFF0B1118)
private val Surface: Color
    @Composable get() = MaterialTheme.colorScheme.surface
private val SurfaceRaised: Color
    @Composable get() = MaterialTheme.colorScheme.surfaceVariant
private val Green = Color(0xFF00D875)
private val Muted: Color
    @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { MinhaMotoApp(MinhaMotoDatabase.get(applicationContext)) }
    }
}

private enum class Page(val title: String, val icon: ImageVector) {
    Dashboard("Início", Icons.Filled.Home),
    Fuel("Abastecimento", Icons.Filled.LocalGasStation),
    Maintenance("Manutenção", Icons.Filled.Build),
    Expenses("Despesas", Icons.AutoMirrored.Filled.ReceiptLong),
    More("Mais", Icons.Filled.MoreHoriz),
    History("Histórico", Icons.AutoMirrored.Filled.List),
    Reports("Relatórios", Icons.AutoMirrored.Filled.ShowChart),
    Reminders("Lembretes", Icons.Filled.CalendarMonth),
    Settings("Configurações", Icons.Filled.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MinhaMotoApp(database: MinhaMotoDatabase) {
    val dao = database.dao()
    val context = LocalContext.current
    val activity = context as Activity
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val vehicles by dao.observeVehicles().collectAsState(initial = emptyList())
    var page by remember { mutableStateOf(Page.Dashboard) }
    var editing by remember { mutableStateOf<RecordEntity?>(null) }
    var connected by remember { mutableStateOf(false) }
    var accessToken by remember { mutableStateOf<String?>(null) }
    var syncMessage by remember {
        mutableStateOf(context.getSharedPreferences("cloud", 0).getString("sync_status", "Ainda não sincronizado") ?: "Ainda não sincronizado")
    }
    var sheetId by remember { mutableStateOf(context.getSharedPreferences("cloud", 0).getString("sheet_id", "") ?: "") }
    var scriptUrl by remember { mutableStateOf(context.getSharedPreferences("cloud", 0).getString("apps_script_url", "") ?: "") }
    var scriptToken by remember { mutableStateOf(context.getSharedPreferences("cloud", 0).getString("apps_script_token", "") ?: "") }
    var darkTheme by remember {
        mutableStateOf(context.getSharedPreferences("preferences", Context.MODE_PRIVATE).getBoolean("dark_theme", true))
    }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) scope.launch { snackbar.showSnackbar("Notificações desativadas. Você pode ativá-las nas configurações do Android.") }
    }

    LaunchedEffect(Unit) {
        ReminderNotifications.schedule(context)
        SyncWorker.schedulePeriodic(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    LaunchedEffect(Unit) {
        if (dao.allVehicles().isEmpty()) {
            dao.insertVehicle(
                VehicleEntity(
                    make = "Yamaha",
                    model = "Factor 150",
                    manufactureYear = 2023,
                    modelYear = 2023,
                    active = true
                )
            )
        }
    }
    LaunchedEffect(vehicles) {
        if (vehicles.isNotEmpty() && vehicles.none { it.active }) database.selectVehicle(vehicles.first().id)
    }
    val vehicle = vehicles.firstOrNull { it.active } ?: vehicles.firstOrNull()
    val recordsFlow = remember(vehicle?.id) {
        vehicle?.let { dao.observeRecords(it.id) }
    }
    val records = recordsFlow?.collectAsState(initial = emptyList())?.value.orEmpty()
    val remindersFlow = remember(vehicle?.id) { vehicle?.let { dao.observeReminders(it.id) } }
    val reminders = remindersFlow?.collectAsState(initial = emptyList())?.value.orEmpty()

    val authLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        try {
            val authResult = Identity.getAuthorizationClient(activity)
                .getAuthorizationResultFromIntent(result.data)
            accessToken = authResult.accessToken
            connected = !authResult.accessToken.isNullOrBlank()
            syncMessage = if (connected) "Conta Google conectada" else "A autorização não retornou um token."
            if (connected) SyncWorker.schedule(context)
        } catch (error: Exception) {
            scope.launch { snackbar.showSnackbar("Falha na autorização Google: ${error.message ?: "erro desconhecido"}") }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            runCatching { exportCsv(context, uri, records) }
                .onSuccess { snackbar.showSnackbar("CSV exportado com sucesso.") }
                .onFailure { snackbar.showSnackbar("Não foi possível exportar: ${it.message}") }
        }
    }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) scope.launch {
            runCatching { exportPdf(context, uri, records) }
                .onSuccess { snackbar.showSnackbar("PDF exportado com sucesso.") }
                .onFailure { snackbar.showSnackbar("Não foi possível exportar: ${it.message}") }
        }
    }
    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            runCatching { BackupManager.export(context, uri, database) }
                .onSuccess { snackbar.showSnackbar("Backup exportado com sucesso.") }
                .onFailure { snackbar.showSnackbar("Falha ao exportar backup: ${it.message}") }
        }
    }
    val backupRestoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching { BackupManager.restore(context, uri, database) }
                .onSuccess {
                    SyncWorker.schedule(context)
                    snackbar.showSnackbar("Backup restaurado. Os dados existentes com o mesmo ID foram atualizados.")
                }
                .onFailure { snackbar.showSnackbar("Falha ao restaurar backup: ${it.message}") }
        }
    }

    val showMessage: (String) -> Unit = { text -> scope.launch { snackbar.showSnackbar(text) } }
    val connectGoogle = {
        Identity.getAuthorizationClient(activity).authorize(googleAuthorizationRequest())
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    authLauncher.launch(IntentSenderRequest.Builder(result.pendingIntent!!.intentSender).build())
                } else {
                    accessToken = result.accessToken
                    connected = !result.accessToken.isNullOrBlank()
                    syncMessage = if (connected) "Conta Google conectada" else "A autorização não retornou um token."
                    if (connected) SyncWorker.schedule(context)
                }
            }
            .addOnFailureListener { error ->
                showMessage("Falha ao iniciar a autorização Google: ${error.message ?: "erro desconhecido"}")
            }
        Unit
    }
    val syncGoogle = {
        val token = accessToken
        if (token == null) {
            showMessage("Conecte uma conta Google antes de sincronizar.")
        } else if (!isNetworkConnected(context)) {
            SyncWorker.schedule(context)
            syncMessage = "Aguardando conexão para sincronizar"
            showMessage("Sem conexão. A sincronização ficou na fila.")
        } else {
            syncMessage = "Sincronizando…"
            scope.launch {
                try {
                    val syncedSheetId = withContext(Dispatchers.IO) {
                        GoogleSheetsSync(context, database).sync(token, sheetId)
                    }
                    sheetId = syncedSheetId
                    syncMessage = "Sincronizado com sucesso"
                    context.getSharedPreferences("cloud", 0).edit().putString("sync_status", syncMessage).apply()
                    showMessage("Dados sincronizados com Google Sheets.")
                } catch (error: Exception) {
                    syncMessage = "Erro de sincronização"
                    context.getSharedPreferences("cloud", 0).edit().putString("sync_status", syncMessage).apply()
                    SyncWorker.schedule(context)
                    showMessage("Falha na sincronização: ${error.message ?: "erro desconhecido"}")
                }
            }
        }
        Unit
    }
    val publishAppsScript = {
        if (scriptUrl.isBlank() || scriptToken.isBlank() || sheetId.isBlank()) {
            showMessage("Informe o endereço do Apps Script, a chave de acesso e o ID da planilha.")
        } else if (!isNetworkConnected(context)) {
            syncMessage = "Aguardando conexão para publicar"
            SyncWorker.schedule(context)
            showMessage("Sem conexão. A publicação ficou na fila.")
        } else {
            syncMessage = "Publicando na planilha…"
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        AppsScriptSync(database).sync(scriptUrl, scriptToken, sheetId)
                    }
                    syncMessage = "Publicado na planilha com sucesso"
                    context.getSharedPreferences("cloud", 0).edit().putString("sync_status", syncMessage).apply()
                    showMessage("Dados publicados na planilha.")
                } catch (error: Exception) {
                    syncMessage = "Falha ao publicar"
                    context.getSharedPreferences("cloud", 0).edit().putString("sync_status", syncMessage).apply()
                    if (error is java.io.IOException) SyncWorker.schedule(context)
                    showMessage("Falha ao publicar: ${error.message ?: "erro desconhecido"}")
                }
            }
        }
        Unit
    }
    val queueOrSync: () -> Unit = {
        if (scriptUrl.isNotBlank()) publishAppsScript()
        else if (accessToken != null && isNetworkConnected(context)) syncGoogle()
        else SyncWorker.schedule(context)
        Unit
    }

    LaunchedEffect(vehicles.isNotEmpty()) {
        if (vehicles.isEmpty()) return@LaunchedEffect
        if (scriptUrl.isNotBlank()) {
            if (scriptToken.isNotBlank() && sheetId.isNotBlank() && isNetworkConnected(context)) {
                try {
                    sheetId = withContext(Dispatchers.IO) {
                        AppsScriptSync(database).sync(scriptUrl, scriptToken, sheetId)
                    }
                    syncMessage = "Publicado na planilha com sucesso"
                    context.getSharedPreferences("cloud", 0).edit().putString("sync_status", syncMessage).apply()
                } catch (error: Exception) {
                    syncMessage = "Publicação pendente: ${error.message ?: "erro"}"
                    SyncWorker.schedule(context)
                }
            } else {
                SyncWorker.schedule(context)
            }
            return@LaunchedEffect
        }
        Identity.getAuthorizationClient(activity).authorize(googleAuthorizationRequest())
            .addOnSuccessListener { result ->
                if (!result.hasResolution() && !result.accessToken.isNullOrBlank()) {
                    val token = result.accessToken!!
                    accessToken = token
                    connected = true
                    if (isNetworkConnected(context)) scope.launch {
                        try {
                            sheetId = withContext(Dispatchers.IO) {
                                GoogleSheetsSync(context, database).sync(token, sheetId)
                            }
                            syncMessage = "Sincronizado com sucesso"
                        } catch (error: Exception) {
                            syncMessage = "Sincronização pendente: ${error.message ?: "erro"}"
                            SyncWorker.schedule(context)
                        }
                    }
                    else SyncWorker.schedule(context)
                }
            }
    }

    MaterialTheme(
        colorScheme = if (darkTheme) darkColorScheme(
            primary = Green, onPrimary = Graphite, secondary = Color(0xFF54C9A1),
            background = Graphite, surface = Color(0xFF151F2A), surfaceVariant = Color(0xFF1B2936),
            onSurface = Color(0xFFF2F5F7), onSurfaceVariant = Color(0xFF9BAAB8)
        ) else lightColorScheme(
            primary = Color(0xFF008A4A),
            secondary = Color(0xFF23765A),
            surface = Color.White,
            surfaceVariant = Color(0xFFE7EEEA),
            onSurface = Color(0xFF17211B),
            onSurfaceVariant = Color(0xFF59665F),
            background = Color(0xFFF4F7F5)
        )
    ) {
        Scaffold(
            containerColor = if (darkTheme) Graphite else Color(0xFFF4F7F5),
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                Row(
                    Modifier.fillMaxWidth().background(if (darkTheme) Graphite else Color(0xFFF4F7F5))
                        .statusBarsPadding().padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (page == Page.Dashboard) {
                        Icon(Icons.Filled.TwoWheeler, null, tint = Green, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Minha Moto", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    } else {
                        IconButton(onClick = { page = Page.Dashboard }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar")
                        }
                        Text(page.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { page = Page.Reminders }) {
                        Icon(Icons.Filled.NotificationsNone, "Lembretes")
                    }
                }
            },
            bottomBar = {
                NavigationBar(containerColor = if (darkTheme) Color(0xFF101821) else Color.White, windowInsets = WindowInsets.navigationBars) {
                    listOf(Page.Dashboard, Page.Fuel, Page.Maintenance, Page.Expenses, Page.More).forEach { item ->
                        NavigationBarItem(
                            selected = page == item || (item == Page.More && page in listOf(Page.History, Page.Reports, Page.Reminders, Page.Settings)),
                            onClick = { page = item },
                            icon = { Icon(item.icon, item.title) },
                            label = { Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (page) {
                    Page.Dashboard -> if (vehicle != null) DashboardScreen(vehicle, records, reminders,
                        onAddFuel = { editing = null; page = Page.Fuel }, onNavigate = { page = it },
                        onVehicle = { page = Page.Settings }, onReminder = { page = Page.Reminders })
                    else LoadingScreen()
                    Page.Fuel, Page.Maintenance, Page.Expenses -> if (vehicle != null) {
                        val type = when (page) {
                            Page.Fuel -> "FUEL"
                            Page.Maintenance -> "MAINTENANCE"
                            else -> "EXPENSE"
                        }
                        RecordEditor(
                            type = editing?.type ?: type,
                            vehicle = vehicle,
                            initial = editing,
                            database = database,
                            onCancel = { editing = null; page = Page.Dashboard },
                            onSaved = { message ->
                                editing = null
                                page = Page.Dashboard
                                showMessage(message)
                                queueOrSync()
                            }
                        )
                    }
                    Page.History -> if (vehicle != null) HistoryScreen(
                        records = records,
                        onEdit = { editing = it; page = pageForType(it.type) },
                        onDelete = { record ->
                            scope.launch {
                                val now = nowIso()
                                dao.softDeleteRecord(record.id, now)
                                dao.enqueue(SyncOperationEntity(
                                    entity = "record", entityId = record.id, operation = "DELETE",
                                    payload = JSONObject().put("id", record.id).put("deletedAt", now).toString()
                                ))
                                queueOrSync()
                                showMessage("Lançamento removido do histórico.")
                            }
                        }
                    )
                    Page.Reminders -> if (vehicle != null) ReminderScreen(
                        vehicle = vehicle, reminders = reminders, dao = dao, onMessage = showMessage,
                        onDataChanged = queueOrSync
                    )
                    Page.Reports -> ReportsScreen(records, onCsv = { exportLauncher.launch("minha-moto-relatorio.csv") },
                        onPdf = { pdfLauncher.launch("minha-moto-relatorio.pdf") })
                    Page.Settings -> SettingsScreen(
                        vehicles = vehicles,
                        connected = connected,
                        syncMessage = syncMessage,
                        sheetId = sheetId,
                        onSheetIdChange = { sheetId = it; context.getSharedPreferences("cloud", 0).edit().putString("sheet_id", it).apply() },
                        scriptUrl = scriptUrl,
                        scriptToken = scriptToken,
                        onScriptUrlChange = {
                            scriptUrl = it.trim()
                            context.getSharedPreferences("cloud", 0).edit().putString("apps_script_url", scriptUrl).apply()
                        },
                        onScriptTokenChange = {
                            scriptToken = it
                            context.getSharedPreferences("cloud", 0).edit().putString("apps_script_token", it).apply()
                        },
                        onClearCloudSettings = {
                            scriptUrl = ""
                            scriptToken = ""
                            sheetId = ""
                            context.getSharedPreferences("cloud", 0).edit()
                                .remove("apps_script_url")
                                .remove("apps_script_token")
                                .remove("sheet_id")
                                .apply()
                        },
                        onConnect = connectGoogle,
                        onSync = syncGoogle,
                        onPublishAppsScript = publishAppsScript,
                        onSelectVehicle = { id -> scope.launch {
                            database.selectVehicle(id)
                            dao.enqueue(SyncOperationEntity(
                                entity = "vehicle", entityId = id, operation = "UPDATE_ACTIVE",
                                payload = JSONObject().put("id", id).put("active", true).toString()
                            ))
                            queueOrSync()
                        } },
                        onSaveVehicle = { saved -> scope.launch {
                            if (dao.vehicle(saved.id) == null) dao.insertVehicle(saved) else dao.updateVehicle(saved.copy(updatedAt = nowIso()))
                            if (vehicles.none { it.active }) database.selectVehicle(saved.id)
                            dao.enqueue(SyncOperationEntity(
                                entity = "vehicle", entityId = saved.id, operation = "UPSERT",
                                payload = JSONObject().put("id", saved.id).put("updatedAt", nowIso()).toString()
                            ))
                            queueOrSync()
                            showMessage("Veículo salvo.")
                        } },
                        onMessage = showMessage,
                        darkTheme = darkTheme,
                        onDarkThemeChange = {
                            darkTheme = it
                            context.getSharedPreferences("preferences", Context.MODE_PRIVATE)
                                .edit().putBoolean("dark_theme", it).apply()
                        },
                        onBackupExport = { backupExportLauncher.launch("minha-moto-backup.json") },
                        onBackupRestore = { backupRestoreLauncher.launch(arrayOf("application/json")) }
                    )
                    Page.More -> MoreScreen(onNavigate = { page = it })
                }
            }
        }
    }
}

@Composable
private fun DashboardScreen(
    vehicle: VehicleEntity,
    records: List<RecordEntity>,
    reminders: List<ReminderEntity>,
    onAddFuel: () -> Unit,
    onNavigate: (Page) -> Unit,
    onVehicle: () -> Unit,
    onReminder: () -> Unit
) {
    val month = LocalDate.now().toString().take(7)
    val thisMonth = records.filter { it.occurredAt.startsWith(month) }.sumOf { it.amountCents }
    val currentYear = LocalDate.now().year.toString()
    val thisYear = records.filter { it.occurredAt.startsWith(currentYear) }.sumOf { it.amountCents }
    val odometer = maxOf(vehicle.currentOdometerKm ?: 0, records.maxOfOrNull { it.odometerKm } ?: 0)
    val consumption = VehicleCalculations.averageFuelConsumption(records)
    val costPerKm = VehicleCalculations.costPerKm(records)
    val categories = records.groupBy { it.category }.mapValues { entry -> entry.value.sumOf { it.amountCents } }
    val nextReminders = reminders.filter { it.status != "DONE" }.take(3)

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(onClick = onVehicle, colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(22.dp)) {
                Row(
                    Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF233443), Color(0xFF101820))))
                        .padding(18.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.TwoWheeler, null, tint = Green, modifier = Modifier.size(54.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("VEÍCULO ATIVO", color = Green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("${vehicle.make} ${vehicle.model}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("${vehicle.manufactureYear} / ${vehicle.modelYear}", color = Muted)
                        Text(if (odometer == 0) "Hodômetro não informado" else "${odometer} km", color = Muted, fontSize = 12.sp)
                    }
                    Icon(Icons.Filled.Edit, "Editar veículo", tint = Muted)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF064B33)), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text("Gastos do mês", color = Color(0xFFC9F7DF), fontSize = 14.sp)
                    Text(money(thisMonth), color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                    Text("${records.size} lançamentos · ano ${money(thisYear)}", color = Color(0xFFA8D8C1), fontSize = 12.sp)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard(Modifier.weight(1f), Icons.Filled.LocalGasStation, "Consumo médio",
                    consumption?.let { "%.1f km/L".format(it) } ?: "Dados insuficientes")
                MetricCard(Modifier.weight(1f), Icons.AutoMirrored.Filled.DirectionsBike, "Custo por km",
                    costPerKm?.let { "R$ %.2f".format(it) } ?: "Dados insuficientes")
            }
        }
        item {
            SectionHeading("Próximos lembretes", "Ver todos") { onReminder() }
            Spacer(Modifier.height(6.dp))
            if (nextReminders.isEmpty()) {
                DataCard("Nenhum lembrete ativo", "Cadastre vencimentos ou manutenções para receber alertas.", Icons.Filled.CalendarMonth)
            } else nextReminders.forEach { reminder ->
                Text("${reminder.title} · ${reminder.dueDate ?: "${reminder.dueOdometerKm} km"}", color = Color.White, modifier = Modifier.padding(vertical = 5.dp))
            }
        }
        item {
            SectionHeading("Gastos por categoria")
            Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (categories.isEmpty()) Text("Os totais aparecerão após os primeiros lançamentos.", color = Muted)
                    categories.toList().sortedByDescending { it.second }.forEach { (category, cents) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(category, Modifier.weight(1f))
                            Text(money(cents), color = Green, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        item {
            Button(onClick = onAddFuel, modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Graphite)) {
                Icon(Icons.Filled.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Registrar abastecimento", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun RecordEditor(
    type: String,
    vehicle: VehicleEntity,
    initial: RecordEntity?,
    database: MinhaMotoDatabase,
    onCancel: () -> Unit,
    onSaved: (String) -> Unit
) {
    val dao = database.dao()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var date by remember(initial?.id) { mutableStateOf(initial?.occurredAt?.take(10) ?: LocalDate.now().toString()) }
    var time by remember(initial?.id) {
        mutableStateOf(
            initial?.occurredAt?.takeIf { it.contains('T') }?.substringAfter('T')?.take(5)
                ?: LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        )
    }
    var odometer by remember(initial?.id) { mutableStateOf(initial?.odometerKm?.toString() ?: "") }
    var category by remember(initial?.id) { mutableStateOf(initial?.category ?: when (type) {
        "FUEL" -> "Combustível"
        "MAINTENANCE" -> "Revisão geral"
        else -> "Outros"
    }) }
    var description by remember(initial?.id) { mutableStateOf(initial?.description ?: "") }
    var amount by remember(initial?.id) { mutableStateOf(initial?.amountCents?.let { centsToInput(it) } ?: "") }
    var notes by remember(initial?.id) { mutableStateOf(initial?.notes ?: "") }
    var fuelType by remember(initial?.id) { mutableStateOf(initial?.fuelType ?: "Gasolina comum") }
    var liters by remember(initial?.id) { mutableStateOf(initial?.liters?.toString() ?: "") }
    var station by remember(initial?.id) { mutableStateOf(initial?.stationName ?: "") }
    var fullTank by remember(initial?.id) { mutableStateOf(initial?.fullTank ?: true) }
    var workshop by remember(initial?.id) { mutableStateOf(initial?.workshop ?: "") }
    var labor by remember(initial?.id) { mutableStateOf(initial?.laborAmountCents?.let { centsToInput(it) } ?: "") }
    var warrantyUntil by remember(initial?.id) { mutableStateOf(initial?.warrantyUntil ?: "") }
    var nextDueDate by remember(initial?.id) { mutableStateOf(initial?.nextDueDate ?: "") }
    var nextDueKm by remember(initial?.id) { mutableStateOf(initial?.nextDueOdometerKm?.toString() ?: "") }
    var dueDate by remember(initial?.id) { mutableStateOf(initial?.dueDate ?: "") }
    var issuer by remember(initial?.id) { mutableStateOf(initial?.issuer ?: "") }
    var documentNumber by remember(initial?.id) { mutableStateOf(initial?.documentNumber ?: "") }
    var paymentStatus by remember(initial?.id) { mutableStateOf(initial?.paymentStatus ?: "Pendente") }
    var attachmentUri by remember(initial?.id) { mutableStateOf(initial?.attachmentUri ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmOdometer by remember { mutableStateOf(false) }
    var previousOdometer by remember { mutableStateOf<Int?>(null) }
    val items = remember(initial?.id) { mutableStateListOf<MaintenanceItemEntity>() }
    var itemDescription by remember { mutableStateOf("") }
    var itemBrand by remember { mutableStateOf("") }
    var itemReference by remember { mutableStateOf("") }
    var itemQuantity by remember { mutableStateOf("1") }
    var itemCost by remember { mutableStateOf("") }
    var editingLoaded by remember(initial?.id) { mutableStateOf(false) }
    LaunchedEffect(initial?.id) {
        if (initial != null && type == "MAINTENANCE" && !editingLoaded) {
            items.addAll(dao.itemsForRecord(initial.id))
            editingLoaded = true
        }
    }
    val attachmentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            attachmentUri = uri.toString()
        }
    }

    val itemTotal = items.sumOf { (it.quantity * it.unitCostCents).toLong() }
    val laborCents = VehicleCalculations.parseMoneyCents(labor) ?: 0L
    val total = if (type == "MAINTENANCE") laborCents + itemTotal else VehicleCalculations.parseMoneyCents(amount) ?: 0L
    val litersValue = liters.toDoubleOrNull()
    val pricePerLiter = if (litersValue != null && litersValue > 0) total / 100.0 / litersValue else null

    fun save(confirmedHistoricalOdometer: Boolean) {
        val km = odometer.toIntOrNull()
        val cents = if (type == "MAINTENANCE") total else VehicleCalculations.parseMoneyCents(amount)
        if (km == null || km < 0) { error = "Informe uma quilometragem válida."; return }
        if (cents == null || cents < 0) { error = "Informe um valor válido."; return }
        if (category.isBlank()) { error = "Informe uma categoria."; return }
        if (description.isBlank() && type != "FUEL") { error = "A descrição é obrigatória."; return }
        if (type == "FUEL" && (litersValue == null || litersValue <= 0)) { error = "Informe uma quantidade de litros válida."; return }
        if (type == "MAINTENANCE" && labor.isNotBlank() && VehicleCalculations.parseMoneyCents(labor) == null) {
            error = "Informe um valor válido para a mão de obra."; return
        }
        val occurredAt = try {
            val parsedDate = LocalDate.parse(date)
            if (type == "FUEL") {
                val parsedTime = LocalTime.parse(time)
                LocalDateTime.of(parsedDate, parsedTime).atZone(java.time.ZoneId.systemDefault()).toOffsetDateTime().toString()
            } else parsedDate.toString()
        } catch (_: DateTimeParseException) {
            error = if (type == "FUEL") "Use data AAAA-MM-DD e hora HH:MM." else "Use a data no formato AAAA-MM-DD."
            return
        }
        scope.launch {
            val latestKm = listOfNotNull(dao.latestRecordOdometer(vehicle.id), vehicle.currentOdometerKm).maxOrNull()
            if (!confirmedHistoricalOdometer && latestKm != null && km < latestKm) {
                previousOdometer = latestKm
                confirmOdometer = true
                return@launch
            }
            val now = nowIso()
            val record = RecordEntity(
                id = initial?.id ?: UUID.randomUUID().toString(),
                vehicleId = vehicle.id,
                type = type,
                category = category.trim(),
                occurredAt = occurredAt,
                odometerKm = km,
                amountCents = cents,
                description = description.ifBlank { "Abastecimento" },
                notes = notes,
                fuelType = fuelType.takeIf { type == "FUEL" },
                liters = litersValue.takeIf { type == "FUEL" },
                stationName = station.takeIf { type == "FUEL" && it.isNotBlank() },
                fullTank = fullTank.takeIf { type == "FUEL" },
                workshop = workshop.takeIf { type == "MAINTENANCE" && it.isNotBlank() },
                laborAmountCents = laborCents.takeIf { type == "MAINTENANCE" },
                warrantyUntil = warrantyUntil.takeIf { type == "MAINTENANCE" && it.isNotBlank() },
                nextDueDate = nextDueDate.takeIf { type == "MAINTENANCE" && it.isNotBlank() },
                nextDueOdometerKm = nextDueKm.toIntOrNull().takeIf { type == "MAINTENANCE" },
                dueDate = dueDate.takeIf { type == "EXPENSE" && it.isNotBlank() },
                paidAt = now.takeIf { type == "EXPENSE" && paymentStatus == "Pago" },
                paymentStatus = paymentStatus.takeIf { type == "EXPENSE" },
                issuer = issuer.takeIf { type == "EXPENSE" && it.isNotBlank() },
                documentNumber = documentNumber.takeIf { type == "EXPENSE" && it.isNotBlank() },
                attachmentUri = attachmentUri.takeIf { it.isNotBlank() },
                createdAt = initial?.createdAt ?: now,
                updatedAt = now,
                syncStatus = "PENDING"
            )
            database.withTransaction {
                if (initial == null) dao.insertRecord(record) else dao.updateRecord(record)
                dao.enqueue(SyncOperationEntity(
                    entity = "record",
                    entityId = record.id,
                    operation = if (initial == null) "INSERT" else "UPDATE",
                    payload = JSONObject().put("id", record.id).put("updatedAt", now).toString()
                ))
                if (type == "MAINTENANCE") {
                    dao.deleteMaintenanceItems(record.id)
                    dao.insertMaintenanceItems(items.map { it.copy(recordId = record.id) })
                }
                val oldOdometer = vehicle.currentOdometerKm
                if (oldOdometer == null || km > oldOdometer) {
                    dao.updateVehicle(vehicle.copy(currentOdometerKm = km, updatedAt = now))
                }
                if (attachmentUri.isNotBlank()) {
                    val existingAttachment = dao.attachmentForRecord(record.id)
                    val retainedAttachment = existingAttachment?.takeIf { it.localUri == attachmentUri }
                    dao.insertAttachment(
                        com.janioofi.minhamoto.data.AttachmentEntity(
                            id = existingAttachment?.id ?: UUID.randomUUID().toString(),
                            recordId = record.id,
                            localUri = attachmentUri,
                            driveFileId = retainedAttachment?.driveFileId,
                            fileName = documentName(context, Uri.parse(attachmentUri)),
                            mimeType = context.contentResolver.getType(Uri.parse(attachmentUri)) ?: "application/octet-stream",
                            uploadStatus = retainedAttachment?.uploadStatus ?: "LOCAL"
                        )
                    )
                } else dao.deleteAttachmentsForRecord(record.id)
            }
            onSaved(if (initial == null) "Lançamento salvo localmente." else "Lançamento atualizado.")
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            FormTitle(
                when (type) { "FUEL" -> "Registrar abastecimento"; "MAINTENANCE" -> "Registrar manutenção"; else -> "Registrar despesa" },
                when (type) { "FUEL" -> Icons.Filled.LocalGasStation; "MAINTENANCE" -> Icons.Filled.Build; else -> Icons.AutoMirrored.Filled.ReceiptLong }
            )
        }
        item { FormInput("Data (AAAA-MM-DD) *", date) { date = it } }
        if (type == "FUEL") item { FormInput("Hora (HH:MM) *", time) { time = it } }
        item { FormInput("Quilometragem (km) *", odometer, supporting = "Obrigatória em todos os lançamentos") { odometer = it.filter(Char::isDigit) } }
        if (type == "FUEL") {
            item { FormInput("Combustível", fuelType) { fuelType = it } }
            item { FormInput("Litros *", liters) { liters = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.replace(',', '.') } }
            item { FormInput("Valor total (R$) *", amount) { amount = it } }
            item { Text("Preço por litro: ${pricePerLiter?.let { "R$ %.2f".format(it) } ?: "—"}", color = Green, fontWeight = FontWeight.SemiBold) }
            item { FormInput("Posto (opcional)", station) { station = it } }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Tanque completo", Modifier.weight(1f))
                    Switch(fullTank, onCheckedChange = { fullTank = it })
                }
            }
        } else if (type == "MAINTENANCE") {
            item { FormInput("Categoria", category) { category = it } }
            item { FormInput("Descrição do serviço *", description) { description = it } }
            item { FormInput("Oficina", workshop) { workshop = it } }
            item { SectionHeading("Peças utilizadas") }
            items(items, key = { it.id }) { part ->
                Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(14.dp)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${part.description}: ${money((part.quantity * part.unitCostCents).toLong())}", Modifier.weight(1f))
                        IconButton(onClick = { items.remove(part) }) { Icon(Icons.Filled.Delete, "Remover peça", tint = Color(0xFFFF7777)) }
                    }
                }
            }
            item {
                FormInput("Descrição da peça", itemDescription) { itemDescription = it }
                Spacer(Modifier.height(6.dp))
                FormInput("Marca", itemBrand) { itemBrand = it }
                Spacer(Modifier.height(6.dp))
                FormInput("Referência", itemReference) { itemReference = it }
                Spacer(Modifier.height(6.dp))
                FormInput("Quantidade", itemQuantity) { itemQuantity = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.replace(',', '.') }
                Spacer(Modifier.height(6.dp))
                FormInput("Valor unitário (R$)", itemCost) { itemCost = it }
                TextButton(onClick = {
                    val itemCents = VehicleCalculations.parseMoneyCents(itemCost)
                    val quantity = itemQuantity.toDoubleOrNull()
                    if (itemDescription.isBlank() || itemCents == null || quantity == null || quantity <= 0) {
                        error = "Informe descrição, quantidade e valor válidos para a peça."
                    }
                    else {
                        items.add(MaintenanceItemEntity(
                            recordId = initial?.id ?: "",
                            description = itemDescription.trim(),
                            brand = itemBrand.trim(),
                            reference = itemReference.trim(),
                            quantity = quantity,
                            unitCostCents = itemCents
                        ))
                        itemDescription = ""; itemBrand = ""; itemReference = ""; itemQuantity = "1"; itemCost = ""
                    }
                }) { Icon(Icons.Filled.Add, null); Text("Adicionar peça") }
            }
            item { FormInput("Mão de obra (R$)", labor) { labor = it } }
            item { FormInput("Garantia até (AAAA-MM-DD)", warrantyUntil) { warrantyUntil = it } }
            item { FormInput("Próxima manutenção (data)", nextDueDate) { nextDueDate = it } }
            item { FormInput("Próxima manutenção (km)", nextDueKm) { nextDueKm = it.filter(Char::isDigit) } }
            item { Text("Total calculado: ${money(total)}", color = Green, fontWeight = FontWeight.Bold) }
        } else {
            item { FormInput("Categoria", category) { category = it } }
            item { FormInput("Descrição", description) { description = it } }
            item { FormInput("Valor (R$) *", amount) { amount = it } }
            item { FormInput("Órgão ou fornecedor", issuer) { issuer = it } }
            item { FormInput("Número do documento", documentNumber) { documentNumber = it } }
            item { FormInput("Vencimento (AAAA-MM-DD)", dueDate) { dueDate = it } }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Pendente", "Pago", "Cancelado").forEach { status ->
                        FilterChip(paymentStatus == status, onClick = { paymentStatus = status }, label = { Text(status) })
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { attachmentPicker.launch(arrayOf("*/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceRaised)
                ) {
                    Icon(Icons.Filled.Description, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (attachmentUri.isBlank()) "Adicionar comprovante" else "Trocar comprovante")
                }
                if (attachmentUri.isNotBlank()) TextButton(onClick = { attachmentUri = "" }) { Text("Remover") }
            }
        }
        item { FormInput("Observações", notes, minLines = 2) { notes = it } }
        item {
            error?.let { Text(it, color = Color(0xFFFF8A80)) }
            Button(onClick = { save(false) }, modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Graphite)) {
                Icon(Icons.Filled.CheckCircle, null)
                Spacer(Modifier.width(8.dp))
                Text(if (initial == null) "Salvar lançamento" else "Salvar alterações", fontWeight = FontWeight.Bold)
            }
            if (initial != null) TextButton(onClick = onCancel) { Text("Cancelar edição") }
        }
    }
    if (confirmOdometer) {
        val old = vehicle.currentOdometerKm ?: 0
        AlertDialog(
            onDismissRequest = { confirmOdometer = false },
            title = { Text("Quilometragem menor que a última") },
            text = { Text("Última registrada: ${previousOdometer ?: old} km. Digitada: ${odometer.toIntOrNull()} km. Confirma como correção de histórico?") },
            confirmButton = {
                TextButton(onClick = { confirmOdometer = false; save(true) }) { Text("Confirmar correção") }
            },
            dismissButton = { TextButton(onClick = { confirmOdometer = false }) { Text("Corrigir valor") } }
        )
    }
}

@Composable
private fun HistoryScreen(
    records: List<RecordEntity>,
    onEdit: (RecordEntity) -> Unit,
    onDelete: (RecordEntity) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf("Todos") }
    var fromDate by remember { mutableStateOf("") }
    var toDate by remember { mutableStateOf("") }
    var minKm by remember { mutableStateOf("") }
    var maxKm by remember { mutableStateOf("") }
    var minAmount by remember { mutableStateOf("") }
    var maxAmount by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<RecordEntity?>(null) }
    val types = listOf("Todos", "FUEL", "MAINTENANCE", "EXPENSE")
    val filtered = records.filter {
        (selectedType == "Todos" || it.type == selectedType) &&
            (search.isBlank() || it.description.contains(search, true) || it.category.contains(search, true)) &&
            (fromDate.isBlank() || it.occurredAt >= fromDate) &&
            (toDate.isBlank() || it.occurredAt.take(10) <= toDate) &&
            (minKm.toIntOrNull()?.let { limit -> it.odometerKm >= limit } ?: true) &&
            (maxKm.toIntOrNull()?.let { limit -> it.odometerKm <= limit } ?: true) &&
            (VehicleCalculations.parseMoneyCents(minAmount)?.let { limit -> it.amountCents >= limit } ?: true) &&
            (VehicleCalculations.parseMoneyCents(maxAmount)?.let { limit -> it.amountCents <= limit } ?: true)
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { FormInput("Pesquisar por descrição ou categoria", search) { search = it } }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormInput("De (AAAA-MM-DD)", fromDate, modifier = Modifier.weight(1f)) { fromDate = it }
                FormInput("Até (AAAA-MM-DD)", toDate, modifier = Modifier.weight(1f)) { toDate = it }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormInput("Km mínimo", minKm, modifier = Modifier.weight(1f)) { minKm = it.filter(Char::isDigit) }
                FormInput("Km máximo", maxKm, modifier = Modifier.weight(1f)) { maxKm = it.filter(Char::isDigit) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FormInput("Valor mínimo (R$)", minAmount, modifier = Modifier.weight(1f)) { minAmount = it }
                FormInput("Valor máximo (R$)", maxAmount, modifier = Modifier.weight(1f)) { maxAmount = it }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                types.forEach { type ->
                    FilterChip(selectedType == type, onClick = { selectedType = type }, label = { Text(typeLabel(type)) })
                }
            }
        }
        if (filtered.isEmpty()) item { DataCard("Sem lançamentos", "Crie um abastecimento, manutenção ou despesa para iniciar seu histórico.", Icons.AutoMirrored.Filled.List) }
        items(filtered, key = { it.id }) { record ->
            Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(typeIcon(record.type), null, tint = Green)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(record.description, fontWeight = FontWeight.SemiBold)
                            Text("${record.category} · ${record.occurredAt.take(10)} · ${record.odometerKm} km", color = Muted, fontSize = 12.sp)
                        }
                        Text(money(record.amountCents), color = Green, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { onEdit(record) }) { Icon(Icons.Filled.Edit, null); Text("Editar") }
                        TextButton(onClick = { pendingDelete = record }) { Icon(Icons.Filled.Delete, null, tint = Color(0xFFFF7777)); Text("Excluir") }
                    }
                }
                pendingDelete?.let { record ->
                    AlertDialog(
                        onDismissRequest = { pendingDelete = null },
                        title = { Text("Excluir lançamento?") },
                        text = { Text("“${record.description}” será ocultado do histórico e marcado como excluído na sincronização.") },
                        confirmButton = {
                            TextButton(onClick = {
                                pendingDelete = null
                                onDelete(record)
                            }) { Text("Excluir", color = Color(0xFFFF7777)) }
                        },
                        dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderScreen(
    vehicle: VehicleEntity,
    reminders: List<ReminderEntity>,
    dao: com.janioofi.minhamoto.data.MinhaMotoDao,
    onMessage: (String) -> Unit,
    onDataChanged: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ReminderEntity?>(null) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Button(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Graphite)) {
                Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text("Adicionar lembrete")
            }
        }
        if (reminders.isEmpty()) item { DataCard("Nenhum lembrete cadastrado", "Defina uma data, quilometragem ou ambos os critérios.", Icons.Filled.CalendarMonth) }
        items(reminders, key = { it.id }) { reminder ->
            val state = reminderState(reminder, vehicle.currentOdometerKm)
            Card(colors = CardDefaults.cardColors(containerColor = if (state == "Vencido") Color(0xFF49330E) else Surface), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(reminder.title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (reminder.status != "DONE") IconButton(onClick = { editing = reminder }) {
                            Icon(Icons.Filled.Edit, "Editar lembrete", tint = Green)
                        }
                        IconButton(onClick = {
                            scope.launch {
                                dao.enqueue(SyncOperationEntity(
                                    entity = "reminders", entityId = reminder.id, operation = "DELETE",
                                    payload = JSONObject().put("id", reminder.id).toString()
                                ))
                                dao.deleteReminder(reminder.id)
                                onDataChanged()
                                onMessage("Lembrete excluído.")
                            }
                        }) { Icon(Icons.Filled.Delete, "Excluir lembrete", tint = Color(0xFFFF7777)) }
                    }
                    Text(reminder.description.ifBlank { "Lembrete de manutenção ou vencimento" }, color = Muted, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(buildString {
                        if (reminder.dueDate != null) append("Data: ${reminder.dueDate}  ")
                        if (reminder.dueOdometerKm != null) append("Odômetro: ${reminder.dueOdometerKm} km")
                    }, fontSize = 12.sp)
                    Text("Status: $state", color = if (state == "Vencido") Color(0xFFFFC857) else Green, fontWeight = FontWeight.SemiBold)
                    if (state != "DONE") TextButton(onClick = {
                        scope.launch {
                            val updatedAt = nowIso()
                            dao.updateReminderStatus(reminder.id, "DONE", updatedAt)
                            dao.enqueue(SyncOperationEntity(
                                entity = "reminders", entityId = reminder.id, operation = "UPDATE",
                                payload = JSONObject().put("id", reminder.id).put("updatedAt", updatedAt).toString()
                            ))
                            onDataChanged()
                            onMessage("Lembrete concluído.")
                        }
                    }) { Icon(Icons.Filled.CheckCircle, null); Text("Marcar concluído") }
                }
            }
        }
    }
    if (showAdd) ReminderDialog(vehicle, onDismiss = { showAdd = false }, onSave = {
        scope.launch {
            dao.insertReminder(it)
            dao.enqueue(SyncOperationEntity(
                entity = "reminders", entityId = it.id, operation = "INSERT",
                payload = JSONObject().put("id", it.id).toString()
            ))
            onDataChanged()
            showAdd = false
            onMessage("Lembrete salvo.")
        }
    })
    editing?.let { reminder ->
        ReminderDialog(vehicle, reminder, onDismiss = { editing = null }, onSave = {
            scope.launch {
                dao.insertReminder(it)
                dao.enqueue(SyncOperationEntity(
                    entity = "reminders", entityId = it.id, operation = "UPDATE",
                    payload = JSONObject().put("id", it.id).toString()
                ))
                onDataChanged()
                editing = null
                onMessage("Lembrete atualizado.")
            }
        })
    }
}

@Composable
private fun ReminderDialog(
    vehicle: VehicleEntity,
    initial: ReminderEntity? = null,
    onDismiss: () -> Unit,
    onSave: (ReminderEntity) -> Unit
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title ?: "") }
    var description by remember(initial?.id) { mutableStateOf(initial?.description ?: "") }
    var date by remember(initial?.id) { mutableStateOf(initial?.dueDate ?: "") }
    var km by remember(initial?.id) { mutableStateOf(initial?.dueOdometerKm?.toString() ?: "") }
    var leadDays by remember(initial?.id) { mutableStateOf(initial?.leadDays?.toString() ?: "7") }
    var leadKm by remember(initial?.id) { mutableStateOf(initial?.leadKm?.toString() ?: "500") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo lembrete") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FormInput("Título *", title) { title = it }
                FormInput("Descrição", description) { description = it }
                FormInput("Data prevista (AAAA-MM-DD)", date) { date = it }
                FormInput("Quilometragem prevista", km) { km = it.filter(Char::isDigit) }
                FormInput("Antecedência em dias", leadDays) { leadDays = it.filter(Char::isDigit) }
                FormInput("Antecedência em km", leadKm) { leadKm = it.filter(Char::isDigit) }
                if (error.isNotBlank()) Text(error, color = Color(0xFFFF8A80))
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = ""
                if (title.isBlank() || (date.isBlank() && km.isBlank())) error = "Informe título e ao menos um critério."
                else {
                    if (date.isNotBlank()) try { LocalDate.parse(date) } catch (_: Exception) { error = "Data inválida (use AAAA-MM-DD)." }
                    if (error.isBlank()) onSave(
                        ReminderEntity(
                            id = initial?.id ?: UUID.randomUUID().toString(),
                            vehicleId = vehicle.id,
                            title = title.trim(),
                            description = description.trim(),
                            dueDate = date.takeIf { it.isNotBlank() },
                            dueOdometerKm = km.toIntOrNull(),
                            leadDays = leadDays.toIntOrNull() ?: 0,
                            leadKm = leadKm.toIntOrNull() ?: 0,
                            status = initial?.status ?: "FUTURE",
                            createdAt = initial?.createdAt ?: nowIso()
                        )
                    )
                }
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun SettingsScreen(
    vehicles: List<VehicleEntity>,
    connected: Boolean,
    syncMessage: String,
    sheetId: String,
    onSheetIdChange: (String) -> Unit,
    scriptUrl: String,
    scriptToken: String,
    onScriptUrlChange: (String) -> Unit,
    onScriptTokenChange: (String) -> Unit,
    onClearCloudSettings: () -> Unit,
    onConnect: () -> Unit,
    onSync: () -> Unit,
    onPublishAppsScript: () -> Unit,
    onSelectVehicle: (String) -> Unit,
    onSaveVehicle: (VehicleEntity) -> Unit,
    onMessage: (String) -> Unit,
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    onBackupExport: () -> Unit,
    onBackupRestore: () -> Unit
) {
    var editor by remember { mutableStateOf<VehicleEntity?>(null) }
    var addVehicle by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Seus veículos", Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = { addVehicle = true }) { Icon(Icons.Filled.Add, null); Text("Adicionar") }
            }
        }
        items(vehicles, key = { it.id }) { vehicle ->
            Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.TwoWheeler, null, tint = Green, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${vehicle.make} ${vehicle.model}", fontWeight = FontWeight.Bold)
                            Text("${vehicle.manufactureYear} / ${vehicle.modelYear} · ${vehicle.currentOdometerKm?.let { "$it km" } ?: "km não informada"}", color = Muted, fontSize = 12.sp)
                        }
                        IconButton(onClick = { editor = vehicle }) { Icon(Icons.Filled.Edit, "Editar veículo") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(vehicle.active, onClick = { onSelectVehicle(vehicle.id) }, label = { Text(if (vehicle.active) "Veículo ativo" else "Usar este veículo") })
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Publicar sem login Google", color = Green, fontWeight = FontWeight.Bold)
                    Text("Configure uma vez um Web App do Google Apps Script vinculado à planilha. O app envia os dados usando a chave configurada, sem pedir autorização da conta Google.", color = Muted, fontSize = 12.sp)
                    FormInput(
                        "URL do Web App do Apps Script", scriptUrl,
                        supporting = "Use a URL publicada que termina em /exec.",
                        clearable = true, onClear = { onScriptUrlChange("") }
                    ) { onScriptUrlChange(it) }
                    FormInput(
                        "Chave de acesso do Apps Script", scriptToken,
                        password = true, clearable = true, onClear = { onScriptTokenChange("") }
                    ) { onScriptTokenChange(it) }
                    FormInput(
                        "ID da planilha", sheetId,
                        supporting = "Deve ser o mesmo ID configurado nas propriedades do Apps Script.",
                        clearable = true, onClear = { onSheetIdChange("") }
                    ) { onSheetIdChange(it.trim()) }
                    Button(
                        onClick = onPublishAppsScript,
                        enabled = scriptUrl.isNotBlank() && scriptToken.isNotBlank() && sheetId.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Graphite)
                    ) {
                        Icon(Icons.Filled.Cloud, null); Spacer(Modifier.width(8.dp)); Text("Publicar na planilha")
                    }
                    TextButton(onClick = onClearCloudSettings, modifier = Modifier.fillMaxWidth()) {
                        Text("Limpar configurações da planilha")
                    }
                    Text("Configure o script e as instruções de implantação no README. A publicação é do app para a planilha; alterações feitas diretamente na planilha não voltam para o app.", color = Muted, fontSize = 11.sp)
                    Text("Alterações feitas no app são enviadas imediatamente quando há conexão. Em segundo plano, o Android verifica a sincronização a cada 15 minutos no mínimo e pode atrasá-la para economizar bateria.", color = Muted, fontSize = 11.sp)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Google Sheets", color = Green, fontWeight = FontWeight.Bold)
                    Text(if (connected) "Conta autorizada nesta sessão" else "Conta não conectada", fontWeight = FontWeight.SemiBold)
                    Text(syncMessage, color = Muted, fontSize = 12.sp)
                    FormInput(
                        "ID da planilha (opcional)", sheetId,
                        supporting = "Deixe vazio para criar uma planilha Minha Moto ao sincronizar.",
                        clearable = true, onClear = { onSheetIdChange("") }
                    ) { onSheetIdChange(it.trim()) }
                    Button(onClick = onConnect, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceRaised)) {
                        Icon(Icons.Filled.Cloud, null); Spacer(Modifier.width(8.dp)); Text("Conectar conta Google")
                    }
                    Button(onClick = onSync, enabled = connected, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Graphite)) {
                        Icon(Icons.Filled.CheckCircle, null); Spacer(Modifier.width(8.dp)); Text("Sincronizar agora")
                    }
                    Text("É necessário habilitar Google Sheets API e Google Drive API no projeto Google Cloud e registrar a impressão digital SHA-1 do app.", color = Muted, fontSize = 11.sp)
                }
            }
        }
        item {
                Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Backup e restauração", color = Green, fontWeight = FontWeight.Bold)
                        Text("Exporte veículos, lançamentos, peças, lembretes e anexos para um arquivo JSON.", color = Muted, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onBackupExport, modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Graphite)) { Text("Exportar") }
                            Button(onClick = onBackupRestore, modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = SurfaceRaised)) { Text("Restaurar") }
                        }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Preferências", color = Green, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Tema escuro")
                            Text("Desative para usar tema claro", color = Muted, fontSize = 12.sp)
                        }
                        Switch(darkTheme, onDarkThemeChange)
                    }
                }
            }
        }
    }
    if (addVehicle) VehicleDialog(null, onDismiss = { addVehicle = false }, onSave = { onSaveVehicle(it); addVehicle = false })
    editor?.let { vehicle -> VehicleDialog(vehicle, onDismiss = { editor = null }, onSave = { onSaveVehicle(it); editor = null }) }
}

@Composable
private fun VehicleDialog(initial: VehicleEntity?, onDismiss: () -> Unit, onSave: (VehicleEntity) -> Unit) {
    var make by remember(initial?.id) { mutableStateOf(initial?.make ?: "") }
    var model by remember(initial?.id) { mutableStateOf(initial?.model ?: "") }
    var manufactureYear by remember(initial?.id) { mutableStateOf(initial?.manufactureYear?.toString() ?: "") }
    var modelYear by remember(initial?.id) { mutableStateOf(initial?.modelYear?.toString() ?: "") }
    var odometer by remember(initial?.id) { mutableStateOf(initial?.currentOdometerKm?.toString() ?: "") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Adicionar veículo" else "Editar veículo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FormInput("Fabricante *", make) { make = it }
                FormInput("Modelo *", model) { model = it }
                FormInput("Ano de fabricação *", manufactureYear) { manufactureYear = it.filter(Char::isDigit).take(4) }
                FormInput("Ano do modelo *", modelYear) { modelYear = it.filter(Char::isDigit).take(4) }
                FormInput("Quilometragem atual", odometer, supporting = "Opcional; não presume histórico anterior") { odometer = it.filter(Char::isDigit) }
                if (error.isNotBlank()) Text(error, color = Color(0xFFFF8A80))
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val made = manufactureYear.toIntOrNull()
                val modeled = modelYear.toIntOrNull()
                if (make.isBlank() || model.isBlank() || made == null || modeled == null) error = "Preencha fabricante, modelo e anos."
                else onSave(
                    VehicleEntity(
                        id = initial?.id ?: UUID.randomUUID().toString(),
                        make = make.trim(), model = model.trim(), manufactureYear = made, modelYear = modeled,
                        currentOdometerKm = odometer.toIntOrNull(), active = initial?.active ?: false,
                        createdAt = initial?.createdAt ?: nowIso()
                    )
                )
            }) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun ReportsScreen(records: List<RecordEntity>, onCsv: () -> Unit, onPdf: () -> Unit) {
    val totalYear = records.filter { it.occurredAt.startsWith(LocalDate.now().year.toString()) }.sumOf { it.amountCents }
    val total = records.sumOf { it.amountCents }
    val byCategory = records.groupBy { it.category }.mapValues { it.value.sumOf { row -> row.amountCents } }
    val monthly = records.groupBy { it.occurredAt.take(7) }
        .mapValues { (_, rows) -> rows.sumOf { it.amountCents } }
        .toSortedMap().toList().takeLast(12)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { ReportTotal("Gastos deste ano", money(totalYear)) }
        item { ReportTotal("Gastos acumulados", money(total)) }
        item { SectionHeading("Gastos por categoria") }
        items(byCategory.toList().sortedByDescending { it.second }) { (category, cents) ->
            Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(14.dp)) {
                Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(category, Modifier.weight(1f)); Text(money(cents), color = Green, fontWeight = FontWeight.Bold)
                }
            }
        }
        item { SectionHeading("Evolução mensal") }
        items(monthly) { (month, cents) ->
            Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(14.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(month, Modifier.weight(1f)); Text(money(cents), color = Green)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onCsv, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Graphite)) {
                    Text("Exportar CSV")
                }
                Button(onClick = onPdf, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = SurfaceRaised)) {
                    Text("Exportar PDF")
                }
            }
        }
    }
}

@Composable
private fun MoreScreen(onNavigate: (Page) -> Unit) {
    val pages = listOf(Page.History, Page.Reports, Page.Reminders, Page.Settings)
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        pages.forEach { page ->
            Card(onClick = { onNavigate(page) }, colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(page.icon, null, tint = Green); Spacer(Modifier.width(14.dp))
                    Text(page.title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    Icon(Icons.Filled.ChevronRight, null, tint = Muted)
                }
            }
        }
    }
}

@Composable
private fun FormTitle(title: String, icon: ImageVector) {
    Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(20.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF0B3328)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Green)
            }
            Spacer(Modifier.width(12.dp))
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun FormInput(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    minLines: Int = 1,
    password: Boolean = false,
    clearable: Boolean = false,
    onClear: (() -> Unit)? = null,
    onValueChange: (String) -> Unit
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontWeight = FontWeight.Medium, fontSize = 13.sp)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(label, color = Muted, fontSize = 14.sp) },
            trailingIcon = if (clearable && value.isNotEmpty() && onClear != null) {
                { IconButton(onClick = onClear) { Icon(Icons.Filled.Clear, "Limpar campo") } }
            } else null,
            visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            singleLine = minLines == 1,
            minLines = minLines,
            shape = RoundedCornerShape(14.dp)
        )
        if (supporting != null) Text(supporting, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun MetricCard(modifier: Modifier, icon: ImageVector, title: String, value: String) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = Green)
            Text(title, color = Muted, fontSize = 12.sp)
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SectionHeading(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        if (action != null && onAction != null) TextButton(onClick = onAction) { Text(action, color = Green) }
    }
}

@Composable
private fun DataCard(title: String, message: String, icon: ImageVector) {
    Card(colors = CardDefaults.cardColors(containerColor = Surface), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = Green, modifier = Modifier.size(27.dp))
            Text(title, fontWeight = FontWeight.Bold)
            Text(message, color = Muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun ReportTotal(title: String, value: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF064B33)), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Text(title, color = Color(0xFFC9F7DF))
            Text(value, fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Preparando seus veículos…", color = Muted) }
}

private fun typeLabel(type: String): String = when (type) {
    "FUEL" -> "Abastecimento"
    "MAINTENANCE" -> "Manutenção"
    "EXPENSE" -> "Despesa"
    else -> "Todos"
}

internal fun googleAuthorizationRequest() = AuthorizationRequest.builder()
    .setRequestedScopes(
        listOf(
            Scope("https://www.googleapis.com/auth/spreadsheets"),
            Scope("https://www.googleapis.com/auth/drive.file")
        )
    ).build()

private fun isNetworkConnected(context: Context): Boolean {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = manager.activeNetwork ?: return false
    return manager.getNetworkCapabilities(network)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}

private fun documentName(context: Context, uri: Uri): String {
    val cursor = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
    cursor?.use {
        val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (nameIndex >= 0 && it.moveToFirst()) return it.getString(nameIndex)
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "comprovante"
}

private fun pageForType(type: String): Page = when (type) {
    "FUEL" -> Page.Fuel
    "MAINTENANCE" -> Page.Maintenance
    else -> Page.Expenses
}

private fun typeIcon(type: String): ImageVector = when (type) {
    "FUEL" -> Icons.Filled.LocalGasStation
    "MAINTENANCE" -> Icons.Filled.Build
    else -> Icons.AutoMirrored.Filled.ReceiptLong
}

private fun money(cents: Long): String = VehicleCalculations.money(cents)

private fun centsToInput(cents: Long): String =
    VehicleCalculations.money(cents).removePrefix("R$ ").replace('.', ',')

private fun reminderState(reminder: ReminderEntity, currentKm: Int?): String {
    if (reminder.status == "DONE") return "Concluído"
    val today = LocalDate.now()
    val due = reminder.dueDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val dateOverdue = due != null && today >= due
    val kmOverdue = currentKm != null && reminder.dueOdometerKm != null && currentKm >= reminder.dueOdometerKm
    val dateNear = due != null && !today.isBefore(due.minusDays(reminder.leadDays.toLong()))
    val kmNear = currentKm != null && reminder.dueOdometerKm != null &&
        currentKm >= reminder.dueOdometerKm - reminder.leadKm
    return when {
        dateOverdue || kmOverdue -> "Vencido"
        dateNear || kmNear -> "Próximo"
        else -> "Futuro"
    }
}

private suspend fun exportCsv(context: Context, uri: Uri, records: List<RecordEntity>) = withContext(Dispatchers.IO) {
    val csv = buildString {
        appendLine("id,veiculo,tipo,categoria,data,quilometragem,valor_centavos,descricao,status")
        records.forEach { record ->
            val values = listOf(
                record.id, record.vehicleId, typeLabel(record.type), record.category, record.occurredAt,
                record.odometerKm.toString(), record.amountCents.toString(), record.description, record.paymentStatus.orEmpty()
            )
            appendLine(values.joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" })
        }
    }
    context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(csv) }
        ?: error("Não foi possível abrir o arquivo de destino.")
}

private suspend fun exportPdf(context: Context, uri: Uri, records: List<RecordEntity>) = withContext(Dispatchers.IO) {
    val document = android.graphics.pdf.PdfDocument()
    val paint = android.graphics.Paint().apply { textSize = 12f; color = android.graphics.Color.BLACK }
    val pages = records.chunked(54).ifEmpty { listOf(emptyList()) }
    pages.forEachIndexed { index, batch ->
        val page = document.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, index + 1).create())
        var y = 44f
        paint.textSize = 18f; paint.isFakeBoldText = true
        page.canvas.drawText("Minha Moto - Relatório de lançamentos", 36f, y, paint)
        paint.textSize = 10f; paint.isFakeBoldText = false
        y += 28
        batch.forEach { record ->
            val line = "${record.occurredAt.take(10)} | ${typeLabel(record.type)} | ${record.odometerKm} km | ${money(record.amountCents)} | ${record.description}"
            page.canvas.drawText(line.take(100), 36f, y, paint)
            y += 14
        }
        document.finishPage(page)
    }
    try {
        context.contentResolver.openOutputStream(uri)?.use { document.writeTo(it) } ?: error("Não foi possível abrir o PDF.")
    } finally { document.close() }
}
