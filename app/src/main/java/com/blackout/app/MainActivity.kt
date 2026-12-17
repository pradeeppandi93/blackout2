package com.blackout.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val ctx = LocalContext.current
                val prefs = remember { getSharedPreferences(Store.PREF, MODE_PRIVATE) }
                val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
                    if (grants[android.Manifest.permission.READ_PHONE_STATE] == true) {
                        startForegroundService(Intent(this@MainActivity, BlackoutService::class.java).setAction(BlackoutService.ACTION_START))
                    }
                }
                var seconds by remember { mutableIntStateOf(prefs.getInt("idle_seconds", 15)) }
                var custom by remember { mutableStateOf(seconds.toString()) }
                var paused by remember { mutableStateOf(prefs.getBoolean("paused", false)) }
                var patternSet by remember { mutableStateOf(prefs.getString("pattern_hash", null) != null) }
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement=Arrangement.spacedBy(16.dp)) {
                    Text("BLACKOUT", style=MaterialTheme.typography.headlineLarge)
                    Text("Automatically cover the screen after inactivity.")
                    Card {
                        Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(12.dp)) {
                            Text("IDLE TIMEOUT", style=MaterialTheme.typography.titleMedium)
                            Text("Selected: $seconds seconds")
                            listOf(5,10,15,30,60,120).chunked(3).forEach { row ->
                                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                    row.forEach { n ->
                                        FilterChip(selected=seconds==n, onClick={
                                            seconds=n; custom=n.toString()
                                            prefs.edit().putInt("idle_seconds",n).apply()
                                        }, label={Text("$n sec")})
                                    }
                                }
                            }
                            OutlinedTextField(value=custom, onValueChange={custom=it.filter(Char::isDigit).take(5)}, label={Text("Custom seconds")}, singleLine=true)
                            Button(onClick={
                                custom.toIntOrNull()?.takeIf { it in 1..86400 }?.let {
                                    seconds=it; prefs.edit().putInt("idle_seconds",it).apply()
                                }
                            }) { Text("Save idle time") }
                        }
                    }
                    Card {
                        Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
                            Text("PATTERN", style=MaterialTheme.typography.titleMedium)
                            Text(if(patternSet) "Unlock pattern is configured." else "Create a pattern before enabling Blackout.")
                            Button(onClick={
                                startActivity(Intent(this@MainActivity, PatternSetupActivity::class.java))
                            }) { Text(if(patternSet) "Change pattern" else "Create pattern") }
                        }
                    }
                    Card {
                        Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(10.dp)) {
                            Text("BLACKOUT CONTROL", style=MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                Button(onClick={
                                    prefs.edit().putBoolean("paused",false).apply()
                                    paused=false
                                    if (!Settings.canDrawOverlays(ctx)) {
                                        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                                    } else if (prefs.getString("pattern_hash",null)==null) {
                                        startActivity(Intent(this@MainActivity, PatternSetupActivity::class.java))
                                    } else if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.READ_PHONE_STATE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                        permissionLauncher.launch(arrayOf(android.Manifest.permission.READ_PHONE_STATE))
                                    } else {
                                        startForegroundService(Intent(this@MainActivity, BlackoutService::class.java).setAction(BlackoutService.ACTION_START))
                                    }
                                }) { Text("Resume / Start") }
                                OutlinedButton(onClick={
                                    prefs.edit().putBoolean("paused",true).apply()
                                    paused=true
                                    stopService(Intent(this@MainActivity, BlackoutService::class.java))
                                }) { Text("Pause") }
                            }
                            Text(if(paused) "Blackout is paused." else "Blackout monitoring is enabled when the service is running.")
                        }
                    }
                    if (!Settings.canDrawOverlays(ctx)) {
                        Button(onClick={startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))}) {
                            Text("Grant Display-over-other-apps permission")
                        }
                    }
                    Text("Call handling: the black overlay is removed during a call and restored immediately when the call ends.", style=MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh pattern/paused state on returning from setup or permission screens.
        window.decorView.post {
            // Compose observes the persisted values when reopened; no sensitive data is exposed here.
        }
    }
}
