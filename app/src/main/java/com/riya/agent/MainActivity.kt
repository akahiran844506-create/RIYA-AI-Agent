package com.riya.agent

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.riya.agent.services.FloatingBubbleService
import com.riya.agent.ui.MainViewModel
import com.riya.agent.ui.components.ConfirmActionDialog
import com.riya.agent.ui.components.LiquidGlassBackdrop
import com.riya.agent.ui.components.LiquidGlassCard
import com.riya.agent.ui.screens.HomeChatScreen
import com.riya.agent.ui.screens.MemoryTasksScreen
import com.riya.agent.ui.screens.PermissionsScreen
import com.riya.agent.ui.screens.SettingsScreen
import com.riya.agent.ui.theme.RiyaColors
import com.riya.agent.ui.theme.RiyaTheme

private data class NavTab(val label: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)
        setContent {
            RiyaTheme {
                RiyaRoot(vm)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(FloatingBubbleService.EXTRA_START_VOICE, false) == true) {
            vm.toggleVoice { Toast.makeText(this, it, Toast.LENGTH_SHORT).show() }
        }
    }
}

@Composable
private fun RiyaRoot(vm: MainViewModel) {
    val tabs = remember {
        listOf(
            NavTab("RIYA", Icons.Rounded.AutoAwesome),
            NavTab("Memory", Icons.Rounded.Bookmarks),
            NavTab("Access", Icons.Rounded.Security),
            NavTab("Settings", Icons.Rounded.Settings)
        )
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    val pendingConfirmation by vm.pendingConfirmation.collectAsState()

    LiquidGlassBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(26.dp),
                    tint = RiyaColors.GlassFillDark
                ) {
                    NavigationBar(containerColor = Color.Transparent) {
                        tabs.forEachIndexed { index, tab ->
                            NavigationBarItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = RiyaColors.Obsidian,
                                    selectedTextColor = RiyaColors.NeonCyan,
                                    indicatorColor = RiyaColors.NeonCyan,
                                    unselectedIconColor = RiyaColors.TextSecondary,
                                    unselectedTextColor = RiyaColors.TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Box(modifier = Modifier.padding(padding)) {
                when (selectedTab) {
                    0 -> HomeChatScreen(vm)
                    1 -> MemoryTasksScreen(vm)
                    2 -> PermissionsScreen()
                    3 -> SettingsScreen(vm)
                }
            }
        }
    }

    pendingConfirmation?.let { pending ->
        ConfirmActionDialog(
            pending = pending,
            onConfirm = { vm.resolveConfirmation(true) },
            onCancel = { vm.resolveConfirmation(false) }
        )
    }
}
