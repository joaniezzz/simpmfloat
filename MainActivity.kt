package com.example.simpfloat

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.content.ComponentName
import android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(this)) }
                Surface(Modifier.fillMaxSize(), color = Color(0xFF101018)) {
                    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        Text("SimpFloat", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                        Text("Trình phát nhạc nổi cho SimpMusic", color = Color.LightGray)
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF20202B))) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Bước 1 · Quyền đọc thông báo", color = Color.White)
                                Text("Cho phép SimpFloat đọc thông báo phát nhạc để lấy tiêu đề, nghệ sĩ và ảnh bìa.", color = Color.LightGray)
                                Button(onClick = { startActivity(Intent(ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("Mở cài đặt thông báo") }
                            }
                        }
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF20202B))) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Bước 2 · Hiển thị trên ứng dụng khác", color = Color.White)
                                Text("Cần quyền cửa sổ nổi để ghim thanh nhạc ở cạnh màn hình.", color = Color.LightGray)
                                Button(onClick = {
                                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                                }) { Text("Cấp quyền cửa sổ nổi") }
                            }
                        }
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            enabled = Settings.canDrawOverlays(this@MainActivity),
                            onClick = { startService(Intent(this@MainActivity, FloatingService::class.java)) }
                        ) { Text("Bật SimpFloat") }
                        Text("Lưu ý: lyrics cần nguồn lời riêng; bản khởi đầu đã chuẩn bị vùng hiển thị nhưng chưa tải lời tự động.", color = Color(0xFFB9B9C8), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
