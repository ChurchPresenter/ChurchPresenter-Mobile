package com.church.presenter.churchpresentermobile.ui

import android.app.Activity
import android.content.res.Configuration
import android.util.DisplayMetrics
import android.view.View
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Applier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.InspectableValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalProvidableLocaleList
import androidx.compose.ui.platform.LocalView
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
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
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

    /** Every icon is an empty one. */
    private val icon = """
        <vector xmlns:android="http://schemas.android.com/apk/res/android"
            android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"/>
    """.trim().toByteArray()

    override suspend fun read(path: String) = icon
    override suspend fun readPart(path: String, offset: Long, size: Long) = record
    override fun getUri(path: String) = path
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

/** Compose's own tree, which it keeps to itself: the root every node goes under, and what puts them there. */
private val rootNode: Any get() = Class.forName("androidx.compose.ui.node.LayoutNode").getConstructor().newInstance()

private fun applierOf(root: Any) =
    Class.forName("androidx.compose.ui.node.UiApplier").getConstructor(root.javaClass).newInstance(root) as Applier<*>

/** Every node under this one, outermost first. */
private fun Any.nodes(): List<Any> =
    (javaClass.getMethod("getChildrenInfo").invoke(this) as List<*>).filterNotNull().flatMap { listOf(it) + it.nodes() }

private val composeOwnerClass = Class.forName("androidx.compose.ui.node.Owner").kotlin

/**
 * Where Compose reads everything the window gives it: clipboard, focus, fonts, keyboard. It keeps both to
 * itself, so they are reached by name; a stand-in there answers for all of them at once.
 */
private fun provideOwner(owner: Any): ProvidedValue<*> {
    val locals = Class.forName("androidx.compose.ui.platform.CompositionLocalsKt")
    val local = locals.getMethod("getLocalOwner").invoke(null)
    return ProvidableCompositionLocal::class.java.getMethod("provides", Any::class.java)
        .invoke(local, owner) as ProvidedValue<*>
}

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
    val view = mockk<View>(relaxed = true, moreInterfaces = arrayOf(composeOwnerClass))
    private val clock = BroadcastFrameClock()
    private val recomposer = Recomposer(scope.coroutineContext + clock)
    private val root = rootNode
    private val owner = Owner()
    private val composition = Composition(applierOf(root), recomposer)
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
                provideOwner(view),
                LocalConfiguration provides Configuration(),
                LocalContext provides activity,
                LocalDensity provides Density(1f),
                LocalLifecycleOwner provides owner,
                LocalNavigationEventDispatcherOwner provides owner,
                LocalOnBackPressedDispatcherOwner provides owner,
                LocalViewModelStoreOwner provides owner,
                LocalSavedStateRegistryOwner provides mockk(relaxed = true),
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalProvidableLocaleList provides LocaleList(Locale("en")),
                LocalResourceReader provides Words,
                LocalView provides view,
                content = content,
            )
        }
    }

    /** Presses OK on the control carrying [tag]. */
    fun click(tag: String) {
        val control = root.nodes().map(::modifiers).first { held -> held.any { it.tag() == tag } }
        (control.firstNotNullOf { it.read("onClick") } as Function0<*>)()
    }

    /** Presses Back. */
    fun back() = owner.back()

    /** Draws frames until [condition] holds; the test's budget is what stops it. */
    suspend fun until(condition: () -> Boolean) {
        while (!condition()) {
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

    fun texts(): List<String> = root.nodes().flatMap(::modifiers).mapNotNull { it.read("text") as? String }

    fun tags(): List<String> = root.nodes().flatMap(::modifiers).mapNotNull { it.tag() }

    private fun Modifier.Element.tag(): String? =
        takeIf { (it as? InspectableValue)?.nameFallback == "testTag" }?.read("tag") as? String

    /** Whether something is drawn from [file], as a picture is. */
    fun draws(file: File): Boolean = root.nodes().flatMap(::modifiers).any { file.path in it.toString() }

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
