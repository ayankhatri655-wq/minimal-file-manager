package com.minimal.filemanager

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.minimal.filemanager.data.FtpService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        }
        setContent {
            MaterialTheme {
                MinimalFileManagerApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinimalFileManagerApp() {
    var selectedTab by remember { mutableIntStateOf(1) }
    val tabs = listOf("Clean", "Browse", "FTP")

    Scaffold(
        topBar = { TopAppBar(title = { Text("🗃️ Minimal File Manager") }) },
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = {
                            Icon(
                                when (index) {
                                    0 -> Icons.Outlined.CleaningServices
                                    1 -> Icons.Outlined.Folder
                                    else -> Icons.Outlined.WifiTethering
                                },
                                contentDescription = title
                            )
                        },
                        label = { Text(title) }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (selectedTab) {
                0 -> CleanTab()
                1 -> BrowseTab()
                2 -> FtpTab()
            }
        }
    }
}

@Composable
fun CleanTab() {
    val root = Environment.getExternalStorageDirectory()
    val total = root.totalSpace / (1024 * 1024 * 1024)
    val free = root.freeSpace / (1024 * 1024 * 1024)
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Storage Overview", style = MaterialTheme.typography.titleMedium)
        Text("${total - free} GB used of $total GB ($free GB free)")
        LinearProgressIndicator(
            progress = { if (total > 0) (total - free).toFloat() / total else 0f },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun BrowseTab() {
    var currentDir by remember { mutableStateOf(Environment.getExternalStorageDirectory()) }
    val files = remember(currentDir) {
        currentDir.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() })) ?: emptyList()
    }
    Column(Modifier.fillMaxSize()) {
        if (currentDir != Environment.getExternalStorageDirectory()) {
            TextButton(onClick = { currentDir.parentFile?.let { currentDir = it } }) {
                Text("← Back (${currentDir.name})")
            }
        }
        LazyColumn {
            items(files) { file ->
                ListItem(
                    headlineContent = { Text(file.name) },
                    supportingContent = { Text(if (file.isDirectory) "Folder" else "${file.length() / 1024} KB") },
                    leadingContent = {
                        Icon(if (file.isDirectory) Icons.Outlined.Folder else Icons.Outlined.InsertDriveFile, null)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .let { if (file.isDirectory) it.clickable { currentDir = file } else it }
                )
            }
        }
    }
}

@Composable
fun FtpTab() {
    val context = LocalContext.current
    var isRunning by remember { mutableStateOf(false) }
    val ip = remember { FtpService.getLocalIpAddress() }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Wireless FTP Server", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(if (isRunning) "ftp://$ip:2221\nUser: minimal | Pass: 1234" else "Server is offline")
        Spacer(Modifier.height(24.dp))
        Button(onClick = {
            val intent = Intent(context, FtpService::class.java)
            if (isRunning) context.stopService(intent) else context.startService(intent)
            isRunning = !isRunning
        }) {
            Text(if (isRunning) "Stop FTP Server" else "Start FTP Server")
        }
    }
}
