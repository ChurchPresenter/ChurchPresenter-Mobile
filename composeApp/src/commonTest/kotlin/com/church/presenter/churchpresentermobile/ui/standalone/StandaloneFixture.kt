package com.church.presenter.churchpresentermobile.ui.standalone

import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.SlideEnvelope
import com.church.presenter.churchpresentermobile.present.OutputSink
import com.church.presenter.churchpresentermobile.present.SinkRegistry
import com.church.presenter.churchpresentermobile.present.SinkState
import com.church.presenter.churchpresentermobile.present.SinkStatus
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.testutil.FakeOutputSink
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A real [StandaloneEngine] with a [FakeOutputSink] behind it, for photographing this phone's own controls
 * inside the app's screens. `:live-controls` tests those controls over its own fuller copy.
 */
internal class StandaloneFixture {
    val registry = SinkRegistry()
    val sink = FakeOutputSink(id = "screen", displayName = "The hall screen")
    val engine = StandaloneEngine(MutableStateFlow(AppMode.STANDALONE), registry)

    init {
        // Registration is enough: the registry broadcasts to every sink it holds,
        // and attaching is what a real display does with the frames it receives.
        registry.register(sink)
    }
}

/**
 * A sink whose state can be set outright.
 *
 * [FakeOutputSink.attach] is a suspend function, which a composition test has no
 * scope to call; the chip and the outputs list only ever read [status], so this
 * publishes one directly.
 */
internal class TestSink(
    override val id: String,
    displayName: String,
    state: SinkState = SinkState.DETACHED,
    detail: String? = null,
) : OutputSink {
    private val _status = MutableStateFlow(
        SinkStatus(id = id, displayName = displayName, state = state, detail = detail),
    )
    override val status: StateFlow<SinkStatus> = _status.asStateFlow()

    val rendered = mutableListOf<SlideEnvelope>()

    fun publish(status: SinkStatus) { _status.value = status }

    override suspend fun attach() = Unit

    override suspend fun detach() = Unit

    override fun render(envelope: SlideEnvelope) { rendered += envelope }
}
