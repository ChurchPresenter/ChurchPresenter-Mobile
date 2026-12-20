package com.church.presenter.churchpresentermobile.ui

import android.app.Activity
import android.content.res.Configuration
import android.util.DisplayMetrics
import android.view.View
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.InspectableValue
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalProvidableLocaleList
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEventDispatcher
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.InternalResourceApi
import org.jetbrains.compose.resources.LocalResourceReader
import org.jetbrains.compose.resources.ResourceReader
import java.io.File
import java.util.Base64

/** What every string resource reads as here: the Android unit-test JVM has no assets to read them from. */
internal const val RESOURCE_WORDS = "words from the resources"

@OptIn(ExperimentalResourceApi::class, InternalResourceApi::class)
private object Words : ResourceReader {
    private val record =
        "string|any|${Base64.getEncoder().encodeToString(RESOURCE_WORDS.toByteArray())}".toByteArray()

    override suspend fun read(path: String) = record
    override suspend fun readPart(path: String, offset: Long, size: Long) = record
    override fun getUri(path: String) = path
}

/** Keeps the tree of what was composed, without laying any of it out. */
private class Nodes(private val children: MutableMap<Any, MutableList<Any>> = mutableMapOf()) :
    AbstractApplier<Any>(Unit) {

    private fun under(parent: Any) = children.getOrPut(parent) { mutableListOf() }

    fun all(from: Any = root): List<Any> = under(from).flatMap { listOf(it) + all(it) }

    override fun insertTopDown(index: Int, instance: Any) = under(current).add(index, instance)
    override fun insertBottomUp(index: Int, instance: Any) = Unit
    override fun remove(index: Int, count: Int) = repeat(count) { under(current).removeAt(index) }
    override fun move(from: Int, to: Int, count: Int) = error("nothing on this screen moves")
    override fun onClear() = children.clear()
}

/** [name] read off an object whose class Compose keeps to itself. */
private fun Any.read(name: String): Any? =
    generateSequence<Class<*>>(javaClass) { it.superclass }
        .flatMap { it.declaredFields.asSequence() }
        .firstOrNull { it.name == name }
        ?.apply { isAccessible = true }
        ?.get(this)

/** Every modifier given to a node, in order. The node holds them until it is laid out, which it never is here. */
private fun modifiers(node: Any): List<Modifier.Element> =
    (node.read("pendingModifier") as? Modifier ?: Modifier).foldIn(emptyList()) { found, element -> found + element }

/** What an activity is to the screen it shows: its lifecycle, its ViewModels and its back gesture. */
private class Owner : OnBackPressedDispatcherOwner, NavigationEventDispatcherOwner, ViewModelStoreOwner {
    private val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
    override val lifecycle: Lifecycle get() = registry
    override val viewModelStore = ViewModelStore()
    override val navigationEventDispatcher = NavigationEventDispatcher()
    override val onBackPressedDispatcher = OnBackPressedDispatcher()
    private val gesture = DirectNavigationEventInput().also { navigationEventDispatcher.addInput(it) }

    fun back() = gesture.backCompleted()
}

/**
 * A screen composed on the plain Android unit-test JVM: no emulator and no Robolectric. Nothing
 * is measured or drawn, but every effect runs, [texts] and [tags] say what is on the screen, and [click] and
 * [back] are what the remote does.
 *
 * @param files The app's private folder, where signage keeps what it plays.
 */
internal class ComposedTv(files: File, private val scope: CoroutineScope) {
    val view = mockk<View>(relaxed = true)
    private val clock = BroadcastFrameClock()
    private val recomposer = Recomposer(scope.coroutineContext + clock)
    private val nodes = Nodes()
    private val owner = Owner()
    private val composition = Composition(nodes, recomposer)
    private var frame = 0L
    private val activity = mockk<Activity>(relaxed = true) {
        every { filesDir } returns files
        every { applicationContext } returns this@mockk
        every { resources.displayMetrics } returns DisplayMetrics().apply {
            widthPixels = 1920
            heightPixels = 1080
        }
    }

    @OptIn(ExperimentalResourceApi::class, InternalResourceApi::class)
    fun show(content: @Composable () -> Unit) {
        scope.launch(clock) { recomposer.runRecomposeAndApplyChanges() }
        composition.setContent {
            CompositionLocalProvider(
                LocalConfiguration provides Configuration(),
                LocalContext provides activity,
                LocalDensity provides Density(1f),
                LocalFontFamilyResolver provides mockk(relaxed = true),
                LocalClipboard provides mockk(relaxed = true),
                LocalFocusManager provides mockk(relaxed = true),
                LocalGraphicsContext provides mockk(relaxed = true),
                LocalHapticFeedback provides mockk(relaxed = true),
                LocalInputModeManager provides mockk(relaxed = true),
                LocalLifecycleOwner provides owner,
                LocalNavigationEventDispatcherOwner provides owner,
                LocalOnBackPressedDispatcherOwner provides owner,
                LocalSoftwareKeyboardController provides mockk(relaxed = true),
                LocalTextToolbar provides mockk(relaxed = true),
                LocalUriHandler provides mockk(relaxed = true),
                LocalViewModelStoreOwner provides owner,
                LocalWindowInfo provides mockk(relaxed = true),
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalProvidableLocaleList provides LocaleList(Locale("en")),
                LocalResourceReader provides Words,
                LocalView provides view,
                LocalViewConfiguration provides mockk(relaxed = true),
                content = content,
            )
        }
    }

    /** Presses OK on the control carrying [tag]. */
    fun click(tag: String) {
        val control = nodes.all().map(::modifiers).first { held -> held.any { it.tag() == tag } }
        @Suppress("UNCHECKED_CAST") // Clickable's own field, which is a plain () -> Unit.
        (control.firstNotNullOf { it.read("onClick") } as () -> Unit)()
    }

    /** Presses Back. */
    fun back() = owner.back()

    /** Draws frames until [condition] holds; the test's budget is what stops it. */
    suspend fun until(condition: () -> Boolean) {
        var n=0
        while (!condition()) {
 if(n++==100) println("DBG tags=${tags()} texts=${texts()} state=${recomposer.currentState.value} pending=${recomposer.hasPendingWork}")
            frame()
            delay(POLL_MS)
        }
    }

    /** One frame, [FRAME_MS] after the last: what changed since is composed again. */
    fun frame() {
        Snapshot.sendApplyNotifications()
        frame += FRAME_MS * NANOS_PER_MS
        clock.sendFrame(frame)
    }

    fun texts(): List<String> = nodes.all().flatMap(::modifiers).mapNotNull { it.read("text") as? String }

    fun tags(): List<String> = nodes.all().flatMap(::modifiers).mapNotNull { it.tag() }

    private fun Modifier.Element.tag(): String? =
        takeIf { (it as? InspectableValue)?.nameFallback == "testTag" }?.read("tag") as? String

    /** Whether something is drawn from [file], as a picture is. */
    fun draws(file: File): Boolean = nodes.all().flatMap(::modifiers).any { file.path in it.toString() }

    /** Takes signage off the screen and ends what ran for it. */
    fun leave() {
        composition.dispose()
        owner.viewModelStore.clear()
        recomposer.cancel()
    }

    private companion object {
        const val POLL_MS = 5L
        const val FRAME_MS = 1_000L
        const val NANOS_PER_MS = 1_000_000L
    }
}
