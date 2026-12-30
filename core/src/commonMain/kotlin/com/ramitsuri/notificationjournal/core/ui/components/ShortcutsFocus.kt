package com.ramitsuri.notificationjournal.core.ui.components

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

/**
 * Returns a [FocusRequester] for the node that handles a screen's keyboard shortcuts and keeps
 * requesting focus for it, because key events are only delivered to the focused node and its
 * ancestors.
 *
 * Requesting focus only once when the screen is first shown isn't enough. Focus is lost when:
 * - The focused node is removed (for example a focused entry is deleted or moved, or the day pager
 *   swaps the page content). Compose then clears focus entirely, so nothing receives key events.
 * - Something else in the window takes focus (for example a date in the list pane is clicked).
 * - A dialog or another window takes focus.
 *
 * So focus is requested whenever the screen is resumed, and whenever any of [keys] change.
 *
 * @param enabled Pass false when another screen on screen at the same time should own the shortcuts
 *   (for example the list pane in a list-detail layout).
 */
@Composable
fun rememberShortcutsFocusRequester(
    vararg keys: Any?,
    enabled: Boolean = true,
): FocusRequester {
    val focusRequester = remember { FocusRequester() }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(focusRequester, lifecycleOwner, enabled, *keys) {
        if (!enabled) {
            return@LaunchedEffect
        }
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            focusRequester.requestFocus()
        }
    }
    return focusRequester
}

/**
 * Handles Enter (confirm) and Escape (dismiss) for dialogs. When [requestFocus] is true, requests
 * focus on entry so confirmation dialogs without a text input still receive key events. Uses
 * [onPreviewKeyEvent] so dialogs with inputs (such as the time picker) still handle Enter/Escape.
 */
@Composable
fun Modifier.dialogConfirmCancelKeys(
    onDismiss: () -> Unit,
    onConfirm: (() -> Unit)? = null,
    requestFocus: Boolean = true,
): Modifier {
    val focusRequester = remember { FocusRequester() }
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnConfirm by rememberUpdatedState(onConfirm)
    if (requestFocus) {
        LaunchedEffect(focusRequester) {
            focusRequester.requestFocus()
        }
    }
    return this
        .then(if (requestFocus) Modifier.focusRequester(focusRequester).focusable() else Modifier)
        .onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) {
                return@onPreviewKeyEvent false
            }
            when (event.key) {
                Key.Escape -> {
                    currentOnDismiss()
                    true
                }

                Key.Enter, Key.NumPadEnter -> {
                    val confirm = currentOnConfirm ?: return@onPreviewKeyEvent false
                    confirm()
                    true
                }

                else -> false
            }
        }
}
