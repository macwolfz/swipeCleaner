package com.example.swipeimages

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

@Composable
fun LanguageDialog(onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.language_title)) },
        text = {
            Column {
                TextButton(
                    onClick = { onSelect("en") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.language_english))
                }
                TextButton(
                    onClick = { onSelect("es") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.language_spanish))
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
