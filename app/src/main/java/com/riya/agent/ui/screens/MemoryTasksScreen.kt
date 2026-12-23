package com.riya.agent.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.riya.agent.ui.MainViewModel
import com.riya.agent.ui.theme.RiyaColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MemoryTasksScreen(vm: MainViewModel) {
    val memories by vm.memories.collectAsState()
    val logs by vm.actionLogs.collectAsState()
    var tabIndex by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = RiyaColors.Obsidian,
        floatingActionButton = {
            if (tabIndex == 0) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = RiyaColors.NeonCyan,
                    contentColor = RiyaColors.Obsidian
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add memory")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(RiyaColors.Obsidian)
        ) {
            Text(
                text = "Memory & Logs",
                color = RiyaColors.NeonCyan,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            )
            TabRow(
                selectedTabIndex = tabIndex,
                containerColor = RiyaColors.DeepSpace,
                contentColor = RiyaColors.NeonCyan,
                indicator = { positions ->
                    SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[tabIndex]),
                        color = RiyaColors.NeonCyan
                    )
                }
            ) {
                Tab(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    text = { Text("Notes & Reminders (${memories.size})") }
                )
                Tab(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    text = { Text("Action Logs (${logs.size})") }
                )
            }

            if (tabIndex == 0) {
                if (memories.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Abhi koi local memory saved nahi hai.", color = RiyaColors.TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "RIYA se bolo: 'Yaad rakhna kal 10 baje call karna hai'",
                            color = RiyaColors.NeonCyan,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(memories, key = { it.id }) { item ->
                            Surface(
                                color = RiyaColors.CardSurface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, RiyaColors.CardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { vm.toggleMemoryDone(item) }) {
                                        Icon(
                                            imageVector = if (item.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = "Toggle done",
                                            tint = if (item.isDone) RiyaColors.NeonGreen else RiyaColors.NeonCyan
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            color = RiyaColors.TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        Text(
                                            text = item.content,
                                            color = RiyaColors.TextSecondary,
                                            fontSize = 13.sp
                                        )
                                        if (!item.dueTimeText.isNullOrBlank()) {
                                            Text(
                                                text = "⏰ ${item.dueTimeText}",
                                                color = RiyaColors.WarningAmber,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    IconButton(onClick = { vm.deleteMemory(item) }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Delete",
                                            tint = RiyaColors.NeonMagenta
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val fmt = remember { SimpleDateFormat("dd MMM, HH:mm:ss", Locale.getDefault()) }
                if (logs.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("Koi action log nahi hai.", color = RiyaColors.TextSecondary)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { vm.clearActionLogs() }) {
                                    Text("Clear Logs", color = RiyaColors.NeonMagenta)
                                }
                            }
                        }
                        items(logs, key = { it.id }) { log ->
                            val badgeColor = when (log.status) {
                                "confirmed", "executed" -> RiyaColors.NeonGreen
                                "denied" -> RiyaColors.WarningAmber
                                else -> RiyaColors.NeonMagenta
                            }
                            Surface(
                                color = RiyaColors.CardSurface,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, RiyaColors.CardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = log.toolName,
                                            color = RiyaColors.NeonCyan,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = log.status.uppercase(),
                                            color = badgeColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(log.summary, color = RiyaColors.TextPrimary, fontSize = 12.sp)
                                    Text(
                                        text = fmt.format(Date(log.timestamp)),
                                        color = RiyaColors.TextSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var content by remember { mutableStateOf("") }
        var due by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = RiyaColors.DeepSpace,
            title = { Text("Nayi Memory Add Karein", color = RiyaColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") }
                    )
                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("Details") }
                    )
                    OutlinedTextField(
                        value = due,
                        onValueChange = { due = it },
                        label = { Text("Reminder time (optional)") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            vm.addMemory(title, content.ifBlank { title }, "reminder", due)
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RiyaColors.NeonCyan,
                        contentColor = Color.Black
                    )
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel", color = RiyaColors.TextSecondary)
                }
            }
        )
    }
}
