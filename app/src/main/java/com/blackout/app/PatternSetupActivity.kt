package com.blackout.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

class PatternSetupActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme=darkColorScheme()) {
                var first by remember { mutableStateOf("") }
                var confirming by remember { mutableStateOf(false) }
                var msg by remember { mutableStateOf("Create a pattern using at least 4 dots.") }
                var oldVerified by remember { mutableStateOf(getSharedPreferences(Store.PREF, MODE_PRIVATE).getString("pattern_hash",null)==null) }
                Column(Modifier.fillMaxSize().background(Color(0xFF090A10)).padding(20.dp),
                    horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.Center) {
                    Text(if(oldVerified) "SET UNLOCK PATTERN" else "VERIFY CURRENT PATTERN", color=Color.White, style=MaterialTheme.typography.headlineSmall)
                    Text(msg, color=Color.LightGray)
                    Spacer(Modifier.height(16.dp))
                    AndroidView(factory={ context -> SetupPatternPad(context) { value ->
                        if (!oldVerified) {
                            if (Store.hash(value)==getSharedPreferences(Store.PREF, MODE_PRIVATE).getString("pattern_hash","")) {
                                oldVerified=true; msg="Now draw your new pattern."
                            } else msg="Current pattern incorrect. Try again."
                        } else if (!confirming) {
                            first=value; confirming=true; msg="Draw the same pattern again to confirm."
                        } else if (value==first) {
                            getSharedPreferences(Store.PREF, MODE_PRIVATE).edit().putString("pattern_hash",Store.hash(value)).apply()
                            finish()
                        } else {
                            first=""; confirming=false; msg="Patterns did not match. Start again."
                        }
                    } }, modifier=Modifier.size(300.dp))
                    TextButton(onClick={finish()}) { Text("Cancel") }
                }
            }
        }
    }
}
