
package com.example.simpfloat

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF101018)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Text(
                            "SimpFloat",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )

                        Text(
                            "Floating Music Player",
                            color = Color.LightGray
                        )

                        Button(
                            onClick = {
                                startActivity(
                                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                )
                            }
                        ) {
                            Text("Enable Music Access")
                        }

                        Button(
                            onClick = {
                                startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:$packageName")
                                    )
                                )
                            }
                        ) {
                            Text("Enable Floating Window")
                        }

                        Button(
                            onClick = {
                                startService(
                                    Intent(
                                        this@MainActivity,
                                        FloatingService::class.java
                                    )
                                )
                            }
                        ) {
                            Text("Start SimpFloat")
                        }
                    }
                }
            }
        }
    }
}
