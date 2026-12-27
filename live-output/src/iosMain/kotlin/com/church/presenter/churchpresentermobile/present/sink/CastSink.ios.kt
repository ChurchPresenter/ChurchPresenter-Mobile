package com.church.presenter.churchpresentermobile.present.sink

import com.church.presenter.churchpresentermobile.present.OutputSink
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

actual fun createCastSink(): OutputSink? = CastTvs.tv?.let {
    CastTvSink(it, CastTvs.state, CoroutineScope(SupervisorJob() + Dispatchers.Main))
}

actual fun chooseCastTv() {
    CastTvs.tv?.choose()
}

actual fun stopCasting() {
    CastTvs.tv?.stop()
}
