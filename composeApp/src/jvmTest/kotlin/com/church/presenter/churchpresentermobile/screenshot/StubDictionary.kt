package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.model.StrongsEntry
import com.church.presenter.churchpresentermobile.network.DictionaryService
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.mockClient
import com.church.presenter.churchpresentermobile.ui.DictionaryScreen
import com.church.presenter.churchpresentermobile.viewmodel.DictionaryBible
import io.ktor.client.engine.mock.respond
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** The dictionary as the More tab's open tool, listing [entries] from a desktop with no Bible. */
@Composable
internal fun StubDictionary(entries: List<StrongsEntry>) {
    val sender = remember { FakeWsSender() }
    DictionaryScreen(
        appSettings = remember { AppSettings(InMemorySettingsStorage()) },
        eventService = sender,
        bibleServiceFactory = { NoBible },
        modifier = Modifier.fillMaxSize(),
        serviceFactory = {
            val body = Json.encodeToString(ListSerializer(StrongsEntry.serializer()), entries)
            DictionaryService(it, sender, mockClient { respond(body) })
        },
    )
}

/** What the More tab's golden lists: one Hebrew and one Greek entry. */
internal val defaultDictionary = listOf(
    StrongsEntry(
        number = "H1254",
        word = "bara",
        transliteration = "baw-raw",
        pronunciation = "baw-raw'",
        definition = "to shape, create; compare H1262 and G26",
        kjvUsage = "create, creator, choose, make",
        occurrences = 54,
    ),
    StrongsEntry(
        number = "G26",
        word = "agape",
        transliteration = "ag-ah-pay",
        pronunciation = "ag-ah'-pay",
        definition = "love, affection, benevolence",
        kjvUsage = "love, charity, feast of charity",
        occurrences = 116,
    ),
)

private object NoBible : DictionaryBible {
    override suspend fun getBooks(): Result<List<BibleBook>> = Result.success(emptyList())
    override suspend fun getChapter(bookNumber: Int, chapter: Int): Result<List<BibleVerse>> =
        Result.success(emptyList())
    override fun closeClient() = Unit
}
