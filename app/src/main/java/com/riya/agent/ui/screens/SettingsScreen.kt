package com.riya.agent.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.riya.agent.data.RiyaSettings
import com.riya.agent.ui.MainViewModel
import com.riya.agent.ui.components.LiquidGlassCard
import com.riya.agent.ui.theme.RiyaColors

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()
    val lastVoiceError by vm.lastVoiceError.collectAsState()

    var apiKeyDraft by remember(settings.apiKey) { mutableStateOf(settings.apiKey) }
    var nameDraft by remember(settings.userName) { mutableStateOf(settings.userName) }
    var elKeyDraft by remember(settings.elevenLabsApiKey) { mutableStateOf(settings.elevenLabsApiKey) }
    var elVoiceDraft by remember(settings.elevenLabsVoiceId) { mutableStateOf(settings.elevenLabsVoiceId) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "RIYA Settings",
            color = RiyaColors.NeonCyan,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        // Gemini API Key & Profile
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Gemini API Key & Profile", color = RiyaColors.TextPrimary, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Google AI Studio se free API key le kar paste karein (encrypted save hoti hai).",
                    color = RiyaColors.TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = apiKeyDraft,
                    onValueChange = { apiKeyDraft = it },
                    label = { Text("Gemini API Key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RiyaColors.NeonCyan,
                        unfocusedBorderColor = RiyaColors.GlassBorderBottom,
                        focusedTextColor = RiyaColors.TextPrimary,
                        unfocusedTextColor = RiyaColors.TextPrimary
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Aapka Naam") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RiyaColors.NeonCyan,
                        unfocusedBorderColor = RiyaColors.GlassBorderBottom,
                        focusedTextColor = RiyaColors.TextPrimary,
                        unfocusedTextColor = RiyaColors.TextPrimary
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        vm.updateSettings {
                            it.copy(
                                apiKey = apiKeyDraft.trim(),
                                userName = nameDraft.trim().ifBlank { "Dost" }
                            )
                        }
                        Toast.makeText(context, "Gemini Key & Profile saved!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RiyaColors.NeonCyan,
                        contentColor = RiyaColors.Obsidian
                    )
                ) {
                    Text("Save Key & Profile", fontWeight = FontWeight.Bold)
                }
            }
        }

        // ElevenLabs Female Voice Settings
        LiquidGlassCard(
            accentColor = RiyaColors.NeonMagenta,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "ElevenLabs Female Voice",
                    color = RiyaColors.NeonMagenta,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Text(
                    "Natural female voice ke liye ElevenLabs API key add karein (Flash v2.5 low-latency multilingual model).",
                    color = RiyaColors.TextSecondary,
                    fontSize = 12.sp
                )

                val engines = listOf(
                    RiyaSettings.VOICE_ENGINE_ANDROID to "Android Built-in Voice (Free & Instant)",
                    RiyaSettings.VOICE_ENGINE_ELEVENLABS to "ElevenLabs Female Voice (Ultra Realistic)"
                )
                engines.forEach { (id, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.updateSettings { it.copy(voiceEngine = id) } },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.voiceEngine == id,
                            onClick = { vm.updateSettings { it.copy(voiceEngine = id) } },
                            colors = RadioButtonDefaults.colors(selectedColor = RiyaColors.NeonMagenta)
                        )
                        Text(label, color = RiyaColors.TextPrimary, fontSize = 13.sp)
                    }
                }

                if (settings.voiceEngine == RiyaSettings.VOICE_ENGINE_ELEVENLABS) {
                    OutlinedTextField(
                        value = elKeyDraft,
                        onValueChange = { elKeyDraft = it },
                        label = { Text("ElevenLabs API Key") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RiyaColors.NeonMagenta,
                            unfocusedBorderColor = RiyaColors.GlassBorderBottom,
                            focusedTextColor = RiyaColors.TextPrimary,
                            unfocusedTextColor = RiyaColors.TextPrimary
                        )
                    )

                    Text(
                        "Female Voice Presets",
                        color = RiyaColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    RiyaSettings.ELEVENLABS_FEMALE_VOICES.forEach { (id, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    elVoiceDraft = id
                                    vm.updateSettings { it.copy(elevenLabsVoiceId = id) }
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = elVoiceDraft == id,
                                onClick = {
                                    elVoiceDraft = id
                                    vm.updateSettings { it.copy(elevenLabsVoiceId = id) }
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = RiyaColors.NeonCyan)
                            )
                            Text(label, color = RiyaColors.TextPrimary, fontSize = 12.sp)
                        }
                    }

                    OutlinedTextField(
                        value = elVoiceDraft,
                        onValueChange = { elVoiceDraft = it },
                        label = { Text("Custom ElevenLabs Voice ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RiyaColors.NeonCyan,
                            unfocusedBorderColor = RiyaColors.GlassBorderBottom,
                            focusedTextColor = RiyaColors.TextPrimary,
                            unfocusedTextColor = RiyaColors.TextPrimary
                        )
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                vm.updateSettings {
                                    it.copy(
                                        elevenLabsApiKey = elKeyDraft.trim(),
                                        elevenLabsVoiceId = elVoiceDraft.trim()
                                    )
                                }
                                Toast.makeText(context, "ElevenLabs voice saved!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RiyaColors.NeonMagenta,
                                contentColor = androidx.compose.ui.graphics.Color.White
                            )
                        ) {
                            Text("Save Voice")
                        }
                        OutlinedButton(
                            onClick = {
                                val updated = settings.copy(
                                    elevenLabsApiKey = elKeyDraft.trim(),
                                    elevenLabsVoiceId = elVoiceDraft.trim()
                                )
                                vm.updateSettings { updated }
                                vm.testVoice { err ->
                                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                }
                            }
                        ) {
                            Text("Test Voice", color = RiyaColors.NeonCyan)
                        }
                    }
                    if (!lastVoiceError.isNullOrBlank()) {
                        Text(
                            text = "Fallback active: $lastVoiceError",
                            color = RiyaColors.WarningAmber,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Speed & AI Model
        LiquidGlassCard(accentColor = RiyaColors.NeonViolet, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fast Mode (Low Latency)", color = RiyaColors.TextPrimary, fontWeight = FontWeight.Bold)
                        Text(
                            "Short prompts & max 320 tokens — reply fast aayega",
                            color = RiyaColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = settings.fastMode,
                        onCheckedChange = { checked -> vm.updateSettings { it.copy(fastMode = checked) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = RiyaColors.NeonCyan)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("AI Model", color = RiyaColors.TextPrimary, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                RiyaSettings.AVAILABLE_MODELS.forEach { (id, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.updateSettings { it.copy(model = id) } }
                            .padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.model == id,
                            onClick = { vm.updateSettings { it.copy(model = id) } },
                            colors = RadioButtonDefaults.colors(selectedColor = RiyaColors.NeonCyan)
                        )
                        Column {
                            Text(label, color = RiyaColors.TextPrimary, fontSize = 13.sp)
                            Text(id, color = RiyaColors.TextSecondary, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        // Voice & Safety
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Behavior & Safety", color = RiyaColors.TextPrimary, fontWeight = FontWeight.Bold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto Speak Replies", color = RiyaColors.TextPrimary, fontSize = 14.sp)
                        Text("RIYA jawab bolkar sunayegi", color = RiyaColors.TextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = settings.autoSpeak,
                        onCheckedChange = { checked -> vm.updateSettings { it.copy(autoSpeak = checked) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = RiyaColors.NeonCyan)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Confirm Sensitive Actions", color = RiyaColors.TextPrimary, fontSize = 14.sp)
                        Text("Call/SMS/WhatsApp se pehle poochegi", color = RiyaColors.TextSecondary, fontSize = 11.sp)
                    }
                    Switch(
                        checked = settings.confirmSensitiveActions,
                        onCheckedChange = { checked ->
                            vm.updateSettings { it.copy(confirmSensitiveActions = checked) }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = RiyaColors.NeonCyan)
                    )
                }

                Text("Language Mode", color = RiyaColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                val langs = listOf(
                    "auto" to "Auto (Hinglish + Hindi + English)",
                    "hi" to "Hindi",
                    "en" to "English"
                )
                langs.forEach { (code, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.updateSettings { it.copy(languageMode = code) } },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.languageMode == code,
                            onClick = { vm.updateSettings { it.copy(languageMode = code) } },
                            colors = RadioButtonDefaults.colors(selectedColor = RiyaColors.NeonCyan)
                        )
                        Text(label, color = RiyaColors.TextPrimary, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}
