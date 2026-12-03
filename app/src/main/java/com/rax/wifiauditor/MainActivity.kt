package com.rax.wifiauditor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val Black = Color(0xFF09090B)
private val Panel = Color(0xFF18181B)
private val Red = Color(0xFFEF4444)
private val Muted = Color(0xFFA1A1AA)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AuditorScreen(this) }
    }
}

data class AccessPoint(val ssid: String, val bssid: String, val security: String, val level: Int, val frequency: Int)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditorScreen(context: Context) {
    var rootStatus by remember { mutableStateOf("Root not checked") }
    var scanStatus by remember { mutableStateOf("Ready to scan") }
    var networks by remember { mutableStateOf<List<AccessPoint>>(emptyList()) }
    var auditText by remember { mutableStateOf("Run a scan on a network you own or are authorized to test.") }

    val requiredPermissions = remember {
        buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }.toTypedArray()
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) scanWifi(context) { list, msg -> networks = list; scanStatus = msg }
        else scanStatus = "Permission denied. Enable Wi-Fi/location permissions in Android Settings."
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Red, background = Black, surface = Panel,
        onPrimary = Color.White, onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(containerColor = Black, topBar = {
            TopAppBar(
                title = { Column { Text("RAX WiFi Auditor", color = Red); Text("ROOTED ANDROID SECURITY LAB", color = Muted, fontSize = 10.sp) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Black)
            )
        }) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { CardBlock("SYSTEM STATUS") {
                    Text("Wi-Fi auditor • v1.0.0", color = Color.White)
                    Text(scanStatus, color = Muted)
                    Text(rootStatus, color = if (rootStatus.contains("available")) Color(0xFF4ADE80) else Red)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { rootStatus = checkRoot() }) { Text("Check Root") }
                        OutlinedButton(onClick = {
                            if (requiredPermissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED })
                                scanWifi(context) { list, msg -> networks = list; scanStatus = msg }
                            else permissionLauncher.launch(requiredPermissions)
                        }) { Text("Scan Wi-Fi") }
                    }
                } }
                item { CardBlock("NEARBY NETWORKS") { Text("SSID • BSSID • signal • advertised security", color = Muted, fontSize = 12.sp) } }
                items(networks) { ap ->
                    CardBlock(ap.ssid.ifBlank { "(Hidden SSID)" }) {
                        Text("BSSID: ${ap.bssid}", color = Muted, fontSize = 12.sp)
                        Text("Security: ${ap.security}", color = Color.White)
                        Text("Signal: ${ap.level} dBm • ${ap.frequency} MHz", color = Muted, fontSize = 12.sp)
                        val rating = when {
                            ap.security.contains("WPA3") -> "Modern security advertised"
                            ap.security.contains("WPA2") -> "Generally acceptable; use a strong unique passphrase"
                            ap.security.contains("WPA") -> "Older security mode; review router settings"
                            ap.security == "OPEN" -> "Open network: avoid sensitive activity; secure your own router"
                            else -> "Security mode not identified; verify router configuration"
                        }
                        Text(rating, color = Red, fontSize = 12.sp)
                    }
                }
                item { CardBlock("AUTHORIZED AUDIT NOTES") {
                    Text(auditText, color = Muted)
                    Button(onClick = { auditText = "Checklist: use WPA2-AES or WPA3, disable WPS if not needed, update router firmware, change default admin credentials, use a long unique Wi-Fi passphrase, and review guest-network isolation." }) { Text("Show Router Hardening Checklist") }
                } }
                item { Text("This app performs passive network listing and basic security guidance. It does not crack passwords, bypass access controls, or attack third-party networks.", color = Muted, fontSize = 11.sp) }
            }
        }
    }
}

@Composable
private fun CardBlock(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Red, fontSize = 13.sp)
            content()
        }
    }
}

private fun checkRoot(): String {
    return try {
        val process = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
        val output = process.inputStream.bufferedReader().readText()
        val code = process.waitFor()
        if (code == 0 && output.contains("uid=0")) "Root available • uid=0"
        else "Root not granted or unavailable"
    } catch (_: Exception) { "Root not granted or unavailable" }
}

private fun scanWifi(context: Context, result: (List<AccessPoint>, String) -> Unit) {
    try {
        val manager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        @Suppress("DEPRECATION")
        val scanResults = manager.scanResults
        val aps = scanResults.map { item ->
            val caps = item.capabilities.uppercase()
            val security = when {
                caps.contains("WPA3") -> "WPA3"
                caps.contains("WPA2") -> "WPA2"
                caps.contains("WPA") -> "WPA/WPA2"
                caps.contains("WEP") -> "WEP (weak/legacy)"
                else -> "OPEN"
            }
            AccessPoint(item.SSID, item.BSSID ?: "unknown", security, item.level, item.frequency)
        }.sortedByDescending { it.level }
        result(aps, if (aps.isEmpty()) "No scan results. Turn Wi-Fi on, grant permissions, then retry." else "Found ${aps.size} nearby network(s)")
    } catch (e: Exception) { result(emptyList(), "Scan failed: ${e.message ?: "permission or system restriction"}") }
}
