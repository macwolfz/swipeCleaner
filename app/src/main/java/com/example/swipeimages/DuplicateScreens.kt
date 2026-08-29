package com.example.swipeimages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun DuplicateScanningScreen(current: Int, total: Int) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Scanning for duplicates...", fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))
        val progress = if (total > 0) current / total.toFloat() else 0f
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text("$current / $total photos")
    }
}

@Composable
fun NoDuplicatesScreen(onHome: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("No obvious duplicates found!", fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Your photo library looks clean.")
        Spacer(modifier = Modifier.height(24.dp))
        TextButton(onClick = onHome) { Text("Back to Home") }
    }
}

@Composable
fun DuplicatesSummaryScreen(
    groupCount: Int,
    extraCount: Int,
    onStartReview: () -> Unit,
    onHome: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Found $groupCount groups of similar photos", fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "We kept the largest copy in each group automatically. " +
                "Swipe through the other $extraCount to decide the rest — " +
                "delete if it really is a duplicate, keep if it's not."
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onStartReview,
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text("Start Reviewing")
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(onClick = onHome) { Text("Back to Home") }
    }
}
