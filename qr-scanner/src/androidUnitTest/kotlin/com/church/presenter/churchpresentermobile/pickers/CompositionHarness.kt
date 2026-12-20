package com.church.presenter.churchpresentermobile.pickers

import android.content.Context
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.Recomposer
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityOptionsCompat
import kotlin.coroutines.CoroutineContext

/** A composition that emits no nodes: the pickers only remember state and register a launcher. */
private object NoNodes : AbstractApplier<Unit>(Unit) {
    override fun insertTopDown(index: Int, instance: Unit) = Unit
    override fun insertBottomUp(index: Int, instance: Unit) = Unit
    override fun remove(index: Int, count: Int) = Unit
    override fun move(from: Int, to: Int, count: Int) = Unit
    override fun onClear() = Unit
}

/**
 * Stands in for the activity's result registry: records what each launch asked for, and lets the
 * test answer it as the system picker would.
 */
internal class FakeResultRegistry : ActivityResultRegistry() {
    val launches = mutableListOf<Pair<Int, Any?>>()
    val owner = object : ActivityResultRegistryOwner {
        override val activityResultRegistry = this@FakeResultRegistry
    }

    override fun <I, O> onLaunch(
        requestCode: Int,
        contract: ActivityResultContract<I, O>,
        input: I,
        options: ActivityOptionsCompat?,
    ) {
        launches += requestCode to input
    }

    /** Answers the latest launch with [result], as the picker returning would. */
    fun answer(result: Any?) {
        dispatchResult(launches.last().first, result)
    }
}

/**
 * Composes [content] once, with [context] as `LocalContext` and [registry] as the activity's result
 * registry, on a composition driven by [effects] (the test's `backgroundScope`, so launched work runs on
 * its clock and ends with the test). No Android view and no Robolectric: the Compose runtime runs on the plain JVM.
 */
internal fun composeOnce(
    effects: CoroutineContext,
    context: Context,
    registry: ActivityResultRegistry,
    extra: Array<ProvidedValue<*>> = emptyArray(),
    content: @Composable () -> Unit,
): Composition {
    val owner = object : ActivityResultRegistryOwner {
        override val activityResultRegistry = registry
    }
    return Composition(NoNodes, Recomposer(effects)).apply {
        setContent {
            CompositionLocalProvider(
                LocalContext provides context,
                LocalActivityResultRegistryOwner provides owner,
                *extra,
                content = content,
            )
        }
    }
}
