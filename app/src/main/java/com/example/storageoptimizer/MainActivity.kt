package com.example.storageoptimizer

import android.Manifest
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.text.format.Formatter
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                ScannerScreen()
            }
        }
    }
}

private fun requiredPermissions(): Array<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

private fun formatBytes(context: Context, bytes: Long): String =
    Formatter.formatFileSize(context, bytes)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var result by remember { mutableStateOf<ScanResult?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun startScan() {
        scanning = true
        message = null
        scope.launch {
            result = withContext(Dispatchers.IO) { MediaScanner.scan(context) }
            scanning = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        // Con acceso parcial (Android 14+) puede llegar solo una parte de las fotos.
        if (grants.values.any { it }) startScan()
        else message = "Se necesita acceso a fotos y videos para escanear."
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Storage Optimizer") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { permissionLauncher.launch(requiredPermissions()) },
                enabled = !scanning
            ) {
                Text(if (scanning) "Escaneando..." else "Escanear fotos y videos")
            }

            message?.let { Text(it) }

            result?.let { r ->
                Text("Elementos: ${r.totalItems} · ${formatBytes(context, r.totalBytes)}")
                Text(
                    "Recuperable por duplicados: ${formatBytes(context, r.recoverableBytes)}",
                    style = MaterialTheme.typography.titleMedium
                )

                LazyColumn(modifier = Modifier.weight(1f)) {
                    item {
                        Text(
                            "Duplicados (${r.duplicateGroups.size} grupos)",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    items(r.duplicateGroups) { group ->
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Text("${formatBytes(context, group.first().size)} × ${group.size} copias")
                            group.forEach { Text(it.name, style = MaterialTheme.typography.bodySmall) }
                        }
                    }

                    item {
                        Text(
                            "Archivos grandes (${r.largeItems.size})",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    items(r.largeItems) { item ->
                        Text("${formatBytes(context, item.size)}  ${item.name}")
                    }
                }
            }
        }
    }
}
