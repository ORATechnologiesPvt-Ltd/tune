package com.tune.app.ui.screens

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tune.app.ui.TuneViewModel

@Composable
fun ConfirmSheetHost(vm: TuneViewModel) {
    val pending by vm.pendingAction.collectAsStateWithLifecycle()
    val p = pending ?: return
    AlertDialog(
        onDismissRequest = { vm.cancelPending() },
        title = { Text(p.title) },
        text = { Text(p.summary + "\n\n" + p.details) },
        confirmButton = { Button(onClick = { vm.confirmPending() }) { Text(p.confirmLabel) } },
        dismissButton = { OutlinedButton(onClick = { vm.cancelPending() }) { Text(p.cancelLabel) } },
        containerColor = MaterialTheme.colorScheme.surface
    )
}
