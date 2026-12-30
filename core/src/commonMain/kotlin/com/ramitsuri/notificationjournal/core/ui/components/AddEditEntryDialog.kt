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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Spellcheck
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.ramitsuri.notificationjournal.core.model.NotifyTime
import com.ramitsuri.notificationjournal.core.model.Tag
import com.ramitsuri.notificationjournal.core.model.template.JournalEntryTemplate
import com.ramitsuri.notificationjournal.core.spellcheck.MisspelledWordMatch
import com.ramitsuri.notificationjournal.core.spellcheck.buildMisspelledWordsRegex
import com.ramitsuri.notificationjournal.core.spellcheck.findActiveMisspelledWord
import com.ramitsuri.notificationjournal.core.spellcheck.findMisspelledWordMatches
import com.ramitsuri.notificationjournal.core.spellcheck.findTappedMisspelledWord
import com.ramitsuri.notificationjournal.core.ui.theme.Motion
import com.ramitsuri.notificationjournal.core.ui.theme.TagPalette
import com.ramitsuri.notificationjournal.core.ui.theme.monoMd
import com.ramitsuri.notificationjournal.core.ui.theme.neutralEditorPalette
import com.ramitsuri.notificationjournal.core.ui.theme.rememberTagPalette
import com.ramitsuri.notificationjournal.core.ui.theme.toColorScheme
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
import notificationjournal.core.generated.resources.delete
import notificationjournal.core.generated.resources.delete_warning_message
import notificationjournal.core.generated.resources.entry_text_placeholder
import notificationjournal.core.generated.resources.notify
import notificationjournal.core.generated.resources.now
import notificationjournal.core.generated.resources.ok
import notificationjournal.core.generated.resources.pm
import notificationjournal.core.generated.resources.reset
import notificationjournal.core.generated.resources.unsaved_warning_message
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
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
    onDelete: (() -> Unit)? = null,
    onNotifyTimePicked: ((Duration) -> Unit)? = null,
) {
    var showTemplatesKeyboardShortcutHints by remember { mutableStateOf(false) }
    var showTagsKeyboardShortcutHints by remember { mutableStateOf(false) }
    var showCancelWarningDialog by remember { mutableStateOf(false) }
    var showDeleteWarningDialog by remember { mutableStateOf(false) }
    var templateClickedForWarning: JournalEntryTemplate? by remember { mutableStateOf(null) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    var showTimeKeyboardMode by remember { mutableStateOf(false) }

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

    val isTagSelected = selectedTag != null && !Tag.isNoTag(selectedTag)
    val targetPalette =
        if (isTagSelected) {
            rememberTagPalette(tagValue = selectedTag!!, orderedTags = tags)
        } else {
            neutralEditorPalette(MaterialTheme.colorScheme)
        }
    val editorBg by animateColorAsState(targetPalette.containerBg, Motion.stateChange())
    val editorNested by animateColorAsState(targetPalette.containerNested, Motion.stateChange())
    val editorDock by animateColorAsState(targetPalette.dock, Motion.stateChange())
    val editorFg by animateColorAsState(targetPalette.fgColor, Motion.stateChange())
    val editorAccent by animateColorAsState(targetPalette.accent, Motion.stateChange())
    val editorOnAccent by animateColorAsState(targetPalette.onAccent, Motion.stateChange())

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = editorBg,
        modifier =
            Modifier
                .fillMaxSize()
                .background(editorBg)
                .statusBarsPadding()
                .imePadding()
                .navigationBarsPadding()
                .focusable()
                .onPreviewKeyEvent {
                    when {
                        // Meta + D -> Delete entry confirmation
                        it.isMetaPressed &&
                            !it.isShiftPressed &&
                            !it.isAltPressed &&
                            it.key == Key.D &&
                            it.type == KeyEventType.KeyDown &&
                            onDelete != null -> {
                            showDeleteWarningDialog = true
                            true
                        }

                        // Meta + T -> Open time picker in manual keyboard entry mode
                        it.isMetaPressed &&
                            it.key == Key.T &&
                            it.type == KeyEventType.KeyDown -> {
                            showTimeKeyboardMode = true
                            showTime = true
                            true
                        }

                        else -> false
                    }
                }.onKeyEvent {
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
                    .background(editorBg),
        ) {
            Header(
                dateTime = dateTime,
                containerNested = editorNested,
                fgColor = editorFg,
                onBackClick = onCancelWithWarning,
                onDateClick = { showDate = true },
                onTimeClick = {
                    showTimeKeyboardMode = false
                    showTime = true
                },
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
                containerNested = editorNested,
                dockColor = editorDock,
                fgColor = editorFg,
                accentColor = editorAccent,
                onSuggestionClicked = onSuggestionClicked,
                onTagClicked = onTagClicked,
                onTemplateClicked = onTemplateClickedWithWarning,
                onCorrectionAccepted = onCorrectionAccepted,
                onAddDictionaryWord = onAddDictionaryWord,
            )

            BottomActionButtons(
                showAddAnother = showAddAnother,
                editorBg = editorBg,
                containerNested = editorNested,
                fgColor = editorFg,
                accentColor = editorAccent,
                onAccentColor = editorOnAccent,
                onSave = onSave,
                onAddAnother = onAddAnother,
                onDelete =
                    onDelete?.let {
                        { showDeleteWarningDialog = true }
                    },
                onNotifyTimePicked = onNotifyTimePicked,
            )
        }

        val dialogPalette = if (isTagSelected) targetPalette else null
        if (showDate) {
            Date(
                selectedDate = dateTime.date,
                palette = dialogPalette,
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
                palette = dialogPalette,
                initialKeyboardMode = showTimeKeyboardMode,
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

        if (showDeleteWarningDialog && onDelete != null) {
            DeleteEntryWarningDialog(
                onDismiss = { showDeleteWarningDialog = false },
                onCancel = { showDeleteWarningDialog = false },
                onConfirm = {
                    showDeleteWarningDialog = false
                    onDelete()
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
    containerNested: Color,
    fgColor: Color,
    onBackClick: () -> Unit,
    onDateClick: () -> Unit,
    onTimeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(
            onClick = onBackClick,
            circleSize = 44.dp,
            touchTargetSize = 44.dp,
            containerColor = containerNested,
            contentColor = fgColor,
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
            Row(
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .background(containerNested)
                        .clickable(role = Role.Button, onClick = onDateClick)
                        .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = dayMonthDate(toFormat = dateTime.date),
                    style = MaterialTheme.typography.titleMedium,
                    color = fgColor,
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(18.dp),
                )
            }

            Row(
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .background(containerNested)
                        .clickable(role = Role.Button, onClick = onTimeClick)
                        .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text =
                        hourMinute(
                            dateTime,
                            amString = stringResource(Res.string.am),
                            pmString = stringResource(Res.string.pm),
                        ),
                    style = MaterialTheme.typography.monoMd,
                    color = fgColor,
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(18.dp),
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
        modifier = Modifier.dialogConfirmCancelKeys(onDismiss = onCancel, onConfirm = onConfirm),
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
private fun DeleteEntryWarningDialog(
    onDismiss: () -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.dialogConfirmCancelKeys(onDismiss = onCancel, onConfirm = onConfirm),
        title = {
            Text(text = stringResource(Res.string.alert))
        },
        text = {
            Text(stringResource(Res.string.delete_warning_message))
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
    containerNested: Color,
    dockColor: Color,
    fgColor: Color,
    accentColor: Color,
    onSuggestionClicked: (String?) -> Unit,
    onTagClicked: (String) -> Unit,
    onTemplateClicked: (JournalEntryTemplate) -> Unit,
    onCorrectionAccepted: (String, String) -> Unit,
    onAddDictionaryWord: (String) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val textFieldFocusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        if (keyboard != null) {
            textFieldFocusRequester.requestFocus()
            keyboard.show()
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
    ) {
        val maxComposerHeight = (maxHeight * 0.60f).coerceAtLeast(120.dp)
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = maxHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextField(
                    textState = textState,
                    fontSize = fontSize,
                    maxHeight = maxComposerHeight,
                    containerNested = containerNested,
                    fgColor = fgColor,
                    accentColor = accentColor,
                    textFieldFocusRequester = textFieldFocusRequester,
                    textCorrections = textCorrections,
                    suggestions = suggestions,
                    onSuggestionClicked = onSuggestionClicked,
                    onCorrectionAccepted = onCorrectionAccepted,
                    onAddDictionaryWord = onAddDictionaryWord,
                )

                if (templates.isNotEmpty()) {
                    Templates(
                        templates = templates,
                        containerNested = containerNested,
                        fgColor = fgColor,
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
            }

            if (tags.isNotEmpty()) {
                Tags(
                    tags = tags,
                    selectedTag = selectedTag,
                    dockColor = dockColor,
                    onTagClicked = onTagClicked,
                    showKeyboardShortcutHint = showTagsKeyboardShortcutHint,
                    modifier =
                        Modifier
                            .padding(top = 12.dp)
                            .onKeyEvent {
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
}

@Composable
private fun BottomActionButtons(
    showAddAnother: Boolean,
    editorBg: Color,
    containerNested: Color,
    fgColor: Color,
    accentColor: Color,
    onAccentColor: Color,
    onSave: () -> Unit,
    onAddAnother: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onNotifyTimePicked: ((Duration) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val hasSecondaryActions = showAddAnother || onDelete != null || onNotifyTimePicked != null
    val leadingShape =
        RoundedCornerShape(
            topStart = 50.dp,
            bottomStart = 50.dp,
            topEnd = 8.dp,
            bottomEnd = 8.dp,
        )
    val middleShape = RoundedCornerShape(8.dp)
    val saveShape =
        if (hasSecondaryActions) {
            RoundedCornerShape(
                topStart = 8.dp,
                bottomStart = 8.dp,
                topEnd = 50.dp,
                bottomEnd = 50.dp,
            )
        } else {
            CircleShape
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .background(editorBg)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (showAddAnother) {
            Row(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(leadingShape)
                        .background(containerNested)
                        .clickable(role = Role.Button, onClick = onAddAnother)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(Res.string.add_entry_save_and_add_another),
                    style = MaterialTheme.typography.labelLarge,
                    color = fgColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else if (onNotifyTimePicked != null || onDelete != null) {
            Row(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (onNotifyTimePicked != null) {
                    var showNotifyTimes by remember { mutableStateOf(false) }
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight()
                                    .clip(leadingShape)
                                    .background(containerNested)
                                    .clickable(role = Role.Button, onClick = { showNotifyTimes = true })
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = stringResource(Res.string.notify),
                                tint = fgColor,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = showNotifyTimes,
                            onDismissRequest = { showNotifyTimes = false },
                        ) {
                            NotifyTime.entries.forEach { notifyTime ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(notifyTime.res)) },
                                    onClick = {
                                        showNotifyTimes = false
                                        onNotifyTimePicked(notifyTime.duration)
                                    },
                                )
                            }
                        }
                    }
                }
                if (onDelete != null) {
                    val deleteShape = if (onNotifyTimePicked != null) middleShape else leadingShape
                    Row(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(deleteShape)
                                .background(containerNested)
                                .clickable(role = Role.Button, onClick = onDelete)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(Res.string.delete),
                            tint = fgColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
        Row(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(saveShape)
                    .background(accentColor)
                    .clickable(role = Role.Button, onClick = onSave)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = onAccentColor,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(Res.string.add_entry_save),
                style = MaterialTheme.typography.labelLarge,
                color = onAccentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TextField(
    fontSize: TextUnit,
    maxHeight: Dp,
    containerNested: Color,
    fgColor: Color,
    accentColor: Color,
    textState: TextFieldState,
    textFieldFocusRequester: FocusRequester,
    textCorrections: Map<String, List<String>>,
    suggestions: List<String>,
    onSuggestionClicked: (String?) -> Unit,
    onCorrectionAccepted: (String, String) -> Unit,
    onAddDictionaryWord: (String) -> Unit,
) {
    val textScrollState = rememberScrollState()
    var textLayoutResult by remember(textState) { mutableStateOf<TextLayoutResult?>(null) }
    val misspelledWordsRegex =
        remember(textCorrections.keys) {
            buildMisspelledWordsRegex(textCorrections.keys)
        }
    val incorrectWordMatches =
        remember(textState.text, misspelledWordsRegex) {
            findMisspelledWordMatches(textState.text, misspelledWordsRegex)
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

    val containerShape = RoundedCornerShape(28.dp)

    val errorTextColor = MaterialTheme.colorScheme.error
    val errorBgColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
    val activeErrorTextColor = MaterialTheme.colorScheme.onErrorContainer
    val activeErrorBgColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
    val currentMisspelledWordsRegex by rememberUpdatedState(misspelledWordsRegex)
    val currentErrorTextColor by rememberUpdatedState(errorTextColor)
    val currentErrorBgColor by rememberUpdatedState(errorBgColor)
    val currentActiveErrorTextColor by rememberUpdatedState(activeErrorTextColor)
    val currentActiveErrorBgColor by rememberUpdatedState(activeErrorBgColor)
    // Keep a single OutputTransformation instance per textState so BasicTextField does not
    // recreate TransformedTextFieldState and restart the IME session when matches or colors change.
    val spellCheckOutputTransformation =
        remember(textState) {
            OutputTransformation {
                val regex = currentMisspelledWordsRegex ?: return@OutputTransformation
                if (originalText.isEmpty()) {
                    return@OutputTransformation
                }
                val currentActive = activeMatch
                regex.findAll(originalText).forEach { result ->
                    val range = result.range
                    val end = minOf(range.last, originalText.lastIndex)
                    if (range.first <= end) {
                        val isActive =
                            currentActive != null &&
                                currentActive.word == result.value &&
                                currentActive.range == range
                        addStyle(
                            spanStyle =
                                SpanStyle(
                                    color = if (isActive) currentActiveErrorTextColor else currentErrorTextColor,
                                    background = if (isActive) currentActiveErrorBgColor else currentErrorBgColor,
                                    textDecoration = TextDecoration.Underline,
                                ),
                            start = range.first,
                            end = end + 1,
                        )
                    }
                }
            }
        }
    val textStyle =
        MaterialTheme.typography.bodyLarge
            .copy(color = fgColor, fontSize = fontSize)

    ExposedDropdownMenuBox(
        expanded = suggestions.isNotEmpty(),
        onExpandedChange = { },
        modifier = Modifier.focusable(false),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, true)
                    .clip(containerShape)
                    .background(containerNested),
        ) {
            BasicTextField(
                state = textState,
                scrollState = textScrollState,
                onTextLayout = { getResult ->
                    textLayoutResult = getResult()
                },
                outputTransformation = spellCheckOutputTransformation,
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                    ),
                textStyle = textStyle,
                cursorBrush = SolidColor(accentColor),
                lineLimits = TextFieldLineLimits.MultiLine(),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .focusRequester(focusRequester = textFieldFocusRequester),
                decorator = { innerTextField ->
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                                .defaultMinSize(minHeight = 84.dp)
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
                                        color = fgColor.copy(alpha = 0.55f),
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
    palette: TagPalette?,
    initialKeyboardMode: Boolean = false,
    onTimeSelected: (LocalTime) -> Unit,
    onResetTime: () -> Unit,
    onResetTimeToNow: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val activeColorScheme =
        if (palette != null) {
            palette.toColorScheme(MaterialTheme.colorScheme)
        } else {
            MaterialTheme.colorScheme
        }
    MaterialTheme(colorScheme = activeColorScheme) {
        Dialog(onDismissRequest = onDismiss) {
            val state =
                rememberTimePickerState(
                    initialHour = selectedTime.hour,
                    initialMinute = selectedTime.minute,
                    is24Hour = false,
                )
            var keyboardMode by remember(initialKeyboardMode) { mutableStateOf(initialKeyboardMode) }
            val inputFocusRequester = remember { FocusRequester() }
            val confirmTime = {
                onTimeSelected(LocalTime(state.hour, state.minute))
                onDismiss()
            }
            val timeColors =
                if (palette != null) {
                    TimePickerDefaults.colors(
                        clockDialColor = palette.containerNested,
                        clockDialSelectedContentColor = palette.onAccent,
                        clockDialContentColor = palette.fgColor,
                        selectorColor = palette.accent,
                        containerColor = palette.containerBg,
                        periodSelectorBorderColor = palette.fgColor.copy(alpha = 0.25f),
                        periodSelectorSelectedContainerColor = palette.accent,
                        periodSelectorContainerColor = palette.containerNested,
                        periodSelectorSelectedContentColor = palette.onAccent,
                        periodSelectorContentColor = palette.fgColor,
                        timeSelectorSelectedContainerColor = palette.selectedBg,
                        timeSelectorContainerColor = palette.containerNested,
                        timeSelectorSelectedContentColor = palette.fgColor,
                        timeSelectorContentColor = palette.fgColor,
                    )
                } else {
                    TimePickerDefaults.colors()
                }
            LaunchedEffect(keyboardMode) {
                if (keyboardMode) {
                    inputFocusRequester.requestFocus()
                }
            }
            Card(
                shape = RoundedCornerShape(28.dp),
                colors =
                    CardDefaults.cardColors(
                        containerColor = palette?.containerBg ?: MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = palette?.fgColor ?: MaterialTheme.colorScheme.onSurface,
                    ),
                modifier =
                    Modifier
                        .dialogConfirmCancelKeys(
                            onDismiss = onDismiss,
                            onConfirm = confirmTime,
                            requestFocus = !keyboardMode,
                        ).onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown ||
                                event.isMetaPressed ||
                                event.isCtrlPressed ||
                                event.isAltPressed
                            ) {
                                return@onPreviewKeyEvent false
                            }
                            when (event.key) {
                                Key.A -> {
                                    if (state.hour >= 12) {
                                        state.hour -= 12
                                    }
                                    true
                                }

                                Key.P -> {
                                    if (state.hour < 12) {
                                        state.hour += 12
                                    }
                                    true
                                }

                                else -> false
                            }
                        },
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (keyboardMode) {
                        TimeInput(
                            state = state,
                            modifier = Modifier.focusRequester(inputFocusRequester),
                        )
                    } else {
                        TimePicker(
                            state = state,
                            colors = timeColors,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { keyboardMode = !keyboardMode }) {
                            Icon(
                                imageVector = if (keyboardMode) Icons.Default.Schedule else Icons.Default.Keyboard,
                                contentDescription = null,
                            )
                        }
                        Row {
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
                            TextButton(onClick = confirmTime) {
                                Text(stringResource(Res.string.ok))
                            }
                        }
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
    dockColor: Color,
    showKeyboardShortcutHint: Boolean,
    onTagClicked: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val additionalKeys = listOf("U", "I", "O", "P")
    val rows = remember(tags) { tags.chunked(2) }
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(dockColor)
                .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        rows.forEachIndexed { rowIndex, rowTags ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowTags.forEachIndexed { colIndex, tag ->
                    val index = rowIndex * 2 + colIndex
                    val chipPalette = rememberTagPalette(tagValue = tag.value, orderedTags = tags)
                    val isSelected = tag.value == selectedTag
                    val tileShape =
                        if (isSelected) RoundedCornerShape(12.dp) else RoundedCornerShape(20.dp)
                    val tileBg = if (isSelected) chipPalette.selectedBg else chipPalette.containerBg

                    Box(
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(tileShape)
                                    .background(tileBg)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                width = 2.5.dp,
                                                color = chipPalette.accent,
                                                shape = tileShape,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    ).clickable(role = Role.Button, onClick = { onTagClicked(tag.value) })
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TagIcon(
                                iconName = tag.icon ?: Tag.DEFAULT_ICON,
                                tint = chipPalette.fgColor,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = tag.value,
                                style = MaterialTheme.typography.labelLarge,
                                color = chipPalette.fgColor,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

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
                if (rowTags.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Templates(
    templates: List<JournalEntryTemplate>,
    containerNested: Color,
    fgColor: Color,
    onTemplateClicked: (JournalEntryTemplate) -> Unit,
    showKeyboardShortcutHint: Boolean,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        templates.forEachIndexed { index, template ->
            Box {
                Row(
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(containerNested)
                            .clickable(role = Role.Button, onClick = { onTemplateClicked(template) })
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (template.shortDisplayText.isNotBlank()) {
                        Text(
                            text = template.shortDisplayText,
                            style = MaterialTheme.typography.labelLarge,
                            color = fgColor.copy(alpha = 0.85f),
                        )
                    }
                    Text(
                        text = template.displayText,
                        style = MaterialTheme.typography.labelLarge,
                        color = fgColor,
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
