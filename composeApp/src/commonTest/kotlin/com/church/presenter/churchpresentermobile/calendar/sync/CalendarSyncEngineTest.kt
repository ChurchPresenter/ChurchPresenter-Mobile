package com.church.presenter.churchpresentermobile.calendar.sync

import kotlinx.io.IOException
import com.church.presenter.churchpresentermobile.calendar.CalendarRepository
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.PlanRow
import com.church.presenter.churchpresentermobile.model.PlannedService
import com.church.presenter.churchpresentermobile.model.PresetSummary
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.content.TextContent
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CalendarSyncEngineTest {

    private val key = "AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8"
    private val enrolled = CalendarSyncState(
        relayUrl = "https://sync.example.org",
        instanceId = "inst-1",
        deviceToken = "devicetokendevicetoken",
        instanceKey = key,
    )
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    /** The relay, as far as one phone can tell: records by id, a revision counter, the keys it expects. */
    private inner class Relay {
        var rev = 10L
        val records = LinkedHashMap<String, SealedRecord>()
        val tombstones = ArrayList<RemoteTombstone>()
        var presetsBox = ""

        /** Records per `changes` page; a smaller number than the records held makes the relay answer `more`. */
        var pageSize = Int.MAX_VALUE
        var clientKey = "clientkeyclientkey01"
        var deviceToken = enrolled.deviceToken
        var pushTokens = ArrayList<String>()
        val nameBoxes = ArrayList<String>()
        val calls = ArrayList<String>()

        fun handle(scope: MockRequestHandleScope, request: HttpRequestData): HttpResponseData = with(scope) {
            val path = request.url.encodedPath.removePrefix("/i/inst-1/")
            calls += "${request.method.value} $path"
            if (request.headers["X-Client-Key"] != clientKey) {
                return respond("""{"error":"client_key"}""", HttpStatusCode.Unauthorized)
            }
            if (request.headers["Authorization"] != "Bearer $deviceToken") {
                return respond("""{"error":"unauthorized"}""", HttpStatusCode.Unauthorized)
            }
            return when {
                path == "changes" -> {
                    val since = request.url.parameters["since"]!!.toLong()
                    val newer = records.values.filter { it.rev > since }.sortedBy { it.rev }
                    val more = newer.size > pageSize
                    val page = ChangesResponse(
                        rev = if (more) newer[pageSize - 1].rev else rev,
                        records = newer.take(pageSize),
                        tombstones = tombstones,
                        presetsBox = presetsBox,
                        more = more,
                    )
                    respond(json.encodeToString(ChangesResponse.serializer(), page), HttpStatusCode.OK)
                }
                path.startsWith("records/") && request.method == HttpMethod.Put -> {
                    val id = path.removePrefix("records/")
                    val current = records[id]?.rev ?: 0L
                    if (request.headers["If-Match"]!!.toLong() != current) {
                        return respond("{}", HttpStatusCode.PreconditionFailed)
                    }
                    val record = json.decodeFromString(SealedRecord.serializer(), (request.body as TextContent).text)
                    rev += 1
                    records[id] = record.copy(updatedAt = "2026-09-20T12:00:00Z", updatedBy = "phone", rev = rev)
                    respond("""{"rev":$rev}""", HttpStatusCode.OK)
                }
                path.startsWith("records/") && request.method == HttpMethod.Delete -> {
                    records.remove(path.removePrefix("records/"))
                    rev += 1
                    tombstones += RemoteTombstone(path.removePrefix("records/"), "2026-09-20T12:00:00Z")
                    respond("""{"rev":$rev}""", HttpStatusCode.OK)
                }
                path == "devices/me/name" -> {
                    val body = (request.body as TextContent).text
                    nameBoxes += json.decodeFromString(DeviceNameBody.serializer(), body).nameBox
                    respond("{}", HttpStatusCode.OK)
                }
                path == "devices/me/push" -> {
                    val body = (request.body as TextContent).text
                    pushTokens += json.decodeFromString(PushTokenBody.serializer(), body).pushToken
                    respond("{}", HttpStatusCode.OK)
                }
                else -> respond("""{"error":"not_found"}""", HttpStatusCode.NotFound)
            }
        }

        /** Something the desktop put there, sealed as it would be. */
        suspend fun desktopWrote(service: PlannedService) {
            rev += 1
            val sealed = sealing().seal(service)
            records[service.id] = sealed.copy(updatedAt = "2026-09-20T09:00:00Z", updatedBy = "desktop", rev = rev)
        }
    }

    private val relay = Relay()
    private val storage = InMemoryFileStorage()
    private val repository = CalendarRepository(storage, now = { "2026-09-20T10:00:00Z" })
    private val settings = AppSettings(InMemorySettingsStorage()).apply {
        relayClientKey = "clientkeyclientkey01"
        relayClientKeyFetchedAt = 5_000_000L
    }
    private var websiteKey = "clientkeyclientkey01"
    private var state = enrolled
    private var pushToken = ""
    private var deviceName = ""

    private suspend fun sealing() = Sealing.fromEncodedKey(key, "inst-1")!!

    private fun engine(): CalendarSyncEngine {
        val relayHttp = HttpClient(MockEngine { request -> relay.handle(this, request) })
        val websiteHttp = HttpClient(MockEngine { respond("""{"clientKey":"$websiteKey"}""", HttpStatusCode.OK) })
        return CalendarSyncEngine(
            repository,
            state = { state },
            saveState = { state = it },
            clientKeys = ClientKeySource(settings, websiteHttp, now = { 5_000_000L }, configUrl = { TEST_CONFIG_URL }),
            pushToken = { pushToken },
            deviceName = { deviceName },
            clientFor = { s, k -> RelayClient(s, k, relayHttp) },
        )
    }

    private fun service(id: String, name: String, rev: Long = 0) =
        PlannedService(id, "2026-09-27", name, "10:00", rows = listOf(PlanRow.Section("r1", "Worship")), rev = rev)

    private fun deletion(id: String, version: Long) = PlannedService(
        id, "2026-09-20", "", "", version = version, editedAt = "2026-09-20T09:00:00Z", deleted = true,
    )

    @Test
    fun anUnenrolledPhoneDoesNotTouchTheNetwork() = runTest {
        state = CalendarSyncState()
        val engine = engine()
        assertEquals(SyncStatus.NotEnrolled, engine.status.value)
        assertFalse(engine.sync())
        assertTrue(relay.calls.isEmpty())
    }

    @Test
    fun aKeyThatDoesNotDecodeMeansThisPhoneIsOut() = runTest {
        state = enrolled.copy(instanceKey = "notakeynotakeynotakey")
        val engine = engine()
        assertFalse(engine.sync())
        assertEquals(SyncStatus.Unauthorized, engine.status.value)
        assertTrue(relay.calls.isEmpty())
    }

    @Test
    fun whatTheDesktopPlannedArrivesSanitizedWithPresetsAndTheCursorMovesOn() = runTest {
        relay.desktopWrote(service("svc-1", "Sunday\u0000 Service"))
        relay.desktopWrote(service("svc-2", "Midweek"))
        relay.records["junk"] = SealedRecord("junk", "2026-12-01", "bm90IGEgYm94", rev = 99)
        val presetIndex = """{"presets":[{"id":"p1","name":"Countdown","kind":"timer"}]}"""
        relay.presetsBox = sealing().sealText(presetIndex, PRESETS_RECORD)
        val engine = engine()
        assertTrue(engine.sync())
        val doc = repository.document.value
        assertEquals(setOf("svc-1", "svc-2"), doc.services.map { it.id }.toSet())
        assertEquals("Sunday Service", doc.serviceById("svc-1")!!.name)
        assertEquals(11L, doc.serviceById("svc-1")!!.rev)
        assertEquals(listOf(PresetSummary("p1", "Countdown", kind = "timer")), doc.presets)
        assertEquals(relay.rev, state.cursor)
        assertTrue(state.lastSyncAt.isNotEmpty())
        val status = assertIs<SyncStatus.Synced>(engine.status.value)
        assertEquals(2, status.pulled)
        assertEquals(0, status.pushed)
        assertEquals(listOf("GET changes"), relay.calls)
    }

    @Test
    fun theDesktopsSongbooksArriveThroughTheSamePullAndLandInTheCatalog() = runTest {
        val catalogStore = SongCatalogStore(InMemoryFileStorage())
        val websiteHttp = HttpClient(MockEngine { respond("{}", HttpStatusCode.OK) })
        val relayHttp = HttpClient(MockEngine { request -> relay.handle(this, request) })
        val book = CatalogRecord("Hymnal", songs = listOf(CatalogSong("42", "Here I Am to Worship", 270)))
        val json = Json { encodeDefaults = true; explicitNulls = false }
        val box = sealing().sealText(json.encodeToString(CatalogRecord.serializer(), book), "catalog:Hymnal-cf49adf4")
        relay.rev += 1
        val hymnalId = "catalog:Hymnal-cf49adf4"
        relay.records[hymnalId] = SealedRecord(hymnalId, "2028-12-20", box, rev = relay.rev)
        relay.desktopWrote(service("svc-1", "Sunday"))
        val engine = CalendarSyncEngine(
            repository,
            state = { state },
            saveState = { state = it },
            clientKeys = ClientKeySource(settings, websiteHttp, now = { 5_000_000L }, configUrl = { TEST_CONFIG_URL }),
            clientFor = { s, k -> RelayClient(s, k, relayHttp) },
            catalogStore = catalogStore,
        )

        assertTrue(engine.sync())

        assertEquals(listOf("svc-1"), repository.document.value.services.map { it.id })
        assertEquals(setOf("catalog:Hymnal-cf49adf4"), catalogStore.records.value.keys)
        assertEquals(270, catalogStore.durations().secondsFor(catalogStore.songs().single()))
        assertEquals(1, assertIs<SyncStatus.Synced>(engine.status.value).pulled)

        relay.rev += 1
        relay.tombstones += RemoteTombstone("catalog:Hymnal-cf49adf4", "2026-09-21T00:00:00Z")
        assertTrue(engine.sync())
        assertTrue(catalogStore.isEmpty)
        assertEquals(listOf("svc-1"), repository.document.value.services.map { it.id })
    }

    @Test
    fun localEditsArePushedWithTheirRevisionAndComeBackStamped() = runTest {
        relay.desktopWrote(service("svc-1", "Sunday"))
        val engine = engine()
        engine.sync()
        repository.saveService(repository.service("svc-1")!!.copy(name = "Sunday, renamed here"))
        repository.saveService(service("svc-new", "Added here"))
        assertEquals(setOf("svc-1", "svc-new"), repository.document.value.pendingPush)

        assertTrue(engine.sync())
        val doc = repository.document.value
        assertTrue(doc.pendingPush.isEmpty())
        assertEquals("Sunday, renamed here", doc.serviceById("svc-1")!!.name)
        assertEquals("2026-09-20T12:00:00Z", doc.serviceById("svc-1")!!.updatedAt)
        assertEquals(relay.records.getValue("svc-new").rev, doc.serviceById("svc-new")!!.rev)
        assertEquals("Sunday, renamed here", sealing().open(relay.records.getValue("svc-1"))!!.name)
        assertEquals(2, assertIs<SyncStatus.Synced>(engine.status.value).pushed)
    }

    @Test
    fun aStaleLocalEditGivesWayToTheDesktopsCopy() = runTest {
        relay.desktopWrote(service("svc-1", "Sunday"))
        val engine = engine()
        engine.sync()
        repository.saveService(repository.service("svc-1")!!.copy(name = "Phone edit"))
        // An edit of the same copy, made after the phone's: the tie goes to the later edit.
        relay.desktopWrote(service("svc-1", "Desktop edit").copy(version = 1, editedAt = "2026-09-20T11:00:00Z"))

        assertTrue(engine.sync())
        val doc = repository.document.value
        assertEquals("Desktop edit", doc.serviceById("svc-1")!!.name)
        assertTrue(doc.pendingPush.isEmpty())
        assertEquals("Desktop edit", sealing().open(relay.records.getValue("svc-1"))!!.name)
    }

    @Test
    fun aLocalDeleteReachesTheRelaySealedAndASealedDeletionRemovesHere() = runTest {
        relay.desktopWrote(service("svc-1", "Sunday"))
        relay.desktopWrote(service("svc-2", "Midweek"))
        val engine = engine()
        engine.sync()
        repository.deleteService("svc-1")
        relay.desktopWrote(deletion("svc-2", version = 1))

        assertTrue(engine.sync())
        val doc = repository.document.value
        assertTrue(doc.services.isEmpty())
        assertTrue(doc.pendingDeletes.isEmpty())
        assertEquals(setOf("svc-1", "svc-2"), doc.deletedServices.keys)
        val sent = sealing().open(relay.records.getValue("svc-1"))!!
        assertTrue(sent.deleted)
        assertEquals(1L, sent.version)
        assertTrue(relay.calls.none { it.startsWith("DELETE") }, "the relay's own tombstone is never used")
    }

    @Test
    fun theRelaysOwnPlaintextTombstoneDeletesNothing() = runTest {
        relay.desktopWrote(service("svc-1", "Sunday"))
        val engine = engine()
        engine.sync()
        relay.rev += 1
        relay.tombstones += RemoteTombstone("svc-1", "2099-01-01T00:00:00Z")

        assertTrue(engine.sync())
        assertEquals("Sunday", repository.service("svc-1")?.name)
    }

    @Test
    fun anOldCopyHandedBackByTheRelayCannotOverwriteANewerOne() = runTest {
        relay.desktopWrote(service("svc-1", "Current").copy(version = 5, editedAt = "2026-09-20T09:00:00Z"))
        val engine = engine()
        engine.sync()
        relay.desktopWrote(service("svc-1", "Stale").copy(version = 3, editedAt = "2026-09-20T09:30:00Z"))

        assertTrue(engine.sync())
        assertEquals("Current", repository.service("svc-1")?.name)
    }

    @Test
    fun anOldCopyHandedBackCannotBringADeletedServiceBack() = runTest {
        relay.desktopWrote(service("svc-1", "Sunday").copy(version = 2))
        val engine = engine()
        engine.sync()
        repository.deleteService("svc-1")
        engine.sync()
        relay.desktopWrote(service("svc-1", "Sunday").copy(version = 2, editedAt = "2026-09-20T09:00:00Z"))

        assertTrue(engine.sync())
        assertNull(repository.service("svc-1"))
    }

    @Test
    fun aRefusedWriteThatOutranksTheRelaysCopyIsSentAgain() = runTest {
        relay.desktopWrote(service("svc-1", "Sunday").copy(version = 1, editedAt = "2026-09-20T08:00:00Z"))
        val engine = engine()
        engine.sync()
        repository.saveService(repository.service("svc-1")!!.copy(name = "Phone edit"))
        // Another edit of the same copy lands first, made earlier than the phone's.
        relay.desktopWrote(service("svc-1", "Earlier edit").copy(version = 2, editedAt = "2026-09-20T09:00:00Z"))

        assertTrue(engine.sync())
        assertEquals("Phone edit", repository.service("svc-1")?.name)
        assertEquals(setOf("svc-1"), repository.document.value.pendingPush, "written again next round")
        assertTrue(engine.sync())
        assertEquals("Phone edit", sealing().open(relay.records.getValue("svc-1"))!!.name)
        assertTrue(repository.document.value.pendingPush.isEmpty())
    }

    @Test
    fun anEditTimeAheadOfThisPhonesClockIsTakenAsNow() = runTest {
        relay.desktopWrote(service("svc-1", "From the future").copy(version = 1, editedAt = "2099-01-01T00:00:00Z"))

        assertTrue(engine().sync())
        assertTrue(repository.service("svc-1")!!.editedAt < "2099", "clamped to the phone's own clock")
    }

    @Test
    fun aRevokedPhoneStopsAndSaysSo() = runTest {
        val engine = engine()
        assertTrue(engine.sync())
        relay.deviceToken = "someone-else"
        assertFalse(engine.sync())
        assertEquals(SyncStatus.Unauthorized, engine.status.value)
    }

    @Test
    fun aPhoneRefusedBeforeItEverSyncedIsToldItsInviteExpired() = runTest {
        relay.deviceToken = "someone-else"
        val engine = engine()
        assertFalse(engine.sync())
        assertEquals(SyncStatus.CodeExpired, engine.status.value)
    }

    @Test
    fun aFullPageIsFollowedUntilTheRelayHasNothingMore() = runTest {
        relay.desktopWrote(service("svc-1", "One"))
        relay.desktopWrote(service("svc-2", "Two"))
        relay.desktopWrote(service("svc-3", "Three"))
        relay.pageSize = 2
        val engine = engine()
        assertTrue(engine.sync())
        assertEquals(listOf("GET changes", "GET changes"), relay.calls)
        assertEquals("One", repository.service("svc-1")!!.name)
        assertEquals("Three", repository.service("svc-3")!!.name)
        assertEquals(relay.rev, state.cursor, "the cursor ends on the relay's revision, not short of it")
    }

    @Test
    fun aRotatedClientKeyIsFetchedFromTheWebsiteAndTheRoundRepeated() = runTest {
        relay.desktopWrote(service("svc-1", "Sunday"))
        relay.clientKey = "rotatedkeyrotatedkey"
        websiteKey = "rotatedkeyrotatedkey"
        val engine = engine()
        assertTrue(engine.sync())
        assertEquals("rotatedkeyrotatedkey", settings.relayClientKey)
        assertEquals(listOf("GET changes", "GET changes"), relay.calls)
        assertEquals("Sunday", repository.service("svc-1")!!.name)
    }

    @Test
    fun whenTheWebsiteStillHandsOutTheOldKeyTheRoundFails() = runTest {
        relay.clientKey = "rotatedkeyrotatedkey"
        val engine = engine()
        assertFalse(engine.sync())
        assertIs<SyncStatus.Failed>(engine.status.value)
    }

    @Test
    fun thePushTokenIsRegisteredOnceAndAgainOnlyWhenItChanges() = runTest {
        pushToken = "fcm-1"
        val engine = engine()
        engine.sync()
        engine.sync()
        assertEquals(listOf("fcm-1"), relay.pushTokens)
        assertEquals("fcm-1", state.registeredPushToken)
        pushToken = "fcm-2"
        engine.sync()
        assertEquals(listOf("fcm-1", "fcm-2"), relay.pushTokens)
    }

    @Test
    fun aRelayWhoseRevisionWentBackwardsIsNotTrusted() = runTest {
        state = enrolled.copy(cursor = 500)
        val engine = engine()
        assertFalse(engine.sync())
        assertIs<SyncStatus.Failed>(engine.status.value)
        assertEquals(500L, state.cursor)
    }

    @Test
    fun leavingForgetsTheEnrollment() = runTest {
        val engine = engine()
        engine.leave()
        assertFalse(state.isEnrolled)
        assertEquals(SyncStatus.NotEnrolled, engine.status.value)
        assertFalse(engine.isEnrolled)
    }

    @Test
    fun aNetworkThatFailsUnderneathIsReportedNotThrown() = runTest {
        // A dropped WiFi or a certificate the clock says is not valid yet arrives as an IOException
        // from the engine; uncaught, one took the whole app down.
        val broken = HttpClient(MockEngine { throw IOException("Chain validation failed") })
        val engine = CalendarSyncEngine(
            repository,
            state = { state },
            saveState = { state = it },
            clientKeys = ClientKeySource(settings, broken, now = { 5_000_000L }, configUrl = { TEST_CONFIG_URL }),
            clientFor = { s, k -> RelayClient(s, k, broken) },
        )

        assertFalse(engine.sync())
        val status = assertIs<SyncStatus.Failed>(engine.status.value)
        assertTrue("Chain validation failed" in status.message)
        assertTrue(state.isEnrolled, "a network failure is not a reason to forget the enrollment")
    }

    @Test
    fun anythingElseARoundThrowsIsReportedNotThrown() = runTest {
        // CHURCH-PRESENTER-MOBILE-28: the first round after pairing threw something the round did
        // not list, straight out of the sync loop, and the coroutine runtime aborted the app.
        val engine = CalendarSyncEngine(
            repository,
            state = { state },
            saveState = { state = it },
            clientKeys = ClientKeySource(settings, HttpClient(MockEngine { error("unused") }), now = { 5_000_000L }),
            clientFor = { _, _ -> throw UnsupportedOperationException("Algorithm not found: AES-GCM") },
        )

        assertFalse(engine.sync())
        val status = assertIs<SyncStatus.Failed>(engine.status.value)
        assertTrue("AES-GCM" in status.message)
        assertTrue(state.isEnrolled, "a round that fails is not a reason to forget the enrollment")

        // And the next round still runs: one failure does not wedge the engine.
        assertFalse(engine.sync())
        assertIs<SyncStatus.Failed>(engine.status.value)
    }

    @Test
    fun thisPhonesNameIsSentSealedOnceAndAgainOnlyWhenItChanges() = runTest {
        state = enrolled.copy(deviceId = "phone-1")
        deviceName = "  Anna's iPad  "
        val engine = engine()

        assertTrue(engine.sync())
        assertEquals(1, relay.nameBoxes.size)
        assertTrue("Anna" !in relay.nameBoxes.single(), "the relay only ever sees the sealed name")
        assertEquals("Anna's iPad", state.registeredName)

        assertTrue(engine.sync())
        assertEquals(1, relay.nameBoxes.size, "an unchanged name is not sent again")

        deviceName = "Front desk"
        assertTrue(engine.sync())
        assertEquals(2, relay.nameBoxes.size)
        assertEquals("Front desk", state.registeredName)
    }

    @Test
    fun aPhoneWithNoDeviceIdOrNoNameSendsNone() = runTest {
        deviceName = "Anna's iPad"
        assertTrue(engine().sync())
        state = enrolled.copy(deviceId = "phone-1")
        deviceName = "   "
        assertTrue(engine().sync())
        assertTrue(relay.nameBoxes.isEmpty())
    }

    @Test
    fun aNameTheRelayRefusesIsTriedAgainNextRound() = runTest {
        state = enrolled.copy(deviceId = "phone-1")
        deviceName = "Anna's iPad"
        val refusing = HttpClient(
            MockEngine { request ->
                if (request.url.encodedPath.endsWith("devices/me/name")) {
                    respond("", HttpStatusCode.ServiceUnavailable)
                } else {
                    relay.handle(this, request)
                }
            },
        )
        val website = HttpClient(MockEngine { respond("{}", HttpStatusCode.OK) })
        val engine = CalendarSyncEngine(
            repository,
            state = { state },
            saveState = { state = it },
            clientKeys = ClientKeySource(settings, website, now = { 5_000_000L }, configUrl = { TEST_CONFIG_URL }),
            deviceName = { deviceName },
            clientFor = { s, k -> RelayClient(s, k, refusing) },
        )

        assertTrue(engine.sync(), "the name is a courtesy; the round itself still succeeds")
        assertEquals("", state.registeredName)
    }

    @Test
    fun aPendingEditForAServiceThatIsGoneIsDroppedAndOnlyItsDeletionIsSent() = runTest {
        repository.saveService(service("svc-1", "Sunday"))
        repository.deleteService("svc-1")
        val engine = engine()
        assertTrue(engine.sync())
        assertEquals(1, relay.calls.count { it == "PUT records/svc-1" })
        assertTrue(sealing().open(relay.records.getValue("svc-1"))!!.deleted)
        assertTrue(repository.document.value.pendingPush.isEmpty())
    }

    @Test
    fun aRecordThatOpensButIsNotAServiceIsLeftOut() = runTest {
        relay.rev += 1
        val notAService = sealing().sealText("""{"hello":"world"}""", "odd-1")
        relay.records["odd-1"] = SealedRecord("odd-1", "2026-12-01", notAService, rev = relay.rev)
        relay.desktopWrote(service("svc-1", "Sunday"))
        assertTrue(engine().sync())
        assertEquals(listOf("svc-1"), repository.document.value.services.map { it.id })
    }
}

private const val TEST_CONFIG_URL = "https://keys.example/k3v9q"
