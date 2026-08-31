package com.example.swipeimages

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/** Dialog to choose (up to 3) real device folders to pin as quick drop targets. */
@Composable
fun CategoryConfigDialog(
    allBuckets: List<PhotoBucket>,
    initiallySelected: List<PhotoBucket>,
    onDismiss: () -> Unit,
    onConfirm: (List<PhotoBucket>) -> Unit
) {
    val selected = remember { mutableStateListOf<PhotoBucket>().apply { addAll(initiallySelected) } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.choose_up_to_3)) },
        text = {
            if (allBuckets.isEmpty()) {
                Text(stringResource(R.string.no_folders_found_yet))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(allBuckets) { bucket ->
                        val isChecked = selected.any { it.id == bucket.id }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isChecked) {
                                        selected.removeAll { it.id == bucket.id }
                                    } else if (selected.size < 3) {
                                        selected.add(bucket)
                                    }
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = null,
                                enabled = isChecked || selected.size < 3
                            )
                            Column {
                                Text(bucket.name)
                                Text(
                                    stringResource(R.string.photos_count, bucket.count),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selected.toList()) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

/** Dialog to pick a single existing folder (used for the "Other" drop target). */
@Composable
fun OtherCategoryPicker(
    buckets: List<PhotoBucket>,
    onDismiss: () -> Unit,
    onSelect: (PhotoBucket) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.move_to_which_folder)) },
        text = {
            if (buckets.isEmpty()) {
                Text(stringResource(R.string.no_other_folders))
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(buckets) { bucket ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(bucket) }
                                .padding(vertical = 12.dp)
                        ) {
                            Text(bucket.name)
                            Text(
                                stringResource(R.string.photos_count, bucket.count),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
