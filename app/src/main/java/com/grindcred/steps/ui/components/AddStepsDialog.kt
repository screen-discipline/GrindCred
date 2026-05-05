package com.grindcred.steps.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.grindcred.steps.utils.constants.AppConstants
import com.grindcred.steps.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * A lightweight, sticky-note styled dialog for manual step entry.
 * Users input minutes walked, which is converted to steps.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStepsDialog(
    onDismiss: () -> Unit,
    onSave: (date: String, amount: Int, isMinutes: Boolean) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var isMinutesEntry by remember { mutableStateOf(true) }

    val amountInt = amountText.toIntOrNull() ?: 0
    val stepsCount = if (isMinutesEntry) amountInt * AppConstants.STEPS_PER_MINUTE else amountInt
    val isValid = if (isMinutesEntry) amountInt in 1..999 else amountInt in 1..99999

    Dialog(onDismissRequest = onDismiss) {
        // Deep Nature / Glassmorphic card
        Surface(
            modifier = Modifier
                .shadow(24.dp, RoundedCornerShape(24.dp), ambientColor = Emerald500, spotColor = Teal400)
                .width(340.dp),
            shape = RoundedCornerShape(24.dp),
            color = Slate900.copy(alpha = 0.98f)
        ) {
            Box(
                modifier = Modifier
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(listOf(Teal400.copy(alpha = 0.5f), Emerald500.copy(alpha = 0.3f))),
                        shape = RoundedCornerShape(24.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header with Icon
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Emerald500.copy(alpha = 0.1f))
                            .border(1.dp, Emerald500.copy(alpha = 0.2f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DirectionsRun,
                            contentDescription = null,
                            tint = Emerald400,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = "Log Activity",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )

                    Text(
                        text = "Manually add your movement",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400
                    )

                    Spacer(Modifier.height(24.dp))

                    // Minutes / Steps Selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Slate800)
                            .padding(4.dp)
                    ) {
                        listOf(true to "Minutes", false to "Steps").forEach { (type, label) ->
                            val isSelected = isMinutesEntry == type
                            Surface(
                                onClick = { 
                                    isMinutesEntry = type
                                    amountText = "" // Clear input on switch
                                },
                                color = if (isSelected) Emerald500 else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    textAlign = TextAlign.Center,
                                    color = if (isSelected) Color.White else Slate300,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    // Input Field
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { 
                            val limit = if (isMinutesEntry) 3 else 5
                            if (it.length <= limit) amountText = it.filter { c -> c.isDigit() } 
                        },
                        label = { Text(if (isMinutesEntry) "Minutes walked" else "Steps taken") },
                        placeholder = { Text(if (isMinutesEntry) "e.g. 30" else "e.g. 5000") },
                        leadingIcon = { 
                            Icon(
                                if (isMinutesEntry) Icons.Outlined.Timer else Icons.Outlined.DirectionsWalk, 
                                null,
                                tint = if (amountText.isNotEmpty()) Emerald400 else Slate400
                            ) 
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Emerald500,
                            unfocusedBorderColor = Slate700,
                            focusedContainerColor = Slate800.copy(alpha = 0.4f),
                            unfocusedContainerColor = Slate800.copy(alpha = 0.2f),
                            focusedLabelColor = Emerald400,
                            unfocusedLabelColor = Slate400,
                            cursorColor = Emerald400,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Slate100,
                            selectionColors = TextSelectionColors(
                                handleColor = Emerald500,
                                backgroundColor = Emerald500.copy(alpha = 0.4f)
                            )
                        )
                    )

                    Spacer(Modifier.height(16.dp))

                    // Date Selector
                    Surface(
                        onClick = { showDatePicker = true },
                        color = Slate800.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Slate700, RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Icon(Icons.Outlined.CalendarMonth, null, tint = Emerald400, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = selectedDate.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")),
                                style = MaterialTheme.typography.bodyLarge,
                                color = Slate200,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(Modifier.height(28.dp))

                    // Steps Preview
                    if (stepsCount > 0) {
                        Surface(
                            color = Emerald500.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isMinutesEntry) "≈ $stepsCount steps" else "$stepsCount extra steps",
                                style = MaterialTheme.typography.titleLarge,
                                color = SuccessGreen,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                        Spacer(Modifier.height(24.dp))
                    }

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cancel", color = Slate400)
                        }
                        
                        Button(
                            onClick = { 
                                onSave(
                                    selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE), 
                                    amountText.toInt(),
                                    isMinutesEntry
                                )
                                onDismiss()
                            },
                            enabled = isValid,
                            modifier = Modifier.weight(1.5f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Emerald500,
                                disabledContainerColor = Slate700
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                "Add Activity", 
                                color = if (isValid) Color.White else Slate400,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.toEpochDay() * 24 * 60 * 60 * 1000
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        selectedDate = LocalDate.ofEpochDay(it / (24 * 60 * 60 * 1000))
                    }
                    showDatePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
