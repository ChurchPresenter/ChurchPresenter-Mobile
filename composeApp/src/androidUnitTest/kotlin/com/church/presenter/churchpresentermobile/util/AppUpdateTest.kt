package com.church.presenter.churchpresentermobile.util

import android.os.RemoteException
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.lifecycle.Lifecycle
import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.gms.tasks.Task
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallException
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallErrorCode
import com.google.android.play.core.install.model.UpdateAvailability
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Whether, and how, the app offers a Play Store update.
 *
 * Two decisions matter. A *flexible* update downloads in the background and
 * lets the operator keep working; an *immediate* one takes the whole screen, so
 * it is only right when Play refuses the flexible kind or when a previous
 * immediate update was interrupted mid-download. Getting that wrong means a
 * full-screen updater in front of someone about to start a service.
 *
 * The other is the failure path. Most installs of this app are sideloaded APKs
 * (see TESTING.md) and emulators, where there is no Play Store to ask. Those
 * answers are the app's normal state, not defects, and must not be reported as
 * non-fatals — that is how the Crashlytics dashboard fills with noise.
 */
class AppUpdateTest {

    @AfterTest
    fun unmock() = unmockkAll()

    private val activity = mockk<ComponentActivity>(relaxed = true)
    private val launcher = mockk<ActivityResultLauncher<IntentSenderRequest>>(relaxed = true)
    private val manager = mockk<AppUpdateManager>(relaxed = true)

    init {
        // Every scenario below is exercising what happens once Play Core is
        // asked — installer detection itself is covered separately below.
        // The unit-test JVM reports SDK 0, so AppUpdate takes its pre-Android-11
        // branch and asks the deprecated call — which is the one to stub.
        @Suppress("DEPRECATION")
        every {
            activity.packageManager.getInstallerPackageName(activity.packageName)
        } returns "com.android.vending"
        every { activity.lifecycle.currentState } returns Lifecycle.State.RESUMED
    }

    /** Play answers with an update in the given state. */
    private fun playAnswers(availability: Int, flexibleAllowed: Boolean = true) {
        val info = mockk<AppUpdateInfo> {
            every { updateAvailability() } returns availability
            every { isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) } returns flexibleAllowed
            every { isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) } returns true
        }
        val task = mockk<Task<AppUpdateInfo>>()
        every { task.addOnSuccessListener(any<OnSuccessListener<AppUpdateInfo>>()) } answers {
            firstArg<OnSuccessListener<AppUpdateInfo>>().onSuccess(info)
            task
        }
        every { task.addOnFailureListener(any()) } returns task
        install(task)
    }

    /** Play cannot be reached at all. */
    private fun playFails(error: Exception) {
        val task = mockk<Task<AppUpdateInfo>>()
        every { task.addOnSuccessListener(any<OnSuccessListener<AppUpdateInfo>>()) } returns task
        every { task.addOnFailureListener(any()) } answers {
            firstArg<OnFailureListener>().onFailure(error)
            task
        }
        install(task)
    }

    private fun install(task: Task<AppUpdateInfo>) {
        every { manager.appUpdateInfo } returns task
        mockkStatic(AppUpdateManagerFactory::class)
        every { AppUpdateManagerFactory.create(any()) } returns manager
    }

    private fun check() = AppUpdate.checkAndPrompt(activity, launcher)

    /** The update type the flow was actually launched with. */
    private fun launchedType(): Int {
        val options = slot<AppUpdateOptions>()
        verify { manager.startUpdateFlowForResult(any(), launcher, capture(options)) }
        return options.captured.appUpdateType()
    }

    // ── Which flow is offered ────────────────────────────────────────────

    @Test
    fun `an available update is offered in the background`() {
        // Flexible: the download runs while the operator carries on.
        playAnswers(UpdateAvailability.UPDATE_AVAILABLE)

        check()

        assertEquals(AppUpdateType.FLEXIBLE, launchedType())
    }

    @Test
    fun `an update Play will not allow in the background takes the screen`() {
        // Play refuses flexible for some staleness/priority combinations; the
        // alternative to a full-screen updater is no update at all.
        playAnswers(UpdateAvailability.UPDATE_AVAILABLE, flexibleAllowed = false)

        check()

        assertEquals(AppUpdateType.IMMEDIATE, launchedType())
    }

    @Test
    fun `an interrupted immediate update is resumed as immediate`() {
        // The app was killed mid-download; leaving it half-applied is what makes
        // this the one case that has to reopen full-screen without asking.
        playAnswers(UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS)

        check()

        assertEquals(AppUpdateType.IMMEDIATE, launchedType())
    }

    @Test
    fun `no update available prompts nothing`() {
        playAnswers(UpdateAvailability.UPDATE_NOT_AVAILABLE)

        check()

        verify(exactly = 0) { manager.startUpdateFlowForResult(any(), launcher, any<AppUpdateOptions>()) }
    }

    @Test
    fun `an unknown availability prompts nothing`() {
        // Play has added values before; anything unrecognised must be quiet.
        playAnswers(UpdateAvailability.UNKNOWN)

        check()

        verify(exactly = 0) { manager.startUpdateFlowForResult(any(), launcher, any<AppUpdateOptions>()) }
    }

    @Test
    fun `an answer that arrives after the activity is gone prompts nothing`() {
        // CHURCH-PRESENTER-MOBILE-23: Play answered after a rotation had destroyed
        // the activity, whose launcher was unregistered with it, and launching it
        // threw. The activity that replaced it runs its own check.
        every { activity.lifecycle.currentState } returns Lifecycle.State.DESTROYED
        playAnswers(UpdateAvailability.UPDATE_AVAILABLE)

        check()

        verify(exactly = 0) { manager.startUpdateFlowForResult(any(), launcher, any<AppUpdateOptions>()) }
    }

    @Test
    fun `a launcher that is unregistered under the flow does not crash the app`() {
        // The same race, lost between the lifecycle check and the launch.
        every {
            manager.startUpdateFlowForResult(any(), launcher, any<AppUpdateOptions>())
        } throws IllegalStateException("Attempting to launch an unregistered ActivityResultLauncher")
        playAnswers(UpdateAvailability.UPDATE_AVAILABLE)

        check()

        verify { manager.startUpdateFlowForResult(any(), launcher, any<AppUpdateOptions>()) }
    }

    // ── When there is no Play Store to ask ───────────────────────────────

    @Test
    fun `a Play Store service that dies while answering is not reported as a crash`() {
        // CHURCH-PRESENTER-MOBILE-22: "AppUpdateService : Binder has died" — the
        // Play Store updating itself or killed for memory. Not this app's defect.
        mockkObject(CrashReporting)
        playFails(RuntimeException("update check failed", RemoteException("AppUpdateService : Binder has died.")))

        check()

        verify(exactly = 0) { CrashReporting.recordException(any()) }
    }

    @Test
    fun `a build with no Play Store is not reported as a crash`() {
        // Every sideloaded APK from the release workflow lands here.
        mockkObject(CrashReporting)
        playFails(installError(InstallErrorCode.ERROR_PLAY_STORE_NOT_FOUND))

        check()

        verify(exactly = 0) { CrashReporting.recordException(any()) }
    }

    @Test
    fun `an app the account does not own is not reported as a crash`() {
        // An emulator, or a device signed in as someone who never installed it.
        mockkObject(CrashReporting)
        playFails(installError(InstallErrorCode.ERROR_APP_NOT_OWNED))

        check()

        verify(exactly = 0) { CrashReporting.recordException(any()) }
    }

    @Test
    fun `a device state blocking install is not reported as a crash`() {
        // Low battery or low disk space refusing the background install —
        // CHURCH-PRESENTER-MOBILE-1K. The operator's phone, not our code.
        mockkObject(CrashReporting)
        playFails(installError(InstallErrorCode.ERROR_INSTALL_NOT_ALLOWED))

        check()

        verify(exactly = 0) { CrashReporting.recordException(any()) }
    }

    @Test
    fun `Play calling the query malformed is not reported as a crash`() {
        mockkObject(CrashReporting)
        playFails(installError(InstallErrorCode.ERROR_INVALID_REQUEST))

        check()

        verify(exactly = 0) { CrashReporting.recordException(any()) }
    }

    @Test
    fun `a Play Store that will not bind is not reported as a crash`() {
        mockkObject(CrashReporting)
        playFails(RuntimeException("Failed to bind to the service."))

        check()

        verify(exactly = 0) { CrashReporting.recordException(any()) }
    }

    // ── When the install itself didn't come from Play ────────────────────

    @Test
    fun `a sideloaded install never asks Play Core at all`() {
        // CHURCH-PRESENTER-MOBILE-1D/1J: Play Core binds to a Play Store service
        // on its own thread as soon as appUpdateInfo() is called, and that bind
        // can crash the app on a sideloaded APK or emulator before any Task
        // callback runs — before EXPECTED_NO_PLAY_ERRORS ever gets a chance to
        // see it. The only reliable fix is to never make the call.
        // The unit-test JVM reports SDK 0, so AppUpdate takes its pre-Android-11
        // branch and asks the deprecated call — which is the one to stub.
        @Suppress("DEPRECATION")
        every {
            activity.packageManager.getInstallerPackageName(activity.packageName)
        } returns null
        mockkStatic(AppUpdateManagerFactory::class)

        check()

        verify(exactly = 0) { AppUpdateManagerFactory.create(any()) }
    }

    @Test
    fun `any other install error is reported`() {
        // A genuine failure inside Play — worth seeing on the dashboard.
        mockkObject(CrashReporting)
        playFails(installError(InstallErrorCode.ERROR_INTERNAL_ERROR))

        check()

        verify { CrashReporting.recordException(any()) }
    }

    @Test
    fun `a failure that is not an install error at all is reported`() {
        mockkObject(CrashReporting)
        playFails(RuntimeException("something else went wrong"))

        check()

        verify { CrashReporting.recordException(any()) }
    }

    @Test
    fun `a failure never prompts for an update`() {
        playFails(installError(InstallErrorCode.ERROR_PLAY_STORE_NOT_FOUND))

        check()

        verify(exactly = 0) { manager.startUpdateFlowForResult(any(), launcher, any<AppUpdateOptions>()) }
    }

    private fun installError(code: Int): InstallException =
        mockk<InstallException>(relaxed = true) {
            every { errorCode } returns code
        }
}
