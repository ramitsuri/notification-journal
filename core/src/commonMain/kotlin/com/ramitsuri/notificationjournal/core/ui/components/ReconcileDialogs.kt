package com.ramitsuri.notificationjournal.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ramitsuri.notificationjournal.core.model.ReconcileCheck
import notificationjournal.core.generated.resources.Res
import notificationjournal.core.generated.resources.cancel
import notificationjournal.core.generated.resources.ok
import notificationjournal.core.generated.resources.reconcile_blocker_conflicts
import notificationjournal.core.generated.resources.reconcile_blocker_intro
import notificationjournal.core.generated.resources.reconcile_blocker_title
import notificationjournal.core.generated.resources.reconcile_blocker_untagged_entries
import notificationjournal.core.generated.resources.reconcile_checks_failed_intro
import notificationjournal.core.generated.resources.reconcile_checks_failed_title
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ReconcileBlockerDialog(
    untaggedCount: Int,
    conflictCount: Int,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.dialogConfirmCancelKeys(onDismiss = onDismiss, onConfirm = onDismiss),
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(text = stringResource(Res.string.reconcile_blocker_title))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = stringResource(Res.string.reconcile_blocker_intro))
                if (untaggedCount > 0) {
                    Text(
                        text =
                            pluralStringResource(
                                Res.plurals.reconcile_blocker_untagged_entries,
                                untaggedCount,
                                untaggedCount,
                            ),
                    )
                }
                if (conflictCount > 0) {
                    Text(
                        text =
                            pluralStringResource(
                                Res.plurals.reconcile_blocker_conflicts,
                                conflictCount,
                                conflictCount,
                            ),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = CircleShape,
            ) {
                Text(stringResource(Res.string.ok))
            }
        },
    )
}

@Composable
fun ReconcileChecksWarningDialog(
    confirmButtonText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    ReconcileChecksAlertDialog(
        confirmButtonText = confirmButtonText,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        dismissButtonText = stringResource(Res.string.cancel),
        content = content,
    )
}

@Composable
fun ReconcileCheckSummaries(summaries: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        summaries.forEachIndexed { index, summary ->
            if (index > 0) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                )
            }
            Text(text = summary)
        }
    }
}

@Composable
fun FailingReconcileChecksDialog(
    failingChecks: List<ReconcileCheck>,
    onDismiss: () -> Unit,
) {
    ReconcileChecksAlertDialog(
        confirmButtonText = stringResource(Res.string.ok),
        onConfirm = onDismiss,
        onDismiss = onDismiss,
    ) {
        ReconcileCheckSummaries(summaries = failingChecks.map { it.summary() })
    }
}

@Composable
private fun ReconcileChecksAlertDialog(
    confirmButtonText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissButtonText: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.dialogConfirmCancelKeys(onDismiss = onDismiss, onConfirm = onConfirm),
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(text = stringResource(Res.string.reconcile_checks_failed_title))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = stringResource(Res.string.reconcile_checks_failed_intro))
                content()
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = CircleShape,
            ) {
                Text(confirmButtonText)
            }
        },
        dismissButton =
            dismissButtonText?.let { text ->
                {
                    TextButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                    ) {
                        Text(text)
                    }
                }
            },
    )
}
