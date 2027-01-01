package com.ramitsuri.notificationjournal.core.sync

import com.ramitsuri.notificationjournal.core.data.getTestDb
import com.ramitsuri.notificationjournal.core.model.ReferenceNote
import com.ramitsuri.notificationjournal.core.model.sync.Entity
import com.ramitsuri.notificationjournal.core.model.sync.Payload
import com.ramitsuri.notificationjournal.core.model.sync.Sender
import com.ramitsuri.notificationjournal.core.model.sync.SyncRequest
import com.ramitsuri.notificationjournal.core.network.DataReceiveHelper
import com.ramitsuri.notificationjournal.core.network.WebSocketHelper
import com.ramitsuri.notificationjournal.core.repository.JournalRepository
import com.ramitsuri.notificationjournal.core.repository.ReferenceNoteRepository
import com.ramitsuri.notificationjournal.core.utils.EncryptionHelper
import com.ramitsuri.notificationjournal.core.utils.PrefManager
import com.ramitsuri.notificationjournal.core.utils.TestClock
import com.ramitsuri.notificationjournal.core.utils.TestDataSendHelper
import com.ramitsuri.notificationjournal.core.utils.testJson
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.WebSockets
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okio.Path.Companion.toOkioPath
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.nio.file.Files
import java.nio.file.Path
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class AppLifecycleCoordinatorTest {
    private lateinit var tempDir: Path

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("app_lifecycle_coordinator_test")
    }

    @After
    fun tearDown() {
        tempDir.toFile().deleteRecursively()
    }

    private class TestDataReceiveHelper : DataReceiveHelper {
        private val _payloadFlow = MutableSharedFlow<Payload>()
        override val payloadFlow: SharedFlow<Payload> = _payloadFlow.asSharedFlow()

        private var entityHandler: (suspend (Entity) -> Unit)? = null

        override fun setEntityHandler(handler: suspend (Entity) -> Unit) {
            entityHandler = handler
        }

        suspend fun emitPayload(payload: Payload) {
            _payloadFlow.emit(payload)
            if (payload is Entity) {
                entityHandler?.invoke(payload)
            }
        }
    }

    @Test
    fun testEntityReferenceNotesRoutedToRepository() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)
        val db = getTestDb()
        val dataSendHelper = TestDataSendHelper()
        val clock = TestClock()
        val file = tempDir.resolve("${java.util.UUID.randomUUID()}.preferences_pb").toOkioPath()
        val keyValueStore = com.ramitsuri.notificationjournal.core.utils.DataStoreKeyValueStore(
            androidx.datastore.preferences.core.PreferenceDataStoreFactory.createWithPath(produceFile = { file }),
        )
        val encryptionHelper = EncryptionHelper(keyValueStore)
        val prefManager = PrefManager(testJson, keyValueStore)
        val refNoteRepository = ReferenceNoteRepository(db.referenceNoteDao(), clock, dataSendHelper, prefManager, null)
        val webSocketHelper = WebSocketHelper(
            json = testJson,
            httpClient = HttpClient { install(WebSockets) },
            encryptionHelper = encryptionHelper,
        )
        val dataReceiveHelper = TestDataReceiveHelper()

        val journalRepository = JournalRepository(
            dao = db.journalEntryDao(),
            conflictDao = db.entryConflictDao(),
            clock = clock,
            dataSendHelper = dataSendHelper,
            prefManager = prefManager,
        )

        AppLifecycleCoordinator(
            coroutineScope = testScope,
            ioDispatcher = testDispatcher,
            webSocketHelper = webSocketHelper,
            verifyEntriesHelper = com.ramitsuri.notificationjournal.core.network.VerifyEntriesHelper(
                coroutineScope = testScope,
                ioDispatcher = testDispatcher,
                dataSendHelper = dataSendHelper,
                dataReceiveHelper = dataReceiveHelper,
                repository = journalRepository,
            ),
            dataReceiveHelper = dataReceiveHelper,
            dataSendHelper = dataSendHelper,
            repository = journalRepository,
            referenceNoteRepository = refNoteRepository,
            tagsDao = db.tagsDao(),
            templatesDao = db.templateDao(),
            reconcileCheckDao = db.reconcileCheckDao(),
            prefManager = prefManager,
        )

        val now = Instant.parse("2025-01-01T10:00:00Z")
        val remoteNote = ReferenceNote(
            id = "note-routed-1",
            topic = "Topic 1",
            text = "Text 1",
            createdAt = now,
            updatedAt = now,
            deleted = false,
            uploaded = false,
        )

        dataReceiveHelper.emitPayload(Entity.ReferenceNotes(data = listOf(remoteNote)))

        val saved = db.referenceNoteDao().getById("note-routed-1")
        assertNotNull(saved)
        requireNotNull(saved)
        assertEquals("Topic 1", saved.topic)
        assertEquals("Text 1", saved.text)
        assertTrue(saved.uploaded)
    }

    @Test
    fun testSyncRequestTriggersReferenceNoteUploadAll() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)
        val db = getTestDb()
        val dataSendHelper = TestDataSendHelper()
        val clock = TestClock()
        clock.now = Instant.parse("2025-01-01T10:00:00Z")
        val file = tempDir.resolve("${java.util.UUID.randomUUID()}.preferences_pb").toOkioPath()
        val keyValueStore = com.ramitsuri.notificationjournal.core.utils.DataStoreKeyValueStore(
            androidx.datastore.preferences.core.PreferenceDataStoreFactory.createWithPath(produceFile = { file }),
        )
        val encryptionHelper = EncryptionHelper(keyValueStore)
        val prefManager = PrefManager(testJson, keyValueStore)
        val refNoteRepository = ReferenceNoteRepository(db.referenceNoteDao(), clock, dataSendHelper, prefManager, null)
        val webSocketHelper = WebSocketHelper(
            json = testJson,
            httpClient = HttpClient { install(WebSockets) },
            encryptionHelper = encryptionHelper,
        )
        val dataReceiveHelper = TestDataReceiveHelper()

        val journalRepository = JournalRepository(
            dao = db.journalEntryDao(),
            conflictDao = db.entryConflictDao(),
            clock = clock,
            dataSendHelper = dataSendHelper,
            prefManager = prefManager,
        )

        AppLifecycleCoordinator(
            coroutineScope = testScope,
            ioDispatcher = testDispatcher,
            webSocketHelper = webSocketHelper,
            verifyEntriesHelper = com.ramitsuri.notificationjournal.core.network.VerifyEntriesHelper(
                coroutineScope = testScope,
                ioDispatcher = testDispatcher,
                dataSendHelper = dataSendHelper,
                dataReceiveHelper = dataReceiveHelper,
                repository = journalRepository,
            ),
            dataReceiveHelper = dataReceiveHelper,
            dataSendHelper = dataSendHelper,
            repository = journalRepository,
            referenceNoteRepository = refNoteRepository,
            tagsDao = db.tagsDao(),
            templatesDao = db.templateDao(),
            reconcileCheckDao = db.reconcileCheckDao(),
            prefManager = prefManager,
        )

        // Set local device ID and await DataStore emission
        prefManager.setDataHostProperties(com.ramitsuri.notificationjournal.core.model.DataHostProperties(deviceId = "local-device"))
        prefManager.getDataHostProperties().first { it.deviceId == "local-device" }

        // Seed an un-uploaded note while send is disabled
        dataSendHelper.sendSuccessful = false
        val note = refNoteRepository.create("Topic 1", "Text 1")!!
        val beforeSyncNote = db.referenceNoteDao().getById(note.id)!!
        org.junit.Assert.assertFalse(beforeSyncNote.uploaded)

        // Enable send for sync request test
        dataSendHelper.sendSuccessful = true
        dataSendHelper.sendReferenceNotesCallCount = 0

        // Receive SyncRequest from another device
        dataReceiveHelper.emitPayload(
            SyncRequest(
                time = Instant.parse("2025-01-01T11:00:00Z"),
                sender = Sender(id = "other-device-id", name = "Other Device"),
            ),
        )

        // Await background upload on IO thread
        for (i in 1..50) {
            if (dataSendHelper.sendReferenceNotesCallCount > 0) break
            Thread.sleep(20)
        }

        // Verify reference notes uploadAll was called
        val dbNote = db.referenceNoteDao().getById(note.id)!!
        assertTrue(dbNote.uploaded)
        assertEquals(1, dataSendHelper.sendReferenceNotesCallCount)
    }

    @Test
    fun testOlderRemoteReferenceNotePushesLocalWinnerWithoutBlockingEntityHandler() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)
        val db = getTestDb()
        val clock = TestClock()
        clock.now = Instant.parse("2025-01-01T12:00:00Z")
        val file = tempDir.resolve("${java.util.UUID.randomUUID()}.preferences_pb").toOkioPath()
        val keyValueStore = com.ramitsuri.notificationjournal.core.utils.DataStoreKeyValueStore(
            androidx.datastore.preferences.core.PreferenceDataStoreFactory.createWithPath(produceFile = { file }),
        )
        val encryptionHelper = EncryptionHelper(keyValueStore)
        val prefManager = PrefManager(testJson, keyValueStore)
        val baseSender = TestDataSendHelper()
        val sendStarted = kotlinx.coroutines.CompletableDeferred<Unit>()
        val allowSendToComplete = kotlinx.coroutines.CompletableDeferred<Unit>()
        var sendCount = 0
        var lastSentNotes: List<ReferenceNote> = emptyList()
        val gatedSender = object : com.ramitsuri.notificationjournal.core.network.DataSendHelper by baseSender {
            override suspend fun sendReferenceNotes(notes: List<ReferenceNote>): Boolean {
                sendCount++
                lastSentNotes = notes
                sendStarted.complete(Unit)
                allowSendToComplete.await()
                return true
            }
        }
        val refNoteRepository = ReferenceNoteRepository(db.referenceNoteDao(), clock, baseSender, prefManager, null)
        val asyncPushRefNoteRepository =
            ReferenceNoteRepository(db.referenceNoteDao(), clock, gatedSender, prefManager, null)
        val webSocketHelper = WebSocketHelper(
            json = testJson,
            httpClient = HttpClient { install(WebSockets) },
            encryptionHelper = encryptionHelper,
        )
        val dataReceiveHelper = TestDataReceiveHelper()
        val journalRepository = JournalRepository(
            dao = db.journalEntryDao(),
            conflictDao = db.entryConflictDao(),
            clock = clock,
            dataSendHelper = baseSender,
            prefManager = prefManager,
        )

        AppLifecycleCoordinator(
            coroutineScope = testScope,
            ioDispatcher = testDispatcher,
            webSocketHelper = webSocketHelper,
            verifyEntriesHelper = com.ramitsuri.notificationjournal.core.network.VerifyEntriesHelper(
                coroutineScope = testScope,
                ioDispatcher = testDispatcher,
                dataSendHelper = baseSender,
                dataReceiveHelper = dataReceiveHelper,
                repository = journalRepository,
            ),
            dataReceiveHelper = dataReceiveHelper,
            dataSendHelper = gatedSender,
            repository = journalRepository,
            referenceNoteRepository = asyncPushRefNoteRepository,
            tagsDao = db.tagsDao(),
            templatesDao = db.templateDao(),
            reconcileCheckDao = db.reconcileCheckDao(),
            prefManager = prefManager,
        )

        baseSender.sendSuccessful = true
        val localNote = refNoteRepository.create("Topic", "Local Winner")!!
        val olderRemote = localNote.copy(
            text = "Older Remote",
            updatedAt = Instant.parse("2025-01-01T10:00:00Z"),
        )

        // emitPayload must return even though sendReferenceNotes is suspended waiting for ACK
        dataReceiveHelper.emitPayload(Entity.ReferenceNotes(data = listOf(olderRemote)))
        sendStarted.await()
        assertEquals(1, sendCount)
        assertEquals(listOf("Local Winner"), lastSentNotes.map { it.text })

        allowSendToComplete.complete(Unit)
        testScheduler.advanceUntilIdle()
        assertTrue(db.referenceNoteDao().getById(localNote.id)!!.uploaded)
    }

    @Test
    fun testStaleRemoteLiveJournalEntryPushesLocalTombstoneWithoutBlockingEntityHandler() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)
        val db = getTestDb()
        val clock = TestClock()
        val file = tempDir.resolve("${java.util.UUID.randomUUID()}.preferences_pb").toOkioPath()
        val keyValueStore = com.ramitsuri.notificationjournal.core.utils.DataStoreKeyValueStore(
            androidx.datastore.preferences.core.PreferenceDataStoreFactory.createWithPath(produceFile = { file }),
        )
        val encryptionHelper = EncryptionHelper(keyValueStore)
        val prefManager = PrefManager(testJson, keyValueStore)
        val baseSender = TestDataSendHelper()
        val sendStarted = kotlinx.coroutines.CompletableDeferred<Unit>()
        val allowSendToComplete = kotlinx.coroutines.CompletableDeferred<Unit>()
        var sendCount = 0
        var lastSentEntries: List<com.ramitsuri.notificationjournal.core.model.entry.JournalEntry> = emptyList()
        val gatedSender = object : com.ramitsuri.notificationjournal.core.network.DataSendHelper by baseSender {
            override suspend fun sendEntries(entries: List<com.ramitsuri.notificationjournal.core.model.entry.JournalEntry>): Boolean {
                sendCount++
                lastSentEntries = entries
                sendStarted.complete(Unit)
                allowSendToComplete.await()
                return true
            }
        }
        val refNoteRepository = ReferenceNoteRepository(db.referenceNoteDao(), clock, baseSender, prefManager, null)
        val webSocketHelper = WebSocketHelper(
            json = testJson,
            httpClient = HttpClient { install(WebSockets) },
            encryptionHelper = encryptionHelper,
        )
        val dataReceiveHelper = TestDataReceiveHelper()
        val journalRepository = JournalRepository(
            dao = db.journalEntryDao(),
            conflictDao = db.entryConflictDao(),
            clock = clock,
            dataSendHelper = gatedSender,
            prefManager = prefManager,
        )

        AppLifecycleCoordinator(
            coroutineScope = testScope,
            ioDispatcher = testDispatcher,
            webSocketHelper = webSocketHelper,
            verifyEntriesHelper = com.ramitsuri.notificationjournal.core.network.VerifyEntriesHelper(
                coroutineScope = testScope,
                ioDispatcher = testDispatcher,
                dataSendHelper = baseSender,
                dataReceiveHelper = dataReceiveHelper,
                repository = journalRepository,
            ),
            dataReceiveHelper = dataReceiveHelper,
            dataSendHelper = gatedSender,
            repository = journalRepository,
            referenceNoteRepository = refNoteRepository,
            tagsDao = db.tagsDao(),
            templatesDao = db.templateDao(),
            reconcileCheckDao = db.reconcileCheckDao(),
            prefManager = prefManager,
        )

        val tombstone = com.ramitsuri.notificationjournal.core.model.entry.JournalEntry(
            id = "entry-tombstone",
            entryTime = kotlinx.datetime.LocalDateTime.parse("2025-01-01T10:00:00"),
            text = "Deleted entry",
            tag = "Work",
            deleted = true,
            uploaded = true,
        )
        db.journalEntryDao().insert(tombstone)

        // emitPayload must return even though sendEntries is suspended waiting for ACK
        dataReceiveHelper.emitPayload(Entity.Entries(data = listOf(tombstone.copy(deleted = false, text = "Stale edit"))))
        sendStarted.await()
        assertEquals(1, sendCount)
        assertEquals(listOf("entry-tombstone"), lastSentEntries.map { it.id })
        assertTrue(lastSentEntries.first().deleted)

        allowSendToComplete.complete(Unit)
        testScheduler.advanceUntilIdle()
        val stored =
            withContext(Dispatchers.Default) {
                withTimeout(2.seconds) {
                    var current = db.journalEntryDao().get("entry-tombstone")!!
                    while (!current.uploaded) {
                        delay(10)
                        current = db.journalEntryDao().get("entry-tombstone")!!
                    }
                    current
                }
            }
        assertTrue(stored.deleted)
        assertTrue(stored.uploaded)
    }

    @Test
    fun testClearDaysAndInsertWithStaleLiveEntryPushesLocalTombstone() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)
        val db = getTestDb()
        val clock = TestClock()
        val file = tempDir.resolve("${java.util.UUID.randomUUID()}.preferences_pb").toOkioPath()
        val keyValueStore = com.ramitsuri.notificationjournal.core.utils.DataStoreKeyValueStore(
            androidx.datastore.preferences.core.PreferenceDataStoreFactory.createWithPath(produceFile = { file }),
        )
        val encryptionHelper = EncryptionHelper(keyValueStore)
        val prefManager = PrefManager(testJson, keyValueStore)
        val baseSender = TestDataSendHelper()
        val sendStarted = CompletableDeferred<Unit>()
        var lastSentEntries: List<com.ramitsuri.notificationjournal.core.model.entry.JournalEntry> = emptyList()
        val gatedSender = object : com.ramitsuri.notificationjournal.core.network.DataSendHelper by baseSender {
            override suspend fun sendEntries(entries: List<com.ramitsuri.notificationjournal.core.model.entry.JournalEntry>): Boolean {
                lastSentEntries = entries
                sendStarted.complete(Unit)
                return true
            }
        }
        val refNoteRepository = ReferenceNoteRepository(db.referenceNoteDao(), clock, baseSender, prefManager, null)
        val webSocketHelper = WebSocketHelper(
            json = testJson,
            httpClient = HttpClient { install(WebSockets) },
            encryptionHelper = encryptionHelper,
        )
        val dataReceiveHelper = TestDataReceiveHelper()
        val journalRepository = JournalRepository(
            dao = db.journalEntryDao(),
            conflictDao = db.entryConflictDao(),
            clock = clock,
            dataSendHelper = gatedSender,
            prefManager = prefManager,
        )

        AppLifecycleCoordinator(
            coroutineScope = testScope,
            ioDispatcher = testDispatcher,
            webSocketHelper = webSocketHelper,
            verifyEntriesHelper = com.ramitsuri.notificationjournal.core.network.VerifyEntriesHelper(
                coroutineScope = testScope,
                ioDispatcher = testDispatcher,
                dataSendHelper = baseSender,
                dataReceiveHelper = dataReceiveHelper,
                repository = journalRepository,
            ),
            dataReceiveHelper = dataReceiveHelper,
            dataSendHelper = gatedSender,
            repository = journalRepository,
            referenceNoteRepository = refNoteRepository,
            tagsDao = db.tagsDao(),
            templatesDao = db.templateDao(),
            reconcileCheckDao = db.reconcileCheckDao(),
            prefManager = prefManager,
        )

        val dateTime = kotlinx.datetime.LocalDateTime.parse("2025-01-01T10:00:00")
        val tombstone = com.ramitsuri.notificationjournal.core.model.entry.JournalEntry(
            id = "entry-tombstone",
            entryTime = dateTime,
            text = "Deleted entry",
            tag = "Work",
            deleted = true,
            uploaded = true,
        )
        db.journalEntryDao().insert(tombstone)

        dataReceiveHelper.emitPayload(
            Entity.ClearDaysAndInsertEntries(
                days = listOf(dateTime.date),
                entries = listOf(tombstone.copy(deleted = false, text = "Stale live")),
            ),
        )
        withContext(Dispatchers.Default) {
            withTimeout(2.seconds) { sendStarted.await() }
        }
        assertEquals(listOf("entry-tombstone"), lastSentEntries.map { it.id })
        assertTrue(lastSentEntries.first().deleted)
    }

    @Test
    fun testTombstonePushCoalescesAndIsNotSkippedWhenUploadAllIsInFlight() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)
        val db = getTestDb()
        val clock = TestClock()
        val file = tempDir.resolve("${java.util.UUID.randomUUID()}.preferences_pb").toOkioPath()
        val keyValueStore = com.ramitsuri.notificationjournal.core.utils.DataStoreKeyValueStore(
            androidx.datastore.preferences.core.PreferenceDataStoreFactory.createWithPath(produceFile = { file }),
        )
        val encryptionHelper = EncryptionHelper(keyValueStore)
        val prefManager = PrefManager(testJson, keyValueStore)
        val baseSender = TestDataSendHelper()
        val firstSendStarted = CompletableDeferred<Unit>()
        val allowFirstSendToComplete = CompletableDeferred<Unit>()
        val secondSendCompleted = CompletableDeferred<Unit>()
        var sendCallCount = 0
        var activeSends = 0
        var maxConcurrentSends = 0
        val sentBatches = mutableListOf<List<com.ramitsuri.notificationjournal.core.model.entry.JournalEntry>>()
        val gatedSender = object : com.ramitsuri.notificationjournal.core.network.DataSendHelper by baseSender {
            override suspend fun sendEntries(entries: List<com.ramitsuri.notificationjournal.core.model.entry.JournalEntry>): Boolean {
                sendCallCount++
                activeSends++
                if (activeSends > maxConcurrentSends) {
                    maxConcurrentSends = activeSends
                }
                sentBatches.add(entries)
                if (sendCallCount == 1) {
                    firstSendStarted.complete(Unit)
                    allowFirstSendToComplete.await()
                } else {
                    secondSendCompleted.complete(Unit)
                }
                activeSends--
                return true
            }
        }
        val refNoteRepository = ReferenceNoteRepository(db.referenceNoteDao(), clock, baseSender, prefManager, null)
        val webSocketHelper = WebSocketHelper(
            json = testJson,
            httpClient = HttpClient { install(WebSockets) },
            encryptionHelper = encryptionHelper,
        )
        val dataReceiveHelper = TestDataReceiveHelper()
        val journalRepository = JournalRepository(
            dao = db.journalEntryDao(),
            conflictDao = db.entryConflictDao(),
            clock = clock,
            dataSendHelper = gatedSender,
            prefManager = prefManager,
        )

        AppLifecycleCoordinator(
            coroutineScope = testScope,
            ioDispatcher = testDispatcher,
            webSocketHelper = webSocketHelper,
            verifyEntriesHelper = com.ramitsuri.notificationjournal.core.network.VerifyEntriesHelper(
                coroutineScope = testScope,
                ioDispatcher = testDispatcher,
                dataSendHelper = baseSender,
                dataReceiveHelper = dataReceiveHelper,
                repository = journalRepository,
            ),
            dataReceiveHelper = dataReceiveHelper,
            dataSendHelper = gatedSender,
            repository = journalRepository,
            referenceNoteRepository = refNoteRepository,
            tagsDao = db.tagsDao(),
            templatesDao = db.templateDao(),
            reconcileCheckDao = db.reconcileCheckDao(),
            prefManager = prefManager,
        )

        prefManager.setDataHostProperties(
            com.ramitsuri.notificationjournal.core.model.DataHostProperties(deviceId = "local-device"),
        )
        prefManager.getDataHostProperties().first { it.deviceId == "local-device" }

        val dateTime = kotlinx.datetime.LocalDateTime.parse("2025-01-01T10:00:00")
        val initialPending = com.ramitsuri.notificationjournal.core.model.entry.JournalEntry(
            id = "entry-pending",
            entryTime = dateTime,
            text = "Initial pending",
            tag = "Work",
            deleted = false,
            uploaded = false,
        )
        val tombstone = com.ramitsuri.notificationjournal.core.model.entry.JournalEntry(
            id = "entry-tombstone",
            entryTime = dateTime,
            text = "Deleted entry",
            tag = "Work",
            deleted = true,
            uploaded = true,
        )
        db.journalEntryDao().insert(listOf(initialPending, tombstone))

        // Start an in-flight uploadAll via SyncRequest
        dataReceiveHelper.emitPayload(
            SyncRequest(
                time = Instant.parse("2025-01-01T11:00:00Z"),
                sender = Sender(id = "other-device-id", name = "Other Device"),
            ),
        )
        withContext(Dispatchers.Default) {
            withTimeout(2.seconds) { firstSendStarted.await() }
        }

        // While the first uploadAll is in flight, a stale live copy arrives for the tombstone
        dataReceiveHelper.emitPayload(
            Entity.Entries(data = listOf(tombstone.copy(deleted = false, text = "Stale live"))),
        )

        // Release the first upload; the tombstone push must serialize after it and NOT be skipped
        allowFirstSendToComplete.complete(Unit)
        withContext(Dispatchers.Default) {
            withTimeout(2.seconds) { secondSendCompleted.await() }
        }

        assertEquals(1, maxConcurrentSends)
        assertEquals(2, sendCallCount)
        assertEquals(listOf("entry-tombstone"), sentBatches[1].map { it.id })
        assertTrue(sentBatches[1].first().deleted)
    }
}
