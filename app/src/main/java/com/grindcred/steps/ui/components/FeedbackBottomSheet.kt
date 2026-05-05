package com.grindcred.steps.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.grindcred.steps.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackBottomSheet(
    selectedExperiences: Set<String>,
    message: String,
    rating: Int,
    isSubmitting: Boolean,
    submissionSuccess: Boolean,
    submissionError: String?,
    onExperienceToggle: (String) -> Unit,
    onMessageChange: (String) -> Unit,
    onRatingChange: (Int) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Slate900,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Slate600) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (submissionSuccess) {
                FeedbackSuccessView(onDismiss)
            } else {
                FeedbackFormView(
                    selectedExperiences = selectedExperiences,
                    message = message,
                    rating = rating,
                    isSubmitting = isSubmitting,
                    submissionError = submissionError,
                    onExperienceToggle = onExperienceToggle,
                    onMessageChange = onMessageChange,
                    onRatingChange = onRatingChange,
                    onSubmit = onSubmit
                )
            }
        }
    }
}

@Composable
fun FeedbackFormView(
    selectedExperiences: Set<String>,
    message: String,
    rating: Int,
    isSubmitting: Boolean,
    submissionError: String?,
    onExperienceToggle: (String) -> Unit,
    onMessageChange: (String) -> Unit,
    onRatingChange: (Int) -> Unit,
    onSubmit: () -> Unit
) {
    val experienceOptions = listOf(
        "App is easy to use",
        "App crashes or freezes",
        "Loading is too slow",
        "Missing a feature I need",
        "Design needs improvement",
        "Notifications are not working",
        "App takes too long to open",
        "Overall I love the app"
    )

    Text(
        text = "Share Your Feedback",
        style = MaterialTheme.typography.headlineSmall,
        color = Slate100,
        fontWeight = FontWeight.Bold
    )

    Spacer(modifier = Modifier.height(24.dp))

    // 1. Experience Checkboxes
    Text(
        text = "What describes your experience best?",
        style = MaterialTheme.typography.titleMedium,
        color = Emerald400,
        fontWeight = FontWeight.Bold
    )
    Text(
        text = "Select all that apply — this helps us understand what's working and what needs attention.",
        style = MaterialTheme.typography.bodySmall,
        color = Slate400,
        modifier = Modifier.padding(vertical = 4.dp)
    )

    Spacer(modifier = Modifier.height(8.dp))

    experienceOptions.forEach { option ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onExperienceToggle(option) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = selectedExperiences.contains(option),
                onCheckedChange = { onExperienceToggle(option) },
                colors = CheckboxDefaults.colors(
                    checkedColor = Emerald500,
                    uncheckedColor = Slate500,
                    checkmarkColor = Slate900
                )
            )
            Text(
                text = option,
                style = MaterialTheme.typography.bodyMedium,
                color = Slate200,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }

    Spacer(modifier = Modifier.height(24.dp))

    // 2. Message Input
    Text(
        text = "Message",
        style = MaterialTheme.typography.titleMedium,
        color = Emerald400,
        fontWeight = FontWeight.Bold
    )
    Text(
        text = "Tell your concern in the list above? Tell us anything — a bug, a suggestion, or just your thoughts. We read every message.",
        style = MaterialTheme.typography.bodySmall,
        color = Slate400,
        modifier = Modifier.padding(vertical = 4.dp)
    )

    Spacer(modifier = Modifier.height(8.dp))

    OutlinedTextField(
        value = message,
        onValueChange = onMessageChange,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp),
        placeholder = { Text("This app is still work in progress & this is our V1. Would appreciate your feedback on how we can make this better and more useful to you.", color = Slate500) },
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Slate100,
            unfocusedTextColor = Slate200,
            focusedBorderColor = Emerald500,
            unfocusedBorderColor = Slate700,
            cursorColor = Emerald500,
            focusedContainerColor = Slate800.copy(alpha = 0.5f),
            unfocusedContainerColor = Slate800.copy(alpha = 0.3f)
        ),
        shape = RoundedCornerShape(12.dp)
    )

    Spacer(modifier = Modifier.height(24.dp))

    // 3. Rating Selector
    Text(
        text = "Rating",
        style = MaterialTheme.typography.titleMedium,
        color = Emerald400,
        fontWeight = FontWeight.Bold
    )
    Text(
        text = "Please be kind in your feedback and rating - we're just starting out.",
        style = MaterialTheme.typography.bodySmall,
        color = Slate400,
        modifier = Modifier.padding(vertical = 4.dp)
    )
    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center
    ) {
        for (i in 1..5) {
            Icon(
                imageVector = if (i <= rating) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = "$i Stars",
                tint = if (i <= rating) Color(0xFFFFD700) else Slate600,
                modifier = Modifier
                    .size(48.dp)
                    .clickable { onRatingChange(i) }
                    .padding(4.dp)
            )
        }
    }

    Spacer(modifier = Modifier.height(32.dp))

    if (submissionError != null) {
        val displayError = if (submissionError.contains("Unable to resolve host") || 
            submissionError.contains("timeout") || 
            submissionError.contains("network", ignoreCase = true)) {
            "Internet issue detected. Please check your connection and try again."
        } else {
            submissionError
        }

        Text(
            text = displayError,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }

    Button(
        onClick = onSubmit,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        enabled = !isSubmitting,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (submissionError != null) MaterialTheme.colorScheme.error.copy(alpha = 0.8f) else Emerald500,
            contentColor = Color.White,
            disabledContainerColor = Slate700,
            disabledContentColor = Slate400
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        if (isSubmitting) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            val buttonText = if (submissionError != null) "Retry Submission" else "Submit Feedback"
            Text(buttonText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun FeedbackSuccessView(onDismiss: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Thank You!",
            style = MaterialTheme.typography.headlineMedium,
            color = Emerald400,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Text(
            text = "Your feedback has been submitted successfully. We appreciate your input!",
            style = MaterialTheme.typography.bodyLarge,
            color = Slate200,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Button(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Slate700),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Dismiss", color = Color.White)
        }
    }
}
