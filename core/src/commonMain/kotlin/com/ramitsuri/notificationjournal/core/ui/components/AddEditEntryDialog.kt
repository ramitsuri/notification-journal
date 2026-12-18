package com.ramitsuri.notificationjournal.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.ramitsuri.notificationjournal.core.model.Tag
import com.ramitsuri.notificationjournal.core.model.template.JournalEntryTemplate
import com.ramitsuri.notificationjournal.core.spellcheck.MisspelledWordMatch
import com.ramitsuri.notificationjournal.core.spellcheck.findActiveMisspelledWord
import com.ramitsuri.notificationjournal.core.spellcheck.findMisspelledWordMatches
import com.ramitsuri.notificationjournal.core.spellcheck.findTappedMisspelledWord
import com.ramitsuri.notificationjournal.core.ui.theme.Motion
import com.ramitsuri.notificationjournal.core.ui.theme.monoMd
import com.ramitsuri.notificationjournal.core.utils.dayMonthDate
import com.ramitsuri.notificationjournal.core.utils.hourMinute
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import notificationjournal.core.generated.resources.Res
import notificationjournal.core.generated.resources.add_entry_save
import notificationjournal.core.generated.resources.add_entry_save_and_add_another
import notificationjournal.core.generated.resources.add_to_dictionary
import notificationjournal.core.generated.resources.alert
import notificationjournal.core.generated.resources.am
import notificationjournal.core.generated.resources.cancel
import notificationjournal.core.generated.resources.entry_text_placeholder
import notificationjournal.core.generated.resources.now
import notificationjournal.core.generated.resources.ok
import notificationjournal.core.generated.resources.pm
import notificationjournal.core.generated.resources.reset
import notificationjournal.core.generated.resources.tags
import notificationjournal.core.generated.resources.unsaved_warning_message
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

@Suppress("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun AddEditEntryDialog(
    textState: TextFieldState,
    tags: List<Tag>,
    selectedTag: String?,
    showAddAnother: Boolean,
    dateTime: LocalDateTime,
    templates: List<JournalEntryTemplate>,
    textCorrections: Map<String, List<String>>,
    textChangeNeedsWarning: Boolean,
    suggestions: List<String>,
    addEditFontSize: Int,
    onSuggestionClicked: (String?) -> Unit,
    onTagClicked: (String) -> Unit,
    onTemplateClicked: (JournalEntryTemplate) -> Unit,
    onSave: () -> Unit,
    onAddAnother: () -> Unit,
    onCancel: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onTimeSelected: (LocalTime) -> Unit,
    onPreviousDateRequested: () -> Unit,
    onNextDateRequested: () -> Unit,
    onResetDate: () -> Unit,
    onResetDateToToday: (() -> Unit)?,
    onResetTime: () -> Unit,
    onResetTimeToNow: (() -> Unit)?,
    onCorrectionAccepted: (String, String) -> Unit,
    onAddDictionaryWord: (String) -> Unit,
) {
    var showTemplatesKeyboardShortcutHints by remember { mutableStateOf(false) }
    var showTagsKeyboardShortcutHints by remember { mutableStateOf(false) }
    var showCancelWarningDialog by remember { mutableStateOf(false) }
    var templateClickedForWarning: JournalEntryTemplate? by remember { mutableStateOf(null) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }

    val onCancelWithWarning = {
        if (textChangeNeedsWarning) {
            showCancelWarningDialog = true
        } else {
            onCancel()
        }
    }
    val onTemplateClickedWithWarning: (JournalEntryTemplate) -> Unit = {
        if (textChangeNeedsWarning && it.replacesExistingValues) {
            templateClickedForWarning = it
        } else {
            onTemplateClicked(it)
        }
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(currentInfo = NavigationEventInfo.None),
        onBackCompleted = {
            onCancelWithWarning()
        },
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding()
                .focusable()
                .onKeyEvent {
                    showTemplatesKeyboardShortcutHints = it.isMetaPressed && it.isAltPressed
                    showTagsKeyboardShortcutHints = it.isMetaPressed && it.isAltPressed.not()

                    when {
                        // Meta + Shift + S -> AddAnother
                        it.isMetaPressed &&
                            it.isShiftPressed &&
                            it.key == Key.S &&
                            it.type == KeyEventType.KeyUp -> {
                            onAddAnother()
                            true
                        }

                        // Meta + S -> Save
                        it.isMetaPressed &&
                            it.key == Key.S &&
                            it.type == KeyEventType.KeyUp -> {
                            onSave()
                            true
                        }

                        // Meta + (Left or J) -> Previous day
                        it.isMetaPressed &&
                            (it.key == Key.DirectionLeft || it.key == Key.J) &&
                            it.type == KeyEventType.KeyDown -> {
                            onPreviousDateRequested()
                            true
                        }

                        // Meta + (Right or K) -> Next day
                        it.isMetaPressed &&
                            (it.key == Key.DirectionRight || it.key == Key.K) &&
                            it.type == KeyEventType.KeyDown -> {
                            onNextDateRequested()
                            true
                        }

                        // Escape -> Cancel
                        it.key == Key.Escape &&
                            it.type == KeyEventType.KeyUp -> {
                            onCancelWithWarning()
                            true
                        }

                        it.key == Key.One &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed.not() &&
                            it.isMetaPressed -> {
                            val index = 0
                            val tag = tags.getOrNull(index) ?: tags.lastOrNull()
                            if (tag != null) {
                                onTagClicked(tag.value)
                            }
                            true
                        }

                        it.key == Key.Two &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed.not() &&
                            it.isMetaPressed -> {
                            val index = 1
                            val tag = tags.getOrNull(index) ?: tags.lastOrNull()
                            if (tag != null) {
                                onTagClicked(tag.value)
                            }
                            true
                        }

                        it.key == Key.Three &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed.not() &&
                            it.isMetaPressed -> {
                            val index = 2
                            val tag = tags.getOrNull(index) ?: tags.lastOrNull()
                            if (tag != null) {
                                onTagClicked(tag.value)
                            }
                            true
                        }

                        it.key == Key.Four &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed.not() &&
                            it.isMetaPressed -> {
                            val index = 3
                            val tag = tags.getOrNull(index) ?: tags.lastOrNull()
                            if (tag != null) {
                                onTagClicked(tag.value)
                            }
                            true
                        }

                        it.key == Key.Five &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed.not() &&
                            it.isMetaPressed -> {
                            val index = 4
                            val tag = tags.getOrNull(index) ?: tags.lastOrNull()
                            if (tag != null) {
                                onTagClicked(tag.value)
                            }
                            true
                        }

                        it.key == Key.Six &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed.not() &&
                            it.isMetaPressed -> {
                            val index = 5
                            val tag = tags.getOrNull(index) ?: tags.lastOrNull()
                            if (tag != null) {
                                onTagClicked(tag.value)
                            }
                            true
                        }

                        it.key == Key.Seven &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed.not() &&
                            it.isMetaPressed -> {
                            val index = 6
                            val tag = tags.getOrNull(index) ?: tags.lastOrNull()
                            if (tag != null) {
                                onTagClicked(tag.value)
                            }
                            true
                        }

                        it.key == Key.Eight &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed.not() &&
                            it.isMetaPressed -> {
                            val index = 7
                            val tag = tags.getOrNull(index) ?: tags.lastOrNull()
                            if (tag != null) {
                                onTagClicked(tag.value)
                            }
                            true
                        }

                        it.key == Key.Nine &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed.not() &&
                            it.isMetaPressed -> {
                            val index = 8
                            val tag = tags.getOrNull(index) ?: tags.lastOrNull()
                            if (tag != null) {
                                onTagClicked(tag.value)
                            }
                            true
                        }

                        it.key == Key.Zero &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed.not() &&
                            it.isMetaPressed -> {
                            val index = 9
                            val tag = tags.getOrNull(index) ?: tags.lastOrNull()
                            if (tag != null) {
                                onTagClicked(tag.value)
                            }
                            true
                        }

                        it.key == Key.U &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed.not() &&
                            it.isMetaPressed -> {
                            val index = 10
                            val tag = tags.getOrNull(index) ?: tags.lastOrNull()
                            if (tag != null) {
                                onTagClicked(tag.value)
                            }
                            true
                        }

                        it.key == Key.I &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed.not() &&
                            it.isMetaPressed -> {
                            val index = 11
                            val tag = tags.getOrNull(index) ?: tags.lastOrNull()
                            if (tag != null) {
                                onTagClicked(tag.value)
                            }
                            true
                        }

                        it.key == Key.O &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed.not() &&
                            it.isMetaPressed -> {
                            val index = 12
                            val tag = tags.getOrNull(index) ?: tags.lastOrNull()
                            if (tag != null) {
                                onTagClicked(tag.value)
                            }
                            true
                        }

                        it.key == Key.P &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed.not() &&
                            it.isMetaPressed -> {
                            val index = 13
                            val tag = tags.getOrNull(index) ?: tags.lastOrNull()
                            if (tag != null) {
                                onTagClicked(tag.value)
                            }
                            true
                        }

                        it.key == Key.One &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed &&
                            it.isMetaPressed -> {
                            val index = 0
                            val template = templates.getOrNull(index) ?: templates.lastOrNull()
                            if (template != null) {
                                onTemplateClickedWithWarning(template)
                            }
                            true
                        }

                        it.key == Key.Two &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed &&
                            it.isMetaPressed -> {
                            val index = 1
                            val template = templates.getOrNull(index) ?: templates.lastOrNull()
                            if (template != null) {
                                onTemplateClickedWithWarning(template)
                            }
                            true
                        }

                        it.key == Key.Three &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed &&
                            it.isMetaPressed -> {
                            val index = 2
                            val template = templates.getOrNull(index) ?: templates.lastOrNull()
                            if (template != null) {
                                onTemplateClickedWithWarning(template)
                            }
                            true
                        }

                        it.key == Key.Four &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed &&
                            it.isMetaPressed -> {
                            val index = 3
                            val template = templates.getOrNull(index) ?: templates.lastOrNull()
                            if (template != null) {
                                onTemplateClickedWithWarning(template)
                            }
                            true
                        }

                        it.key == Key.Five &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed &&
                            it.isMetaPressed -> {
                            val index = 4
                            val template = templates.getOrNull(index) ?: templates.lastOrNull()
                            if (template != null) {
                                onTemplateClickedWithWarning(template)
                            }
                            true
                        }

                        it.key == Key.Six &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed &&
                            it.isMetaPressed -> {
                            val index = 5
                            val template = templates.getOrNull(index) ?: templates.lastOrNull()
                            if (template != null) {
                                onTemplateClickedWithWarning(template)
                            }
                            true
                        }

                        it.key == Key.Seven &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed &&
                            it.isMetaPressed -> {
                            val index = 6
                            val template = templates.getOrNull(index) ?: templates.lastOrNull()
                            if (template != null) {
                                onTemplateClickedWithWarning(template)
                            }
                            true
                        }

                        it.key == Key.Eight &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed &&
                            it.isMetaPressed -> {
                            val index = 7
                            val template = templates.getOrNull(index) ?: templates.lastOrNull()
                            if (template != null) {
                                onTemplateClickedWithWarning(template)
                            }
                            true
                        }

                        it.key == Key.Nine &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed &&
                            it.isMetaPressed -> {
                            val index = 8
                            val template = templates.getOrNull(index) ?: templates.lastOrNull()
                            if (template != null) {
                                onTemplateClickedWithWarning(template)
                            }
                            true
                        }

                        it.key == Key.Zero &&
                            it.type == KeyEventType.KeyUp &&
                            it.isAltPressed &&
                            it.isMetaPressed -> {
                            val index = 9
                            val template = templates.getOrNull(index) ?: templates.lastOrNull()
                            if (template != null) {
                                onTemplateClickedWithWarning(template)
                            }
                            true
                        }

                        else -> {
                            false
                        }
                    }
                },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
        ) {
            Header(
                dateTime = dateTime,
                onBackClick = onCancelWithWarning,
                onDateClick = { showDate = true },
                onTimeClick = { showTime = true },
            )

            Content(
                modifier = Modifier.weight(1f),
                textState = textState,
                fontSize = addEditFontSize.sp,
                tags = tags,
                selectedTag = selectedTag,
                templates = templates,
                textCorrections = textCorrections,
                showTagsKeyboardShortcutHint = showTagsKeyboardShortcutHints,
                showTemplatesKeyboardShortcutHint = showTemplatesKeyboardShortcutHints,
                suggestions = suggestions,
                onSuggestionClicked = onSuggestionClicked,
                onTagClicked = onTagClicked,
                onTemplateClicked = onTemplateClickedWithWarning,
                onCorrectionAccepted = onCorrectionAccepted,
                onAddDictionaryWord = onAddDictionaryWord,
            )

            BottomActionButtons(
                showAddAnother = showAddAnother,
                onSave = onSave,
                onAddAnother = onAddAnother,
            )
        }

        if (showDate) {
            Date(
                selectedDate = dateTime.date,
                onDismiss = { showDate = false },
                onResetDate = onResetDate,
                onResetDateToToday = onResetDateToToday,
                onDateSelected = {
                    showDate = false
                    onDateSelected(it)
                },
            )
        }

        if (showTime) {
            Time(
                selectedTime = dateTime.time,
                onTimeSelected = onTimeSelected,
                onDismiss = { showTime = false },
                onResetTime = onResetTime,
                onResetTimeToNow = onResetTimeToNow,
            )
        }

        if (showCancelWarningDialog) {
            DiscardTextWarningDialog(
                onDismiss = { showCancelWarningDialog = false },
                onCancel = { showCancelWarningDialog = false },
                onConfirm = {
                    showCancelWarningDialog = false
                    onCancel()
                },
            )
        }

        templateClickedForWarning?.let { template ->
            DiscardTextWarningDialog(
                onDismiss = { templateClickedForWarning = null },
                onCancel = { templateClickedForWarning = null },
                onConfirm = {
                    templateClickedForWarning = null
                    onTemplateClicked(template)
                },
            )
        }
    }
}

@Composable
private fun Header(
    dateTime: LocalDateTime,
    onBackClick: () -> Unit,
    onDateClick: () -> Unit,
    onTimeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(
            onClick = onBackClick,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(Res.string.cancel),
                modifier = Modifier.size(20.dp),
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable(onClick = onDateClick)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = dayMonthDate(toFormat = dateTime.date),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Box(
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable(onClick = onTimeClick)
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text =
                        hourMinute(
                            dateTime,
                            amString = stringResource(Res.string.am),
                            pmString = stringResource(Res.string.pm),
                        ),
                    style = MaterialTheme.typography.monoMd,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DiscardTextWarningDialog(
    onDismiss: () -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = stringResource(Res.string.alert))
        },
        text = {
            Text(stringResource(Res.string.unsaved_warning_message))
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
            ) {
                Text(stringResource(Res.string.ok))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
            ) {
                Text(stringResource(Res.string.cancel))
            }
        },
    )
}

@Composable
private fun Content(
    modifier: Modifier = Modifier,
    textState: TextFieldState,
    fontSize: TextUnit,
    tags: List<Tag>,
    selectedTag: String?,
    textCorrections: Map<String, List<String>>,
    templates: List<JournalEntryTemplate>,
    showTagsKeyboardShortcutHint: Boolean,
    showTemplatesKeyboardShortcutHint: Boolean,
    suggestions: List<String>,
    onSuggestionClicked: (String?) -> Unit,
    onTagClicked: (String) -> Unit,
    onTemplateClicked: (JournalEntryTemplate) -> Unit,
    onCorrectionAccepted: (String, String) -> Unit,
    onAddDictionaryWord: (String) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val textFieldFocusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 20.dp),
    ) {
        LaunchedEffect(Unit) {
            if (keyboard != null) {
                textFieldFocusRequester.requestFocus()
                keyboard.show()
            }
        }

        TextField(
            textState = textState,
            fontSize = fontSize,
            textFieldFocusRequester = textFieldFocusRequester,
            textCorrections = textCorrections,
            suggestions = suggestions,
            onSuggestionClicked = onSuggestionClicked,
            onCorrectionAccepted = onCorrectionAccepted,
            onAddDictionaryWord = onAddDictionaryWord,
        )

        if (templates.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            Templates(
                templates = templates,
                showKeyboardShortcutHint = showTemplatesKeyboardShortcutHint,
                onTemplateClicked = {
                    onTemplateClicked(it)
                    textFieldFocusRequester.requestFocus()
                },
                modifier =
                    Modifier.onKeyEvent {
                        when {
                            it.key == Key.Tab && it.type == KeyEventType.KeyDown && it.isShiftPressed -> {
                                focusManager.moveFocus(FocusDirection.Up)
                                true
                            }

                            it.key == Key.Tab && it.type == KeyEventType.KeyDown -> {
                                focusManager.moveFocus(FocusDirection.Down)
                                true
                            }

                            it.key == Key.DirectionLeft && it.type == KeyEventType.KeyDown -> {
                                focusManager.moveFocus(FocusDirection.Previous)
                                true
                            }

                            it.key == Key.DirectionRight && it.type == KeyEventType.KeyDown -> {
                                focusManager.moveFocus(FocusDirection.Next)
                                true
                            }

                            else -> false
                        }
                    },
            )
        }

        if (tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            Tags(
                tags = tags,
                selectedTag = selectedTag,
                onTagClicked = onTagClicked,
                showKeyboardShortcutHint = showTagsKeyboardShortcutHint,
                modifier =
                    Modifier.onKeyEvent {
                        when {
                            it.key == Key.Tab && it.type == KeyEventType.KeyDown && it.isShiftPressed -> {
                                focusManager.moveFocus(FocusDirection.Up)
                                true
                            }

                            it.key == Key.Tab && it.type == KeyEventType.KeyDown -> {
                                focusManager.moveFocus(FocusDirection.Down)
                                true
                            }

                            it.key == Key.DirectionLeft && it.type == KeyEventType.KeyDown -> {
                                focusManager.moveFocus(FocusDirection.Previous)
                                true
                            }

                            it.key == Key.DirectionRight && it.type == KeyEventType.KeyDown -> {
                                focusManager.moveFocus(FocusDirection.Next)
                                true
                            }

                            else -> false
                        }
                    },
            )
        }
    }
}

@Composable
private fun BottomActionButtons(
    showAddAnother: Boolean,
    onSave: () -> Unit,
    onAddAnother: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (showAddAnother) {
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .clickable(role = Role.Button, onClick = onAddAnother)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.add_entry_save_and_add_another),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(role = Role.Button, onClick = onSave)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.add_entry_save),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun TextField(
    fontSize: TextUnit,
    textState: TextFieldState,
    textFieldFocusRequester: FocusRequester,
    textCorrections: Map<String, List<String>>,
    suggestions: List<String>,
    onSuggestionClicked: (String?) -> Unit,
    onCorrectionAccepted: (String, String) -> Unit,
    onAddDictionaryWord: (String) -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }
    val textScrollState = rememberScrollState()
    var textLayoutResult by remember(textState) { mutableStateOf<TextLayoutResult?>(null) }
    val incorrectWordMatches =
        remember(textState.text, textCorrections) {
            findMisspelledWordMatches(textState.text, textCorrections.keys)
        }
    var activeMatch by remember(textState) { mutableStateOf<MisspelledWordMatch?>(null) }
    var lastTapMark by remember(textState) { mutableStateOf<TimeMark?>(null) }

    val currentMatches by rememberUpdatedState(incorrectWordMatches)
    val currentLayoutResult by rememberUpdatedState(textLayoutResult)
    val horizontalSlopPx = with(LocalDensity.current) { 8.dp.toPx() }

    LaunchedEffect(textState) {
        var previousText = textState.text.toString()
        var previousSelection = textState.selection
        snapshotFlow { textState.text.toString() to textState.selection }
            .collect { (text, selection) ->
                if (text != previousText) {
                    previousText = text
                    previousSelection = selection
                    activeMatch = null
                } else if (selection != previousSelection) {
                    previousSelection = selection
                    val tapJustOccurred = lastTapMark?.let { it.elapsedNow() < 150.milliseconds } == true
                    if (!tapJustOccurred) {
                        activeMatch = findActiveMisspelledWord(currentMatches, selection)
                    }
                }
            }
    }

    LaunchedEffect(incorrectWordMatches) {
        val currentActive = activeMatch
        if (currentActive != null && currentActive !in incorrectWordMatches) {
            activeMatch = null
        }
    }

    var displayedMatch by remember(textState) { mutableStateOf<MisspelledWordMatch?>(null) }
    var displayedCorrections by remember(textState) { mutableStateOf<List<String>>(emptyList()) }
    if (activeMatch != null) {
        displayedMatch = activeMatch
        displayedCorrections = textCorrections[activeMatch?.word].orEmpty()
    }

    val containerShape = RoundedCornerShape(24.dp)
    val containerColor by animateColorAsState(
        targetValue =
            if (isFocused) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        animationSpec = Motion.stateChange(),
    )
    val borderColor by animateColorAsState(
        targetValue =
            if (isFocused) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            },
        animationSpec = Motion.stateChange(),
    )
    val borderWidth = if (isFocused) 1.5.dp else 1.dp

    val errorTextColor = MaterialTheme.colorScheme.error
    val errorBgColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
    val activeErrorTextColor = MaterialTheme.colorScheme.onErrorContainer
    val activeErrorBgColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
    val textStyle =
        MaterialTheme.typography.bodyLarge
            .copy(color = MaterialTheme.colorScheme.onSurface, fontSize = fontSize)

    ExposedDropdownMenuBox(
        expanded = suggestions.isNotEmpty(),
        onExpandedChange = { },
        modifier = Modifier.focusable(false),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, true)
                    .clip(containerShape)
                    .background(containerColor)
                    .border(width = borderWidth, color = borderColor, shape = containerShape),
        ) {
            BasicTextField(
                state = textState,
                scrollState = textScrollState,
                onTextLayout = { getResult ->
                    textLayoutResult = getResult()
                },
                outputTransformation =
                    OutputTransformation {
                        incorrectWordMatches.forEach { match ->
                            val end = minOf(match.range.last, originalText.lastIndex)
                            if (match.range.first <= end) {
                                val isActive = match == activeMatch
                                addStyle(
                                    spanStyle =
                                        SpanStyle(
                                            color = if (isActive) activeErrorTextColor else errorTextColor,
                                            background = if (isActive) activeErrorBgColor else errorBgColor,
                                            textDecoration = TextDecoration.Underline,
                                        ),
                                    start = match.range.first,
                                    end = end + 1,
                                )
                            }
                        }
                    },
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                    ),
                textStyle = textStyle,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 10),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester = textFieldFocusRequester)
                        .onFocusChanged { isFocused = it.isFocused },
                decorator = { innerTextField ->
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp)
                                .defaultMinSize(minHeight = 68.dp)
                                .pointerInput(textState, horizontalSlopPx) {
                                    val touchSlop = viewConfiguration.touchSlop
                                    awaitPointerEventScope {
                                        while (true) {
                                            val down =
                                                awaitPointerEvent(PointerEventPass.Final)
                                                    .changes
                                                    .firstOrNull { it.changedToDownIgnoreConsumed() }
                                                    ?: continue
                                            val downId = down.id
                                            val downPosition = down.position
                                            var exceededSlop = false
                                            while (true) {
                                                val event = awaitPointerEvent(PointerEventPass.Final)
                                                val change = event.changes.firstOrNull { it.id == downId } ?: break
                                                if ((change.position - downPosition).getDistance() > touchSlop) {
                                                    exceededSlop = true
                                                }
                                                if (change.changedToUpIgnoreConsumed()) {
                                                    if (!exceededSlop) {
                                                        lastTapMark = TimeSource.Monotonic.markNow()
                                                        val contentPos =
                                                            Offset(
                                                                x = change.position.x,
                                                                y = change.position.y + textScrollState.value,
                                                            )
                                                        activeMatch =
                                                            currentLayoutResult?.let { layout ->
                                                                findTappedMisspelledWord(
                                                                    textLayoutResult = layout,
                                                                    matches = currentMatches,
                                                                    position = contentPos,
                                                                    horizontalSlopPx = horizontalSlopPx,
                                                                )
                                                            }
                                                    }
                                                    break
                                                }
                                                if (!change.pressed) {
                                                    break
                                                }
                                            }
                                        }
                                    }
                                },
                    ) {
                        if (textState.text.isEmpty()) {
                            Text(
                                text = stringResource(Res.string.entry_text_placeholder),
                                style =
                                    textStyle.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    ),
                            )
                        }
                        innerTextField()
                    }
                },
            )

            AnimatedVisibility(
                visible = activeMatch != null,
                enter =
                    expandVertically(animationSpec = Motion.surfaceEnter()) +
                        fadeIn(animationSpec = Motion.surfaceEnter()),
                exit =
                    shrinkVertically(animationSpec = Motion.surfaceExit()) +
                        fadeOut(animationSpec = Motion.surfaceExit()),
            ) {
                displayedMatch?.let { match ->
                    InlineSpellCorrectionsBar(
                        word = match.word,
                        corrections = displayedCorrections,
                        onCorrectionAccepted = { correction ->
                            onCorrectionAccepted(match.word, correction)
                            textFieldFocusRequester.requestFocus()
                        },
                        onAddDictionaryWord = {
                            onAddDictionaryWord(match.word)
                            textFieldFocusRequester.requestFocus()
                        },
                    )
                }
            }
        }
        ExposedDropdownMenu(
            expanded = suggestions.isNotEmpty(),
            onDismissRequest = { onSuggestionClicked(null) },
            modifier = Modifier.focusable(false),
        ) {
            suggestions.forEach { suggestion ->
                DropdownMenuItem(
                    text = { Text(suggestion) },
                    onClick = {
                        onSuggestionClicked(suggestion)
                        textFieldFocusRequester.requestFocus()
                    },
                    contentPadding = PaddingValues(8.dp),
                )
            }
        }
    }
}

@Composable
private fun InlineSpellCorrectionsBar(
    word: String,
    corrections: List<String>,
    onCorrectionAccepted: (String) -> Unit,
    onAddDictionaryWord: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
        )
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Spellcheck,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.error,
            )
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(corrections, key = { it }) { correction ->
                    Box(
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .clickable { onCorrectionAccepted(correction) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = correction,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                        )
                    }
                }
                item(key = "add_to_dictionary") {
                    Row(
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                    shape = CircleShape,
                                ).clickable(onClick = onAddDictionaryWord)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(Res.string.add_to_dictionary),
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = word,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Time(
    selectedTime: LocalTime,
    onTimeSelected: (LocalTime) -> Unit,
    onResetTime: () -> Unit,
    onResetTimeToNow: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(28.dp)) {
            val state =
                rememberTimePickerState(
                    initialHour = selectedTime.hour,
                    initialMinute = selectedTime.minute,
                    is24Hour = false,
                )
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TimePicker(state)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    onResetTimeToNow?.let {
                        TextButton(
                            onClick = {
                                onResetTimeToNow()
                                onDismiss()
                            },
                        ) {
                            Text(stringResource(Res.string.now))
                        }
                    }
                    TextButton(
                        onClick = {
                            onResetTime()
                            onDismiss()
                        },
                    ) {
                        Text(stringResource(Res.string.reset))
                    }
                    TextButton(
                        onClick = {
                            onTimeSelected(LocalTime(state.hour, state.minute))
                            onDismiss()
                        },
                    ) {
                        Text(stringResource(Res.string.ok))
                    }
                }
            }
        }
    }
}

@Composable
private fun Tags(
    tags: List<Tag>,
    selectedTag: String?,
    showKeyboardShortcutHint: Boolean,
    onTagClicked: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val additionalKeys = listOf("U", "I", "O", "P")
    Column(modifier = modifier) {
        Text(
            text = stringResource(Res.string.tags),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tags.forEachIndexed { index, tag ->
                Box {
                    TagChip(
                        tagValue = tag.value,
                        selected = tag.value == selectedTag,
                        onClick = { onTagClicked(tag.value) },
                        orderedTags = tags,
                        horizontalPadding = 16.dp,
                        verticalPadding = 8.dp,
                        iconSize = 18.dp,
                        iconSpacing = 8.dp,
                        textStyle = MaterialTheme.typography.labelLarge,
                    )

                    val hint =
                        if (index == 9) {
                            "0"
                        } else if (index < 9) {
                            (index + 1).toString()
                        } else if (index <= 14) {
                            additionalKeys[index - 10]
                        } else {
                            null
                        }
                    if (showKeyboardShortcutHint && hint != null) {
                        Badge(modifier = Modifier.align(Alignment.TopEnd)) {
                            Text(hint)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Templates(
    templates: List<JournalEntryTemplate>,
    onTemplateClicked: (JournalEntryTemplate) -> Unit,
    showKeyboardShortcutHint: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
    ) {
        templates.forEachIndexed { index, template ->
            Box(
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 96.dp, minHeight = 96.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable { onTemplateClicked(template) }
                        .padding(12.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    val badgeBg =
                        if (index % 2 == 0) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    val badgeFg =
                        if (index % 2 == 0) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    Box(
                        modifier =
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(badgeBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = template.shortDisplayText,
                            style = MaterialTheme.typography.titleMedium,
                            color = badgeFg,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = template.displayText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }
                val hint =
                    if (index == 9) {
                        "0"
                    } else if (index < 9) {
                        (index + 1).toString()
                    } else {
                        null
                    }
                if (showKeyboardShortcutHint && hint != null) {
                    Badge(modifier = Modifier.align(Alignment.TopEnd)) {
                        Text(hint)
                    }
                }
            }
        }
    }
}
