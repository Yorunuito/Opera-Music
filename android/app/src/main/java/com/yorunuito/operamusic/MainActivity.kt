package com.yorunuito.operamusic

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.yorunuito.operamusic.ui.OperaAppShell
import com.yorunuito.operamusic.ui.OperaViewModel
import com.yorunuito.operamusic.ui.theme.OperaMusicTheme
import com.yorunuito.operamusic.data.ThemeMode

class MainActivity : ComponentActivity() {
    private val vm: OperaViewModel by viewModels()
    private var pendingPermissionAction: (() -> Unit)? = null

    private val audioPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            pendingPermissionAction?.invoke()
        } else {
            vm.showToast("Audio permission is needed to scan device music")
        }
        pendingPermissionAction = null
    }

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appErr = (application as? OperaMusicApp)?.startupError
        if (appErr != null) {
            setContent {
                OperaMusicTheme(mode = ThemeMode.DARK) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text("Startup Error", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = appErr.message ?: appErr.toString(),
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }
            }
            return
        }

        val app = application as? OperaMusicApp
        val prevCrash = try {
            val crashFile = app?.lastCrashFile()
            val text = crashFile?.takeIf { it.exists() }?.bufferedReader()?.use { r ->
                val buf = CharArray(16_000)
                val n = r.read(buf)
                if (n > 0) String(buf, 0, n) else null
            }
            crashFile?.delete()
            val expectedHeader = "VersionCode: ${BuildConfig.VERSION_CODE}"
            if (text != null && text.startsWith(expectedHeader)) text else null
        } catch (_: Throwable) {
            null
        }

        if (savedInstanceState == null) {
            handleIncomingIntent(intent)
        }

        setContent {
            var crashText by remember { mutableStateOf(prevCrash) }
            val currentSettings by vm.settings.collectAsState()
            OperaAppShell(
                vm = vm,
                onRequestScanPermission = { onGranted ->
                    val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Manifest.permission.READ_MEDIA_AUDIO
                    } else {
                        Manifest.permission.READ_EXTERNAL_STORAGE
                    }
                    if (ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED) {
                        onGranted()
                    } else {
                        pendingPermissionAction = onGranted
                        audioPermLauncher.launch(perm)
                    }
                },
            )
            crashText?.let { trace ->
                OperaMusicTheme(mode = currentSettings.theme) {
                    AlertDialog(
                        onDismissRequest = {
                            try { app?.lastCrashFile()?.delete() } catch (_: Throwable) {}
                            crashText = null
                        },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        title = { Text("Previous Crash Log") },
                        text = {
                            Text(
                                text = trace.take(3000),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier
                                    .heightIn(max = 360.dp)
                                    .verticalScroll(rememberScrollState()),
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                try {
                                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("OperaCrash", trace.take(16_000)))
                                    vm.showToast("Crash log copied")
                                } catch (_: Throwable) {
                                    vm.showToast("Could not copy log")
                                }
                                crashText = null
                            }) { Text("Copy") }
                        },
                        dismissButton = {
                            TextButton(onClick = {
                                try { app?.lastCrashFile()?.delete() } catch (_: Throwable) {}
                                crashText = null
                            }) { Text("Continue") }
                        },
                    )
                }
            }
        }
        window.decorView.post { requestNotificationPermissionIfNeeded() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                vm.handleSharedText(shared)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val perm = Manifest.permission.POST_NOTIFICATIONS
            if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
                notifPermLauncher.launch(perm)
            }
        }
    }
}
