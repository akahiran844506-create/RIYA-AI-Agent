package com.riya.agent.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.riya.agent.data.ChatMessageEntity
import com.riya.agent.data.RiyaSettings
import com.riya.agent.ui.MainViewModel
import com.riya.agent.ui.components.LiquidGlassCard
import com.riya.agent.ui.components.NeonOrb
import com.riya.agent.ui.theme.RiyaColors

private val quickCommands = listOf(
    "YouTube open karo",
    "Screen par kya hai?",
    "Subah 7 baje alarm lagao",
    "Kal meeting yaad dilana",
    "Google par weather search karo"
)

@Composable
fun HomeChatScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val messages by vm.messages.collectAsState()
    val isThinking by vm.isThinking.collectAsState()
    val isListening by vm.isListening.collectAsState()
    val isSpeaking by vm.isSpeaking.collectAsState()
    val statusText by vm.statusText.collectAsState()
    val partialVoice by vm.partialVoiceText.collectAsState()
    val settings by vm.settings.collectAsState()

    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            vm.toggleVoice { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
        } else {
            Toast.makeText(context, "Mic permission zaroori hai voice ke liye.", Toast.LENGTH_SHORT).show()
        }
    }

    val startVoiceWithPermission = {
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasMic) {
            vm.toggleVoice { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
        } else {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Liquid Glass Header Bar
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(22.dp),
            tint = RiyaColors.GlassFill
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "RIYA",
                            color = RiyaColors.NeonCyan,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 3.sp
                        )
                        if (settings.voiceEngine == RiyaSettings.VOICE_ENGINE_ELEVENLABS &&
                            settings.elevenLabsApiKey.isNotBlank()
                        ) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "11L",
                                color = RiyaColors.NeonMagenta,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = when {
                            isListening -> "Sun rahi hoon..."
                            isSpeaking -> "Bol rahi hoon..."
                            else -> statusText
                        },
                        color = when {
                            isListening -> RiyaColors.NeonMagenta
                            isSpeaking -> RiyaColors.NeonCyan
                            else -> RiyaColors.TextSecondary
                        },
                        fontSize = 12.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isSpeaking) {
                        IconButton(onClick = { vm.stopSpeaking() }) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Stop voice",
                                tint = RiyaColors.NeonMagenta
                            )
                        }
                    }
                    Surface(
                        color = if (settings.apiKey.isNotBlank()) {
                            RiyaColors.NeonGreen.copy(alpha = 0.14f)
                        } else {
                            RiyaColors.WarningAmber.copy(alpha = 0.16f)
                        },
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            1.dp,
                            if (settings.apiKey.isNotBlank()) RiyaColors.NeonGreen else RiyaColors.WarningAmber
                        )
                    ) {
                        Text(
                            text = if (settings.apiKey.isNotBlank()) {
                                if (settings.fastMode) "FAST" else "ONLINE"
                            } else {
                                "NO KEY"
                            },
                            color = if (settings.apiKey.isNotBlank()) RiyaColors.NeonGreen else RiyaColors.WarningAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    IconButton(onClick = { vm.clearChat() }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear chat",
                            tint = RiyaColors.TextSecondary
                        )
                    }
                }
            }
        }

        // Messages list or Welcome Orb
        if (messages.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                NeonOrb(
                    isListening = isListening,
                    isThinking = isThinking || isSpeaking,
                    size = 152.dp,
                    onClick = startVoiceWithPermission
                )
                Spacer(modifier = Modifier.height(22.dp))
                LiquidGlassCard(
                    shape = RoundedCornerShape(24.dp),
                    tint = RiyaColors.GlassFill
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Namaste ${settings.userName}!",
                            color = RiyaColors.TextPrimary,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Main RIYA hoon — Liquid Glass AI agent.\nOrb par tap karo aur bolo, ya niche command likho.",
                            color = RiyaColors.TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
                if (partialVoice.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "\"$partialVoice\"",
                        color = RiyaColors.NeonCyan,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(msg)
                }
                if (isThinking) {
                    item {
                        LiquidGlassCard(
                            shape = RoundedCornerShape(16.dp),
                            accentColor = RiyaColors.NeonViolet
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = RiyaColors.NeonViolet,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(statusText, color = RiyaColors.TextPrimary, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        if (messages.isNotEmpty() && partialVoice.isNotBlank()) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = RiyaColors.NeonCyan,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(partialVoice, color = RiyaColors.NeonCyan, fontSize = 12.sp)
            }
        }

        // Translucent Quick command chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickCommands) { cmd ->
                AssistChip(
                    onClick = { vm.sendMessage(cmd, withScreenVision = cmd.contains("Screen")) },
                    label = { Text(cmd, fontSize = 12.sp) },
                    shape = RoundedCornerShape(18.dp),
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = RiyaColors.GlassFill,
                        labelColor = RiyaColors.TextPrimary
                    ),
                    border = BorderStroke(1.dp, RiyaColors.GlassBorderBottom)
                )
            }
        }

        // Liquid Glass Input Composer
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            shape = RoundedCornerShape(28.dp),
            tint = RiyaColors.GlassFillDark
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val prompt = input.ifBlank { "Is screen par kya dikh raha hai? Short mein batao." }
                        vm.sendMessage(prompt, withScreenVision = true)
                        input = ""
                    },
                    modifier = Modifier
                        .size(42.dp)
                        .background(RiyaColors.GlassFill, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = "Analyze screen",
                        tint = RiyaColors.NeonViolet
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("RIYA ko command do...", color = RiyaColors.TextSecondary) },
                    modifier = Modifier.weight(1f),
                    maxLines = 3,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedTextColor = RiyaColors.TextPrimary,
                        unfocusedTextColor = RiyaColors.TextPrimary
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                if (input.isBlank()) {
                    IconButton(
                        onClick = startVoiceWithPermission,
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                if (isListening) RiyaColors.NeonMagenta else RiyaColors.NeonCyan,
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Voice command",
                            tint = RiyaColors.Obsidian
                        )
                    }
                } else {
                    IconButton(
                        onClick = {
                            vm.sendMessage(input)
                            input = ""
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .background(RiyaColors.NeonCyan, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = "Send",
                            tint = RiyaColors.Obsidian
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(msg: ChatMessageEntity) {
    val isUser = msg.role == "user"
    val isTool = msg.role == "tool"
    val isSystem = msg.role == "system"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        LiquidGlassCard(
            tint = when {
                isUser -> RiyaColors.NeonCyan.copy(alpha = 0.16f)
                isTool -> RiyaColors.NeonGreen.copy(alpha = 0.10f)
                isSystem -> RiyaColors.NeonMagenta.copy(alpha = 0.14f)
                else -> RiyaColors.GlassFill
            },
            accentColor = when {
                isUser -> RiyaColors.NeonCyan
                isTool -> RiyaColors.NeonGreen
                isSystem -> RiyaColors.NeonMagenta
                else -> RiyaColors.NeonViolet
            },
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            ),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (isTool && !msg.toolName.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Build,
                            contentDescription = null,
                            tint = RiyaColors.NeonGreen,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = msg.toolName,
                            color = RiyaColors.NeonGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                }
                Text(
                    text = msg.content,
                    color = RiyaColors.TextPrimary,
                    fontSize = 14.sp,
                    lineHeight = 19.sp
                )
            }
        }
    }
}
