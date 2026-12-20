package com.church.presenter.churchpresentermobile.ui.standalone

import android.app.Activity
import android.content.res.Configuration
import android.view.View
import androidx.compose.runtime.Applier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.savedstate.compose.LocalSavedStateRegistryOwner
import io.mockk.mockk
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent

/** Compose's own tree, which it keeps to itself: the root every node goes under, and what puts them there. */
private val rootNode: Any get() = Class.forName("androidx.compose.ui.node.LayoutNode").getConstructor().newInstance()

private fun applierOf(root: Any) =
    Class.forName("androidx.compose.ui.node.UiApplier").getConstructor(root.javaClass).newInstance(root) as Applier<*>

/** Every node under this one, outermost first. */
private fun Any.nodes(): List<Any> =
    (javaClass.getMethod("getChildrenInfo").invoke(this) as List<*>).filterNotNull().flatMap { listOf(it) + it.nodes() }

/** [name] read off an object whose class Compose keeps to itself. */
private fun Any.read(name: String): Any? =
    generateSequence<Class<*>>(javaClass) { it.superclass }
        .flatMap { it.declaredFields.asSequence() }
        .firstOrNull { it.name == name }
        ?.apply { isAccessible = true }
        ?.get(this)

private val composeOwnerClass = Class.forName("androidx.compose.ui.node.Owner").kotlin

private fun provideOwner(owner: Any): ProvidedValue<*> {
    val locals = Class.forName("androidx.compose.ui.platform.CompositionLocalsKt")
    val local = locals.getMethod("getLocalOwner").invoke(null)
    return ProvidableCompositionLocal::class.java.getMethod("provides", Any::class.java)
        .invoke(local, owner) as ProvidedValue<*>
}

/**
 * Part of an output composed on the plain Android unit-test JVM: no emulator and no Robolectric. Nothing is
 * measured or drawn, but effects run, and [updateViews] gives every `AndroidView` the update it gets from a
 * window. Cut down from :tv's `ComposedTv`, which says more.
 */
internal class ComposedOutput(private val scope: TestScope) {
    val activity = mockk<Activity>(relaxed = true)
    private val view = mockk<View>(relaxed = true, moreInterfaces = arrayOf(composeOwnerClass))
    private val clock = BroadcastFrameClock()
    private val recomposer = Recomposer(scope.backgroundScope.coroutineContext + clock)
    private val root = rootNode
    private val composition = Composition(applierOf(root), recomposer)
    private var frame = 0L
    private val owner = object : LifecycleOwner {
        private val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        override val lifecycle: Lifecycle get() = registry
    }

    fun show(content: @Composable () -> Unit) {
        scope.backgroundScope.launch(clock) { recomposer.runRecomposeAndApplyChanges() }
        composition.setContent {
            CompositionLocalProvider(
                provideOwner(view),
                LocalConfiguration provides Configuration(),
                LocalContext provides activity,
                LocalDensity provides Density(1f),
                LocalLayoutDirection provides LayoutDirection.Ltr,
                LocalLifecycleOwner provides owner,
                LocalSavedStateRegistryOwner provides mockk(relaxed = true),
                LocalView provides view,
                content = content,
            )
        }
        scope.runCurrent()
        updateViews()
    }

    /** Draws a frame, so what changed since the last is composed again. */
    fun frame() {
        Snapshot.sendApplyNotifications()
        scope.runCurrent()
        frame += NANOS_PER_FRAME
        clock.sendFrame(frame)
        scope.runCurrent()
        updateViews()
    }

    /** How many nodes are on the screen. */
    val nodeCount: Int get() = root.nodes().size

    private fun updateViews() = root.nodes().mapNotNull { it.read("interopViewFactoryHolder") }
        .forEach { (it.read("update") as Function0<*>)() }

    /** Takes it off the screen. */
    fun leave() {
        composition.dispose()
        scope.runCurrent()
    }

    private companion object {
        const val NANOS_PER_FRAME = 16_000_000L
    }
}
