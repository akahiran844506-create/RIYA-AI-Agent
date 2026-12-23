package com.riya.agent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.riya.agent.ai.PendingConfirmation
import com.riya.agent.ui.theme.RiyaColors

@Composable
fun ConfirmActionDialog(
    pending: PendingConfirmation,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = RiyaColors.DeepSpace,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = RiyaColors.WarningAmber
            )
        },
        title = {
            Text(
                text = "Action Confirm Karein",
                color = RiyaColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = pending.description,
                    color = RiyaColors.TextPrimary,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = RiyaColors.Obsidian,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, RiyaColors.CardBorder)
                ) {
                    Text(
                        text = "${pending.toolName}\n${pending.argsSummary}",
                        color = RiyaColors.NeonCyan,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RiyaColors.NeonCyan,
                    contentColor = RiyaColors.Obsidian
                )
            ) {
                Text("Haan, Kar Do", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onCancel,
                border = BorderStroke(1.dp, RiyaColors.NeonMagenta)
            ) {
                Text("Cancel", color = Color.White)
            }
        }
    )
}
