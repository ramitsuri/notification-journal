package com.ramitsuri.notificationjournal.core.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.ramitsuri.notificationjournal.core.model.voice.VoiceNote
import com.ramitsuri.notificationjournal.core.ui.addjournal.AddJournalEntryScreen
import com.ramitsuri.notificationjournal.core.ui.addjournal.AddJournalEntryViewModel
import com.ramitsuri.notificationjournal.core.ui.components.DayGroupAction
import com.ramitsuri.notificationjournal.core.ui.editjournal.EditJournalEntryScreen
import com.ramitsuri.notificationjournal.core.ui.editjournal.EditJournalEntryViewModel
import com.ramitsuri.notificationjournal.core.ui.import.ImportScreen
import com.ramitsuri.notificationjournal.core.ui.import.ImportViewModel
import com.ramitsuri.notificationjournal.core.ui.journalentry.EntryScreenAction
import com.ramitsuri.notificationjournal.core.ui.journalentry.JournalEntryScreen
import com.ramitsuri.notificationjournal.core.ui.journalentry.JournalEntryViewModel
import com.ramitsuri.notificationjournal.core.ui.journalentrylist.JournalEntryDaysScreen
import com.ramitsuri.notificationjournal.core.ui.journalentrylist.JournalEntryDaysViewModel
import com.ramitsuri.notificationjournal.core.ui.log.LogScreen
import com.ramitsuri.notificationjournal.core.ui.log.LogScreenViewModel
import com.ramitsuri.notificationjournal.core.ui.reconcilechecks.ReconcileChecksScreen
import com.ramitsuri.notificationjournal.core.ui.reconcilechecks.ReconcileChecksViewModel
import com.ramitsuri.notificationjournal.core.ui.search.SearchScreen
import com.ramitsuri.notificationjournal.core.ui.search.SearchViewModel
import com.ramitsuri.notificationjournal.core.ui.settings.SettingsScreen
import com.ramitsuri.notificationjournal.core.ui.settings.SettingsViewModel
import com.ramitsuri.notificationjournal.core.ui.tags.TagsScreen
import com.ramitsuri.notificationjournal.core.ui.tags.TagsViewModel
import com.ramitsuri.notificationjournal.core.ui.templates.TemplatesScreen
import com.ramitsuri.notificationjournal.core.ui.templates.TemplatesViewModel
import com.ramitsuri.notificationjournal.core.work.WorkBridgeController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun NavGraph(
    modifier: Modifier = Modifier,
    navigator: Navigator,
    isDesktop: Boolean = false,
    navFactories: NavViewModelFactories,
    onAssistantRequested: (() -> Unit)? = null,
    onAiDiagnosticsRequested: (() -> Unit)? = null,
    onReviewVoiceNote: ((VoiceNote) -> Unit)? = null,
    onStartWork: (() -> Unit)? = null,
    onStopWork: (() -> Unit)? = null,
    onRepairWork: (() -> Unit)? = null,
    workBridgeState: StateFlow<WorkBridgeController.State>? = null,
) {
    val listDetailStrategy = rememberListDetailSceneStrategy<Route>()
    var showContent by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, lifecycleEvent ->
                if (lifecycleEvent == Lifecycle.Event.ON_RESUME) {
                    showContent = true
                } else if (lifecycleEvent == Lifecycle.Event.ON_PAUSE) {
                    showContent = false
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    val entryProvider: (Route) -> NavEntry<Route> =
        entryProvider {
            entry<Route.JournalEntryDays>(
                metadata = ListDetailScene.listPane(),
            ) {
                val isListDetail = LocalIsListDetailScene.current
                val viewModel: JournalEntryDaysViewModel =
                    viewModel(factory = viewModelFactory { navFactories.journalEntryDaysViewModel })
                val viewState by viewModel.state.collectAsStateWithLifecycle()
                LaunchedEffect(navigator.currentSelectedDate) {
                    viewModel.onDateSelected(navigator.currentSelectedDate)
                }
                JournalEntryDaysScreen(
                    state = viewState,
                    showToolbarActions = !isListDetail,
                    showFloatingActionButton = !isListDetail,
                    ownsKeyboardShortcuts = !isListDetail,
                    onDateSelected = {
                        navigator.selectDate(it)
                    },
                    onResetReceiveHelper = viewModel::resetReceiveHelper,
                    onViewByDate = { date ->
                        navigator.navigate(Route.ViewJournalEntryDay(date = date))
                    },
                    onReconcileAll = viewModel::onReconcileAll,
                    onConfirmReconcileAllAnyway = viewModel::confirmReconcileAllAnyway,
                    onDismissReconcileAllDialog = viewModel::dismissReconcileAllDialog,
                    onSettingsClicked = {
                        navigator.navigate(Route.Settings)
                    },
                    onSearchClicked = {
                        navigator.navigate(Route.Search)
                    },
                    onSyncClicked = viewModel::sync,
                    onAddClicked = {
                        navigator.navigate(Route.AddEntry.fromDate(null))
                    },
                    onAssistantClicked = onAssistantRequested,
                    onVerifyClicked = viewModel::onVerifyEntriesRequested,
                )
            }

            entry<Route.JournalEntry>(
                metadata = ListDetailScene.detailPane(),
            ) { arg ->
                val isListDetail = LocalIsListDetailScene.current
                val selectedDate = navigator.selectedDate ?: arg.selectedDate
                val dates by navigator.dates.collectAsStateWithLifecycle()
                val viewModel: JournalEntryViewModel =
                    viewModel(
                        factory =
                            viewModelFactory {
                                navFactories.journalEntryViewModelFactory.create(
                                    JournalEntryViewModel.Mode.Queue(
                                        initialDate = selectedDate,
                                        highlightEntryId = arg.highlightEntryId,
                                    ),
                                )
                            },
                    )
                LaunchedEffect(selectedDate) {
                    viewModel.onDateSelected(selectedDate)
                }
                val state =
                    rememberNavigationEventState(
                        currentInfo = NavigationEventInfo.None,
                    )
                NavigationBackHandler(
                    state = state,
                    onBackCompleted = {
                        navigator.selectDate(null)
                    },
                )

                val viewState by viewModel.state.collectAsStateWithLifecycle()
                JournalEntryScreen(
                    state = viewState,
                    dates = dates.orEmpty(),
                    selectedDate = selectedDate,
                    onDateSettled = navigator::selectDate,
                    showBackButton = !isListDetail,
                    showContent = showContent,
                    pagerScrollEnabled = !isDesktop,
                    onAssistantRequested = onAssistantRequested,
                    onReviewVoiceNote = onReviewVoiceNote,
                    onEntryScreenAction = { action ->
                        when (action) {
                            is EntryScreenAction.AddWithDate -> {
                                navigator.navigate(
                                    Route.AddEntry.fromDate(
                                        action.date,
                                    ),
                                )
                            }

                            is EntryScreenAction.Copy -> {
                                viewModel.onContentCopied()
                            }

                            is EntryScreenAction.NavToSearch -> {
                                navigator.navigate(Route.Search)
                            }

                            is EntryScreenAction.NavToSettings -> {
                                navigator.navigate(Route.Settings)
                            }

                            is EntryScreenAction.ResetReceiveHelper -> {
                                viewModel.resetReceiveHelper()
                            }

                            is EntryScreenAction.Sync -> {
                                viewModel.sync()
                            }

                            is EntryScreenAction.NavToViewJournalEntryDay -> {
                                navigator.navigate(Route.ViewJournalEntryDay(date = action.date))
                            }

                            is EntryScreenAction.NavBack -> {
                                navigator.selectDate(null)
                            }

                            is EntryScreenAction.ConfirmReconcileAnyway -> {
                                viewModel.confirmReconcileAnyway()
                            }

                            is EntryScreenAction.DismissReconcileDialog -> {
                                viewModel.dismissReconcileDialog()
                            }

                            is EntryScreenAction.ShowFailingReconcileChecksDialog -> {
                                viewModel.showFailingReconcileChecksDialog()
                            }

                            is EntryScreenAction.DismissFailingReconcileChecksDialog -> {
                                viewModel.dismissFailingReconcileChecksDialog()
                            }

                            is EntryScreenAction.RequestUnlock -> {
                                viewModel.requestUnlock()
                            }

                            is EntryScreenAction.ConfirmUnlock -> {
                                viewModel.confirmUnlock()
                            }

                            is EntryScreenAction.CancelUnlock -> {
                                viewModel.cancelUnlock()
                            }
                        }
                    },
                    onDayGroupAction = { action ->
                        when (action) {
                            is DayGroupAction.AddEntry -> {
                                navigator.navigate(
                                    Route.AddEntry.fromDateTimeTag(
                                        date = action.date,
                                        time = action.time,
                                        tag = action.tag,
                                    ),
                                )
                            }

                            is DayGroupAction.ReconcileDayGroup -> {
                                viewModel.onReconcile()
                            }

                            is DayGroupAction.CopyEntry -> {
                                viewModel.onCopy(action.entry)
                            }

                            is DayGroupAction.CopyTagGroup -> {
                                viewModel.onCopy(action.tagGroup)
                            }

                            is DayGroupAction.DeleteEntry -> {
                                viewModel.delete(action.entry)
                            }

                            is DayGroupAction.DeleteTagGroup -> {
                                viewModel.delete(action.tagGroup)
                            }

                            is DayGroupAction.DuplicateEntry -> {
                                navigator.navigate(
                                    Route.AddEntry.fromDuplicateEntryId(
                                        entryId = action.entry.id,
                                    ),
                                )
                            }

                            is DayGroupAction.EditEntry -> {
                                navigator.navigate(
                                    Route.EditEntry(
                                        entryId = action.entry.id,
                                    ),
                                )
                            }

                            is DayGroupAction.EditTag -> {
                                viewModel.editTag(action.entry, action.tag)
                            }

                            is DayGroupAction.UploadEntry -> {
                                viewModel.upload(action.entry)
                            }

                            is DayGroupAction.UploadTagGroup -> {
                                viewModel.upload(action.tagGroup)
                            }

                            is DayGroupAction.UploadDayGroup -> {
                                viewModel.upload()
                            }

                            is DayGroupAction.MoveEntryDown -> {
                                viewModel.moveDown(action.entry, action.tagGroup)
                            }

                            is DayGroupAction.MoveEntryToBottom -> {
                                viewModel.moveToBottom(action.entry, action.tagGroup)
                            }

                            is DayGroupAction.MoveEntryToNextDay -> {
                                viewModel.moveToNextDay(action.entry)
                            }

                            is DayGroupAction.MoveEntryToPreviousDay -> {
                                viewModel.moveToPreviousDay(action.entry)
                            }

                            is DayGroupAction.MoveEntryToTop -> {
                                viewModel.moveToTop(action.entry, action.tagGroup)
                            }

                            is DayGroupAction.MoveEntryUp -> {
                                viewModel.moveUp(action.entry, action.tagGroup)
                            }

                            is DayGroupAction.MoveTagGroupToNextDay -> {
                                viewModel.moveToNextDay(action.tagGroup)
                            }

                            is DayGroupAction.MoveTagGroupToPreviousDay -> {
                                viewModel.moveToPreviousDay(action.tagGroup)
                            }

                            is DayGroupAction.ResolveConflict -> {
                                viewModel.resolveConflict(action.entry, action.conflict)
                            }

                            is DayGroupAction.Notify -> {
                                viewModel.notify(action.entry, action.inTime)
                            }
                        }
                    },
                )
            }

            entry<Route.AddEntry> { arg ->
                val viewModel: AddJournalEntryViewModel =
                    viewModel(factory = viewModelFactory { navFactories.addJournalEntryViewModelFactory.create(arg) })

                val savedDate by viewModel.savedDate.collectAsStateWithLifecycle()
                LaunchedEffect(savedDate) {
                    val date = savedDate
                    if (date != null) {
                        navigator.goBack()
                        val currentDestination = navigator.backstack.lastOrNull()
                        if (currentDestination is Route.ViewJournalEntryDay) {
                            if (date != currentDestination.date) {
                                navigator.navigate(Route.ViewJournalEntryDay(date = date))
                            }
                        } else {
                            navigator.selectDate(date)
                        }
                    }
                }

                val viewState by viewModel.state.collectAsStateWithLifecycle()

                AddJournalEntryScreen(
                    state = viewState,
                    onTagClicked = viewModel::tagClicked,
                    onTemplateClicked = viewModel::templateClicked,
                    onSave = viewModel::save,
                    onAddAnother = viewModel::saveAndAddAnother,
                    onCancel = { navigator.goBack() },
                    onDateSelected = viewModel::dateSelected,
                    onPreviousDateRequested = viewModel::previousDay,
                    onNextDateRequested = viewModel::nextDay,
                    onTimeSelected = viewModel::timeSelected,
                    onResetDate = viewModel::resetDate,
                    onResetDateToToday = viewModel::resetDateToToday,
                    onResetTime = viewModel::resetTime,
                    onResetTimeToNow = viewModel::resetTimeToNow,
                    onCorrectionAccepted = viewModel::correctionAccepted,
                    onAddDictionaryWord = viewModel::addDictionaryWord,
                    onSuggestionClicked = viewModel::onSuggestionClicked,
                )
            }

            entry<Route.EditEntry> { arg ->
                val viewModel: EditJournalEntryViewModel =
                    viewModel(factory = viewModelFactory { navFactories.editJournalEntryViewModelFactory.create(arg) })

                val saved by viewModel.saved.collectAsStateWithLifecycle()
                LaunchedEffect(saved) {
                    if (saved) {
                        navigator.goBack()
                    }
                }

                val viewState by viewModel.state.collectAsStateWithLifecycle()

                EditJournalEntryScreen(
                    state = viewState,
                    onTagClicked = viewModel::tagClicked,
                    onTemplateClicked = viewModel::templateClicked,
                    onSave = viewModel::save,
                    onCancel = { navigator.goBack() },
                    onDateSelected = viewModel::dateSelected,
                    onPreviousDateRequested = viewModel::previousDay,
                    onNextDateRequested = viewModel::nextDay,
                    onTimeSelected = viewModel::timeSelected,
                    onResetDate = viewModel::resetDate,
                    onResetTime = viewModel::resetTime,
                    onCorrectionAccepted = viewModel::correctionAccepted,
                    onAddDictionaryWord = viewModel::addDictionaryWord,
                    onSuggestionClicked = viewModel::onSuggestionClicked,
                )
            }

            entry<Route.Settings> {
                val viewModel: SettingsViewModel =
                    viewModel(factory = viewModelFactory { navFactories.settingsViewModel })
                val viewState by viewModel.state.collectAsStateWithLifecycle()
                val currentWorkBridgeState by (
                    workBridgeState ?: remember {
                        MutableStateFlow(WorkBridgeController.State.Stopped)
                    }
                ).collectAsStateWithLifecycle()
                SettingsScreen(
                    state = viewState,
                    onBack = { navigator.goBack() },
                    onForceUploadAllClicked = viewModel::forceUploadAll,
                    onDataSharingPropertiesSet = viewModel::setDataSharingProperties,
                    onTagsClicked = {
                        navigator.navigate(Route.Tags)
                    },
                    onTemplatesClicked = {
                        navigator.navigate(Route.Templates)
                    },
                    onReconcileChecksClicked = {
                        navigator.navigate(Route.ReconcileChecks)
                    },
                    onToggleShowConflictDiffInline = viewModel::toggleShowConflictDiffInline,
                    onToggleCopyWithEmptyTags = viewModel::toggleCopyWithEmptyTags,
                    onToggleShowEmptyTags = viewModel::toggleShowEmptyTags,
                    onLogsClicked = {
                        navigator.navigate(
                            Route.Logs,
                        )
                    },
                    onJournalImportClicked = {
                        navigator.navigate(Route.Import)
                    },
                    onDeleteAll = viewModel::deleteAll,
                    onShowStatsToggled = viewModel::onStatsRequestToggled,
                    onExportDirectorySet = viewModel::setExportDirectory,
                    onIncreaseAddEditFontSize = viewModel::increaseAddEditFontSize,
                    onDecreaseAddEditFontSize = viewModel::decreaseAddEditFontSize,
                    onQrCodeScanned = viewModel::onQrCodeScanned,
                    onAiDiagnosticsClicked = onAiDiagnosticsRequested,
                    onApplyDummySyncConfig = viewModel::applyDummySyncConfig,
                    onStartWork = onStartWork,
                    onStopWork = onStopWork,
                    onRepairWork = onRepairWork,
                    onUnpairWork = {
                        onStopWork?.invoke()
                        viewModel.unpairWorkMac()
                    },
                    workBridgeState = currentWorkBridgeState,
                )
            }

            entry<Route.Tags> {
                val viewModel: TagsViewModel =
                    viewModel(factory = viewModelFactory { navFactories.tagsViewModel })
                val viewState by viewModel.state.collectAsStateWithLifecycle()
                TagsScreen(
                    state = viewState,
                    onTextUpdated = viewModel::textUpdated,
                    onIconUpdated = viewModel::iconUpdated,
                    onEditOrder = viewModel::editOrder,
                    onAddRequested = viewModel::addClicked,
                    onEditRequested = viewModel::editClicked,
                    onDeleteRequested = viewModel::delete,
                    onSetAsDefaultRequested = viewModel::setDefaultTag,
                    onErrorAcknowledged = viewModel::onErrorAcknowledged,
                    onBack = { navigator.goBack() },
                    onAddOrEditApproved = viewModel::save,
                    onAddOrEditCanceled = viewModel::onAddOrEditCanceled,
                    onSyncRequested = viewModel::sync,
                )
            }

            entry<Route.Templates> {
                val viewModel: TemplatesViewModel =
                    viewModel(factory = viewModelFactory { navFactories.templatesViewModel })
                val viewState by viewModel.state.collectAsStateWithLifecycle()
                TemplatesScreen(
                    state = viewState,
                    onTextUpdated = viewModel::textUpdated,
                    onDisplayTextUpdated = viewModel::displayTextUpdated,
                    onShortDisplayTextUpdated = viewModel::shortDisplayTextUpdated,
                    onTagClicked = viewModel::tagClicked,
                    onEditRequested = viewModel::editClicked,
                    onDeleteRequested = viewModel::delete,
                    onAddRequested = viewModel::addClicked,
                    onSyncRequested = viewModel::sync,
                    onAddOrEditApproved = viewModel::save,
                    onAddOrEditCanceled = viewModel::onAddOrEditCanceled,
                    onBack = { navigator.goBack() },
                )
            }

            entry<Route.ReconcileChecks> {
                val viewModel: ReconcileChecksViewModel =
                    viewModel(factory = viewModelFactory { navFactories.reconcileChecksViewModel })
                val viewState by viewModel.state.collectAsStateWithLifecycle()
                ReconcileChecksScreen(
                    state = viewState,
                    onAddRequested = viewModel::addClicked,
                    onEditRequested = viewModel::editClicked,
                    onDeleteRequested = viewModel::delete,
                    onEnabledChanged = viewModel::toggleEnabled,
                    onTagSelected = viewModel::tagSelected,
                    onDayToggled = viewModel::dayToggled,
                    onMatchTypeSelected = viewModel::matchTypeSelected,
                    onQueryUpdated = viewModel::queryUpdated,
                    onAddOrEditApproved = viewModel::save,
                    onAddOrEditCanceled = viewModel::onAddOrEditCanceled,
                    onBack = { navigator.goBack() },
                )
            }

            entry<Route.Logs> {
                val viewModel: LogScreenViewModel =
                    viewModel(factory = viewModelFactory { navFactories.logScreenViewModel })

                val viewState by viewModel.viewState.collectAsStateWithLifecycle()

                LogScreen(
                    viewState = viewState,
                    onBackClick = { navigator.goBack() },
                    onClearLogsClick = viewModel::clearLogsClicked,
                    onTagClick = viewModel::tagClicked,
                    onSelectAllTags = viewModel::selectAllTagsClicked,
                    onUnselectAllTags = viewModel::unselectAllTagsClicked,
                )
            }

            entry<Route.Search> {
                val viewModel: SearchViewModel =
                    viewModel(factory = viewModelFactory { navFactories.searchViewModel })

                val state by viewModel.state.collectAsStateWithLifecycle()
                SearchScreen(
                    state = state,
                    onBackClick = {
                        navigator.goBack()
                    },
                    onClearClick = viewModel::clearSearchTerm,
                    onTagClicked = viewModel::tagClicked,
                    onSelectAllTagsClicked = viewModel::selectAllTagsClicked,
                    onUnselectAllTagsClicked = viewModel::unselectAllTagsClicked,
                    onEndDateSelected = viewModel::onEndDateSelected,
                    onStartDateSelected = viewModel::onStartDateSelected,
                    onSortOrderChanged = viewModel::onSortOrderChanged,
                    onExactMatchToggled = viewModel::onExactMatchToggled,
                    onNavToViewJournalEntryDay = { entry ->
                        navigator.navigate(
                            Route.ViewJournalEntryDay(
                                date = entry.entryTime.date,
                                entryId = entry.id,
                            ),
                        )
                    },
                )
            }

            entry<Route.Import> {
                val viewModel: ImportViewModel =
                    viewModel(factory = viewModelFactory { navFactories.importViewModel })

                val state by viewModel.state.collectAsStateWithLifecycle()
                ImportScreen(
                    state = state,
                    onBackClick = { navigator.goBack() },
                    onImportClick = viewModel::onImportClicked,
                    onFromDirChanged = viewModel::onFromDirChanged,
                    onStartDateChanged = viewModel::onStartDateChanged,
                    onResetStartDate = viewModel::onResetStartDate,
                    onEndDateChanged = viewModel::onEndDateChanged,
                    onResetEndDate = viewModel::onResetEndDate,
                    onLastImportDateChanged = viewModel::onLastImportDateChanged,
                    onResetLastImportTime = viewModel::resetLastImportDate,
                    onToggleUseLastImportTime = viewModel::toggleUseLastImportTime,
                )
            }

            entry<Route.ViewJournalEntryDay> { arg ->
                val dates = remember(arg.date) { listOf(arg.date) }
                val viewModel: JournalEntryViewModel =
                    viewModel(
                        factory =
                            viewModelFactory {
                                navFactories.journalEntryViewModelFactory.create(
                                    JournalEntryViewModel.Mode.Browse(
                                        initialDate = arg.date,
                                        highlightEntryId = arg.entryId,
                                    ),
                                )
                            },
                    )
                val state =
                    rememberNavigationEventState(
                        currentInfo = NavigationEventInfo.None,
                    )
                NavigationBackHandler(
                    state = state,
                    onBackCompleted = {
                        navigator.goBack()
                    },
                )

                val viewState by viewModel.state.collectAsStateWithLifecycle()
                JournalEntryScreen(
                    state = viewState,
                    dates = dates,
                    selectedDate = arg.date,
                    onDateSettled = { viewModel.onDateSelected(it) },
                    showBackButton = true,
                    showContent = showContent,
                    pagerScrollEnabled = !isDesktop,
                    onAssistantRequested = onAssistantRequested,
                    onReviewVoiceNote = onReviewVoiceNote,
                    onEntryScreenAction = { action ->
                        when (action) {
                            is EntryScreenAction.AddWithDate -> {
                                navigator.navigate(
                                    Route.AddEntry.fromDate(
                                        action.date,
                                    ),
                                )
                            }

                            is EntryScreenAction.Copy -> {
                                viewModel.onContentCopied()
                            }

                            is EntryScreenAction.NavToSearch -> {
                                navigator.navigate(Route.Search)
                            }

                            is EntryScreenAction.NavToSettings -> {
                                navigator.navigate(Route.Settings)
                            }

                            is EntryScreenAction.ResetReceiveHelper -> {
                                viewModel.resetReceiveHelper()
                            }

                            is EntryScreenAction.Sync -> {
                                viewModel.sync()
                            }

                            is EntryScreenAction.NavToViewJournalEntryDay -> {
                                navigator.navigate(Route.ViewJournalEntryDay(date = action.date))
                            }

                            is EntryScreenAction.NavBack -> {
                                navigator.goBack()
                            }

                            is EntryScreenAction.ConfirmReconcileAnyway -> {
                                viewModel.confirmReconcileAnyway()
                            }

                            is EntryScreenAction.DismissReconcileDialog -> {
                                viewModel.dismissReconcileDialog()
                            }

                            is EntryScreenAction.ShowFailingReconcileChecksDialog -> {
                                viewModel.showFailingReconcileChecksDialog()
                            }

                            is EntryScreenAction.DismissFailingReconcileChecksDialog -> {
                                viewModel.dismissFailingReconcileChecksDialog()
                            }

                            is EntryScreenAction.RequestUnlock -> {
                                viewModel.requestUnlock()
                            }

                            is EntryScreenAction.ConfirmUnlock -> {
                                viewModel.confirmUnlock()
                            }

                            is EntryScreenAction.CancelUnlock -> {
                                viewModel.cancelUnlock()
                            }
                        }
                    },
                    onDayGroupAction = { action ->
                        when (action) {
                            is DayGroupAction.AddEntry -> {
                                navigator.navigate(
                                    Route.AddEntry.fromDateTimeTag(
                                        date = action.date,
                                        time = action.time,
                                        tag = action.tag,
                                    ),
                                )
                            }

                            is DayGroupAction.ReconcileDayGroup -> {
                                viewModel.onReconcile()
                            }

                            is DayGroupAction.CopyEntry -> {
                                viewModel.onCopy(action.entry)
                            }

                            is DayGroupAction.CopyTagGroup -> {
                                viewModel.onCopy(action.tagGroup)
                            }

                            is DayGroupAction.DeleteEntry -> {
                                viewModel.delete(action.entry)
                            }

                            is DayGroupAction.DeleteTagGroup -> {
                                viewModel.delete(action.tagGroup)
                            }

                            is DayGroupAction.DuplicateEntry -> {
                                navigator.navigate(
                                    Route.AddEntry.fromDuplicateEntryId(
                                        entryId = action.entry.id,
                                    ),
                                )
                            }

                            is DayGroupAction.EditEntry -> {
                                navigator.navigate(
                                    Route.EditEntry(
                                        entryId = action.entry.id,
                                    ),
                                )
                            }

                            is DayGroupAction.EditTag -> {
                                viewModel.editTag(action.entry, action.tag)
                            }

                            is DayGroupAction.UploadEntry -> {
                                viewModel.upload(action.entry)
                            }

                            is DayGroupAction.UploadTagGroup -> {
                                viewModel.upload(action.tagGroup)
                            }

                            is DayGroupAction.UploadDayGroup -> {
                                viewModel.upload()
                            }

                            is DayGroupAction.MoveEntryDown -> {
                                viewModel.moveDown(action.entry, action.tagGroup)
                            }

                            is DayGroupAction.MoveEntryToBottom -> {
                                viewModel.moveToBottom(action.entry, action.tagGroup)
                            }

                            is DayGroupAction.MoveEntryToNextDay -> {
                                viewModel.moveToNextDay(action.entry)
                            }

                            is DayGroupAction.MoveEntryToPreviousDay -> {
                                viewModel.moveToPreviousDay(action.entry)
                            }

                            is DayGroupAction.MoveEntryToTop -> {
                                viewModel.moveToTop(action.entry, action.tagGroup)
                            }

                            is DayGroupAction.MoveEntryUp -> {
                                viewModel.moveUp(action.entry, action.tagGroup)
                            }

                            is DayGroupAction.MoveTagGroupToNextDay -> {
                                viewModel.moveToNextDay(action.tagGroup)
                            }

                            is DayGroupAction.MoveTagGroupToPreviousDay -> {
                                viewModel.moveToPreviousDay(action.tagGroup)
                            }

                            is DayGroupAction.ResolveConflict -> {
                                viewModel.resolveConflict(action.entry, action.conflict)
                            }

                            is DayGroupAction.Notify -> {
                                viewModel.notify(action.entry, action.inTime)
                            }
                        }
                    },
                )
            }
        }

    NavDisplay(
        backStack = navigator.backstack,
        entryProvider = entryProvider,
        sceneStrategies = listOf(listDetailStrategy),
        onBack = { navigator.goBack() },
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        modifier = modifier,
    )
}
