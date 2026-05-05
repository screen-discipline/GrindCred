package com.grindcred.steps.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.grindcred.steps.ui.theme.*

@Composable
fun FeedbackPopupDialog(
    onSendFeedback: () -> Unit,
    onMaybeLater: () -> Unit
) {
    Dialog(
        onDismissRequest = { /* Do nothing - force button interaction */ },
        properties = androidx.compose.ui.window.DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Slate800,
            tonalElevation = 8.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, Slate700)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Enjoying the app?",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Emerald400,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Text(
                    text = "We'd love your feedback to help us improve your experience.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Slate200,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Button(
                    onClick = onSendFeedback,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Emerald500,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Send Feedback", fontWeight = FontWeight.Bold)
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                TextButton(
                    onClick = onMaybeLater,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Maybe Later",
                        color = Slate400,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
