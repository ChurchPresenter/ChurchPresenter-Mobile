package com.church.presenter.churchpresentermobile.screenshot

import com.church.presenter.churchpresentermobile.model.DevicePermissions
import com.church.presenter.churchpresentermobile.model.ServerStatus
import com.church.presenter.churchpresentermobile.model.StatusWarning
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState

/** The connection states the Server page explains. */
internal enum class Desktop(val state: StatusUiState?) {
    CONNECTED(
        StatusUiState.Success(
            ServerStatus(appVersion = "1.4.2", bibles = listOf("KJV", "ESV"), songbooks = listOf("Hymns")),
            emptyList(),
        ),
    ),
    LONG_NAMES(
        StatusUiState.Success(
            ServerStatus(
                appVersion = "1.4.2",
                bibles = listOf("King James Version (1769) with Strong's numbers", "English Standard Version"),
                songbooks = listOf("Hymns of the Christian Church and Mission, second edition"),
            ),
            emptyList(),
        ),
    ),
    LIMITED(
        StatusUiState.Success(
            ServerStatus(
                appVersion = "1.4.2",
                permissions = DevicePermissions(canPresent = false, canAddToSchedule = false, canUploadFiles = false),
            ),
            listOf(
                StatusWarning.PresentBlocked,
                StatusWarning.ScheduleBlocked,
                StatusWarning.UploadBlocked,
                StatusWarning.NoBibles,
                StatusWarning.NoSongbooks,
            ),
        ),
    ),
    CHECKING(StatusUiState.Loading),
    UNREACHABLE(StatusUiState.Error("Connection refused")),
    REJECTED(StatusUiState.Unauthorized(401)),
    WRONG_SERVER(StatusUiState.NotChurchPresenter("hello from nginx")),
    NONE(null),
}
