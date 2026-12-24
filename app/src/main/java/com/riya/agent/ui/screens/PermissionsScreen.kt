package com.riya.agent.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.riya.agent.services.FloatingBubbleService
import com.riya.agent.services.RiyaAccessibilityService
import com.riya.agent.ui.components.LiquidGlassCard
import com.riya.agent.ui.theme.RiyaColors

@Composable
fun PermissionsScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshKey by remember { mutableIntStateOf(0) }

    // Auto-refresh permission status when user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshKey++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshKey++ }

    val accessibilityOn = remember(refreshKey) { RiyaAccessibilityService.isEnabled() }
    val overlayOn = remember(refreshKey) { Settings.canDrawOverlays(context) }
    val micOn = remember(refreshKey) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }
    val bubbleRunning = remember(refreshKey) { FloatingBubbleService.isRunning }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Agent Permissions",
                color = RiyaColors.NeonCyan,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(onClick = { refreshKey++ }) {
                Text("Refresh", color = RiyaColors.NeonCyan, fontSize = 12.sp)
            }
        }
        Text(
            text = "RIYA ko poora phone chalane ke liye ye permissions on karein:",
            color = RiyaColors.TextSecondary,
            fontSize = 13.sp
        )

        PermissionCard(
            title = "1. Accessibility Service (Phone Control)",
            description = "Apps ke andar screen padhne, tap/scroll aur type karne ke liye zaroori.",
            enabled = accessibilityOn,
            buttonText = if (accessibilityOn) "ON Hai" else "Open Settings",
            onClick = {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        )

        PermissionCard(
            title = "2. Floating Bubble (Overlay)",
            description = "Dusre apps ke upar RIYA ka neon floating bubble dikhane ke liye.",
            enabled = overlayOn,
            buttonText = if (overlayOn) "ON Hai" else "Allow Overlay",
            onClick = {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
                context.startActivity(intent)
            }
        )

        PermissionCard(
            title = "3. Mic & Notifications",
            description = "Bolkar command dene aur background bubble notification ke liye.",
            enabled = micOn,
            buttonText = if (micOn) "Granted" else "Grant Permission",
            onClick = {
                val perms = buildList {
                    add(Manifest.permission.RECORD_AUDIO)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }.toTypedArray()
                permissionLauncher.launch(perms)
            }
        )

        Spacer(modifier = Modifier.height(6.dp))

        Button(
            onClick = {
                if (!Settings.canDrawOverlays(context)) {
                    Toast.makeText(context, "Pehle Overlay permission ON karein.", Toast.LENGTH_SHORT).show()
                    return@Button
                }
                val svcIntent = Intent(context, FloatingBubbleService::class.java)
                if (FloatingBubbleService.isRunning) {
                    context.stopService(svcIntent)
                } else {
                    ContextCompat.startForegroundService(context, svcIntent)
                }
                refreshKey++
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (bubbleRunning) RiyaColors.NeonMagenta else RiyaColors.NeonCyan,
                contentColor = if (bubbleRunning) Color.White else RiyaColors.Obsidian
            ),
            shape = RoundedCornerShape(18.dp)
        ) {
            Text(
                text = if (bubbleRunning) "Stop Floating Bubble" else "Start Floating Bubble Overlay",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    description: String,
    enabled: Boolean,
    buttonText: String,
    onClick: () -> Unit
) {
    LiquidGlassCard(
        accentColor = if (enabled) RiyaColors.NeonGreen else RiyaColors.NeonViolet,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = RiyaColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (enabled) "ACTIVE" else "OFF",
                    color = if (enabled) RiyaColors.NeonGreen else RiyaColors.WarningAmber,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(description, color = RiyaColors.TextSecondary, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (enabled) RiyaColors.GlassFillStrong else RiyaColors.NeonViolet,
                    contentColor = Color.White
                )
            ) {
                Text(buttonText, fontSize = 12.sp)
            }
        }
    }
}
