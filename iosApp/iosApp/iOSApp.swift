import ComposeApp
import FirebaseAnalytics
import FirebaseCore
import FirebaseCrashlytics
import FirebaseInAppMessaging
import FirebaseMessaging
import FirebaseRemoteConfig
import Sentry
import StoreKit
import SwiftUI
import UserNotifications

// MARK: - Constants

private enum AppConstants {
    static let bundleId           = "com.church.presenter.churchpresentermobile"
    static let appStoreLookupUrl  = "https://itunes.apple.com/lookup?bundleId=\(bundleId)"
    static let appOpenCountKey    = "app_open_count"
    static let fcmTokenKey        = "fcm_token"
    // Keep in sync with KEY_TELEMETRY_ENABLED in settings/…/model/AppSettings.kt (commonMain) —
    // read directly from UserDefaults here so Sentry can be gated before Kotlin runs.
    static let telemetryEnabledKey = "telemetry_enabled"
    // Keep in sync with SENTRY_DSN in util/SentryConfig.kt (commonMain).
    // Not a secret — see the comment there for why it's safe to embed.
    static let sentryDsn = "https://cb9ec0c479f83c5c143e7e9a2093cf8d@o4511050918723584.ingest.us.sentry.io/4511681144356864"
}

private enum AppUpdateStrings {
    static let alertTitle   = "Update Available"
    static let alertMessage = "Version %@ is available. Update now for the latest features and fixes."
    static let updateButton = "Update"
    static let laterButton  = "Later"
}

// MARK: - App entry point

@main
struct iOSApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) var appDelegate

    var body: some Scene {
        WindowGroup {
            ContentView()
                // Forward churchpresenter://connect?… URLs to the Kotlin deep-link handler.
                // Works for both cold starts and when the app is already running.
                .onOpenURL { url in
                    MainViewControllerKt.handleDeepLinkUrl(url: url.absoluteString)
                }
        }
    }
}

// MARK: - AppDelegate

class AppDelegate: NSObject, UIApplicationDelegate,
                   UNUserNotificationCenterDelegate,
                   MessagingDelegate {

    /// Google's list of Cast TVs opens on the delegate's window, and silently does not open without one. A
    /// scene-based app has none there, so it is handed the operator's own.
    var window: UIWindow? {
        get { UIApplication.shared.appScene?.keyWindow }
        set { _ = newValue }
    }

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        let telemetryEnabled = AppDelegate.isTelemetryEnabled

        // 0. Initialise Sentry first so it can catch crashes during the rest of startup too.
        //    Skipped entirely when the user has opted out.
        if telemetryEnabled {
            AppDelegate.startSentry()
        }

        // 1. Initialise Firebase (Analytics only — Crashlytics collection stays
        //    off below so its native crash handler never races Sentry's for
        //    the same mach exception port; that race is what crashed
        //    Crashlytics' own handler in CHURCH-PRESENTER-MOBILE-1P). Sentry
        //    is the sole crash reporter; `log`/`setCustomKey`/etc. calls below
        //    still reach Crashlytics but are inert no-ops with collection off.
        FirebaseApp.configure()
        Crashlytics.crashlytics().setCrashlyticsCollectionEnabled(false)
        FirebaseAnalytics.Analytics.setAnalyticsCollectionEnabled(telemetryEnabled)
        AppDelegate.setInAppMessagingEnabled(telemetryEnabled)

        // 1a. Bridge iOS Crashlytics to Kotlin
        IosCrashlyticsReporterBridge.shared.reporter = SwiftCrashlyticsReporter()

        // 1b. Bridge iOS Analytics to Kotlin
        IosAnalyticsBridge.shared.reporter = SwiftAnalyticsReporter()

        // 1c. Google Cast, before Kotlin lists the screens it can present on
        CastTvController.start()

        // 2. Track launches, and show the App Store review prompt once the
        //    operator has actually used the app (ReviewPrompt in Kotlin counts
        //    go-lives). No scene is connected yet at this point in the launch,
        //    so the request itself waits for the first didBecomeActive (see below).
        let defaults = UserDefaults.standard
        let openCount = defaults.integer(forKey: AppConstants.appOpenCountKey) + 1
        defaults.set(openCount, forKey: AppConstants.appOpenCountKey)
        // Not in a development build: iOS always shows the prompt there, but its
        // Submit does nothing, so it only gets in the way of testing.
        #if !DEBUG
        if ReviewPrompt.shared.consumeDue() {
            requestReviewWhenActive()
        }
        #endif

        // 3. Check App Store for a newer version (delayed to not block launch)
        DispatchQueue.main.asyncAfter(deadline: .now() + 2.0) { [weak self] in
            self?.checkForAppStoreUpdate()
        }

        // 4. Remote Config — set defaults and fetch
        let rc = RemoteConfig.remoteConfig()
        let rcSettings = RemoteConfigSettings()
        rcSettings.minimumFetchInterval = 3600
        rc.configSettings = rcSettings
        // Every key Kotlin reads (RemoteConfigKeys), with RemoteConfigDefaults' values. The keys
        // handed to Kotlin below are these, so a key added here can never be left out of them.
        let rcDefaults: [String: String] = [
            "maintenance_mode"            : "false",
            "min_app_version"             : "1",
            "announcement_banner"         : "",
            "feature_bible_enabled"       : "true",
            "feature_songs_enabled"       : "true",
            "feature_pictures_enabled"    : "true",
            "feature_presentation_enabled": "true",
            "feature_beta_link"           : "false",
            "feature_tv_signage"          : "false",
            "is_demo_mode"                : "false",
            // Where the calendar relay's client key is fetched; without it no phone can sync.
            // Empty: Kotlin then uses the build's own (RemoteConfigDefaults.RELAY_CONFIG_URL).
            "relay_config_url"            : "",
        ]
        try? rc.setDefaults(from: rcDefaults)
        rc.fetchAndActivate { status, error in
            if let error = error {
                debugLog("RemoteConfig fetchAndActivate error: \(error)")
            } else {
                debugLog("RemoteConfig activated: \(status != .error)")
            }
            // Push all fetched values to the Kotlin RemoteConfig bridge regardless
            // of whether the fetch succeeded — Firebase returns the last cached
            // (or default) values even on error, so Kotlin always gets something.
            // Dispatch to main thread so Kotlin Compose state updates safely.
            var values: [String: String] = [:]
            for key in rcDefaults.keys {
                values[key] = rc[key].stringValue
            }
            DispatchQueue.main.async {
                KotlinRemoteConfig.shared.applyValues(values: values)
            }
        }

        // 5. FCM delegate
        Messaging.messaging().delegate = self

        // 6. Request notification permission
        UNUserNotificationCenter.current().delegate = self
        UNUserNotificationCenter.current().requestAuthorization(
            options: [.alert, .badge, .sound]
        ) { granted, _ in
            debugLog("Notification permission granted: \(granted)")
        }
        application.registerForRemoteNotifications()

        return true
    }

    // MARK: - Telemetry

    /// Mirrors `AppSettings.isTelemetryEnabled` (`KEY_TELEMETRY_ENABLED`), read directly
    /// from `UserDefaults` so Sentry can be gated before any Kotlin code runs.
    static var isTelemetryEnabled: Bool {
        let defaults = UserDefaults.standard
        guard defaults.object(forKey: AppConstants.telemetryEnabledKey) != nil else { return true }
        return defaults.integer(forKey: AppConstants.telemetryEnabledKey) == 1
    }

    /// In-app messaging collects on its own, whatever Analytics is told: it sends the installation id to
    /// fetch campaigns, and reports the ones it shows. Off stops both that and the messages.
    static func setInAppMessagingEnabled(_ enabled: Bool) {
        let messaging = InAppMessaging.inAppMessaging()
        messaging.messageDisplaySuppressed = !enabled
        // Only on a change: Firebase remembers this, and setting it to what it already is while the
        // SDK is still starting can start its listeners twice.
        if messaging.automaticDataCollectionEnabled != enabled {
            messaging.automaticDataCollectionEnabled = enabled
        }
    }

    /// Starts the Sentry SDK. Extracted so it can be re-invoked from
    /// `SwiftCrashlyticsReporter.setEnabled(_:)` when the user re-enables telemetry
    /// after it was closed.
    static func startSentry() {
        SentrySDK.start { options in
            options.dsn = AppConstants.sentryDsn
            // Tracing/performance transactions consume a separate quota from error
            // events — off in production to avoid burning it on auto-instrumented
            // transactions we don't otherwise use.
            #if DEBUG
            options.environment = "development"
            options.tracesSampleRate = 1.0
            #else
            options.environment = "production"
            options.tracesSampleRate = 0.0
            #endif
            options.attachStacktrace = true
            // Don't auto-capture failed HTTP responses (defaults to on, catching all
            // 5xx). The companion server is a LAN device that routinely returns
            // 5xx/timeouts when starting or unreachable — expected noise. Our own
            // network layer already reports the failures worth seeing.
            options.enableCaptureFailedRequests = false
            options.releaseName = "\(AppConstants.bundleId)@\(Bundle.main.infoDictionary?["CFBundleShortVersionString"] ?? "unknown")"
        }
    }

    // MARK: - External display (AirPlay / wired)

    /// Claims the external-display scene so standalone mode can show its own
    /// output on a TV instead of a mirror. The app is scene-based, so a window
    /// only reaches the TV if it is created on this scene — see
    /// `IosExternalDisplaySink`. Until that window exists, iOS keeps mirroring.
    /// Every other role gets a plain configuration, which SwiftUI fills in.
    func application(
        _ application: UIApplication,
        configurationForConnecting connectingSceneSession: UISceneSession,
        options: UIScene.ConnectionOptions
    ) -> UISceneConfiguration {
        let config = UISceneConfiguration(name: nil, sessionRole: connectingSceneSession.role)
        debugLog("D/ExternalDisplay: scene requested — role=\(connectingSceneSession.role.rawValue)")
        if connectingSceneSession.role == .windowExternalDisplayNonInteractive {
            config.delegateClass = ExternalDisplaySceneDelegate.self
        }
        return config
    }

    // MARK: - Home-screen quick actions (long-press app icon)

    func application(
        _ application: UIApplication,
        performActionFor shortcutItem: UIApplicationShortcutItem,
        completionHandler: @escaping (Bool) -> Void
    ) {
        switch shortcutItem.type {
        case "com.church.presenter.churchpresentermobile.songs":
            MainViewControllerKt.navigateToTab(tab: "songs")
        case "com.church.presenter.churchpresentermobile.bible":
            MainViewControllerKt.navigateToTab(tab: "bible")
        default:
            break
        }
        completionHandler(true)
    }

    // Forward APNs device token to Firebase
    func application(        _ application: UIApplication,
        didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data
    ) {
        Messaging.messaging().apnsToken = deviceToken
    }

    // Handle APNs registration failure
    func application(
        _ application: UIApplication,
        didFailToRegisterForRemoteNotificationsWithError error: Error
    ) {
        debugLog("APNs registration failed: \(error.localizedDescription)")
    }

    // Handle silent / data-only push in background (content-available: 1)
    func application(
        _ application: UIApplication,
        didReceiveRemoteNotification userInfo: [AnyHashable: Any],
        fetchCompletionHandler completionHandler: @escaping (UIBackgroundFetchResult) -> Void
    ) {
        // Forward to Firebase Messaging so it can process the message internally
        // (e.g. update FCM token if needed).
        Messaging.messaging().appDidReceiveMessage(userInfo)
        // The calendar relay's silent nudge: something changed, fetch it.
        if let type = userInfo["type"] as? String, type == CalendarSyncTrigger.shared.MESSAGE_TYPE {
            CalendarSyncTrigger.shared.requested()
        }
        completionHandler(.newData)
    }

    // MARK: - App Store review prompt

    private var reviewObserver: NSObjectProtocol?

    /// `AppStore.requestReview(in:)` needs a foreground-active window scene, and
    /// none exists inside `didFinishLaunchingWithOptions` — so wait for the app
    /// to become active once, then ask. StoreKit rate-limits the sheet itself,
    /// so it is safe to call on every launch that hits a milestone.
    private func requestReviewWhenActive() {
        reviewObserver = NotificationCenter.default.addObserver(
            forName: UIApplication.didBecomeActiveNotification,
            object: nil,
            queue: .main
        ) { [weak self] _ in
            if let observer = self?.reviewObserver {
                NotificationCenter.default.removeObserver(observer)
                self?.reviewObserver = nil
            }
            Task { @MainActor in
                guard let scene = UIApplication.shared.appScene else { return }
                AppStore.requestReview(in: scene)
            }
        }
    }

    // MARK: - App Store update check

    private func checkForAppStoreUpdate() {
        guard let url = URL(string: AppConstants.appStoreLookupUrl) else { return }
        URLSession.shared.dataTask(with: url) { [weak self] data, _, _ in
            guard
                let data = data,
                let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
                let result = (json["results"] as? [[String: Any]])?.first,
                let storeVersion  = result["version"] as? String,
                let storeUrlStr   = result["trackViewUrl"] as? String,
                let currentVersion = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String,
                storeVersion.compare(currentVersion, options: .numeric) == .orderedDescending
            else { return }

            DispatchQueue.main.async {
                self?.showUpdateAlert(storeVersion: storeVersion, storeUrl: storeUrlStr)
            }
        }.resume()
    }

    private func showUpdateAlert(storeVersion: String, storeUrl: String) {
        guard
            let scene = UIApplication.shared.appScene,
            let rootVC = scene.windows.first?.rootViewController
        else { return }

        let message = String(format: AppUpdateStrings.alertMessage, storeVersion)
        let alert = UIAlertController(
            title:          AppUpdateStrings.alertTitle,
            message:        message,
            preferredStyle: .alert
        )
        alert.addAction(UIAlertAction(title: AppUpdateStrings.updateButton, style: .default) { _ in
            guard let url = URL(string: storeUrl) else { return }
            UIApplication.shared.open(url)
        })
        alert.addAction(UIAlertAction(title: AppUpdateStrings.laterButton, style: .cancel))
        rootVC.present(alert, animated: true)
    }

    // MARK: MessagingDelegate

    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        guard let token = fcmToken else { return }
        debugLog("FCM token refreshed")
        UserDefaults.standard.set(token, forKey: AppConstants.fcmTokenKey)
    }

    // MARK: UNUserNotificationCenterDelegate

    // Called when a notification arrives while the app is in the FOREGROUND.
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .sound, .badge])
    }

    // Called when the user TAPS on a notification (foreground or background).
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        let userInfo = response.notification.request.content.userInfo
        debugLog("Notification tapped")
        // Forward to Firebase so analytics / messaging can process it.
        Messaging.messaging().appDidReceiveMessage(userInfo)
        completionHandler()
    }
}

// MARK: - Scenes

extension UIApplication {
    /// The iPad's or iPhone's own window scene — never the external display.
    ///
    /// With a TV attached over AirPlay or a cable, the presenter output is a second
    /// active scene. "The first foreground scene" can be that one, which put the
    /// Update alert on the projector in front of the congregation. Anything shown
    /// to the operator must be presented here instead.
    var appScene: UIWindowScene? {
        connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .filter { $0.session.role == .windowApplication }
            .first { $0.activationState == .foregroundActive }
    }
}

// MARK: - Crashlytics bridge

/**
 * Delegate for the external-display scene (AirPlay or a wired adapter).
 * Hands the scene to Kotlin's `ExternalDisplayScenes`, where the standalone
 * output sink puts its window on it while presenting.
 */
final class ExternalDisplaySceneDelegate: NSObject, UIWindowSceneDelegate {

    func scene(
        _ scene: UIScene,
        willConnectTo session: UISceneSession,
        options connectionOptions: UIScene.ConnectionOptions
    ) {
        guard let windowScene = scene as? UIWindowScene else {
            debugLog("D/ExternalDisplay: willConnect — not a window scene")
            return
        }
        debugLog("D/ExternalDisplay: willConnect — \(windowScene.screen.bounds.size)")
        ExternalDisplayScenes.shared.connect(scene: windowScene)
    }

    func sceneDidDisconnect(_ scene: UIScene) {
        debugLog("D/ExternalDisplay: didDisconnect")
        guard let windowScene = scene as? UIWindowScene else { return }
        ExternalDisplayScenes.shared.disconnect(scene: windowScene)
    }
}

/**
 * Swift implementation of the Kotlin [IosCrashlyticsReporter] interface.
 * Registered from [AppDelegate.application(_:didFinishLaunchingWithOptions:)]
 * so that Kotlin's CrashReporting can forward non-fatal errors and logs to
 * the real Firebase Crashlytics SDK on iOS. Despite the name (kept to avoid
 * a wider Kotlin+Swift rename), this now also forwards every call to Sentry,
 * started separately above in didFinishLaunchingWithOptions.
 */
class SwiftCrashlyticsReporter: NSObject, IosCrashlyticsReporter {

    func log(message: String) {
        Crashlytics.crashlytics().log(message)
        let crumb = Breadcrumb(level: .info, category: "log")
        crumb.message = message
        SentrySDK.addBreadcrumb(crumb)
    }

    func recordError(message: String, type: String, stackTrace: String) {
        // Firebase Crashlytics on iOS records non-fatals as NSError.
        // We encode the Kotlin exception class and stack trace as user-info keys
        // so they appear in the Crashlytics dashboard alongside the error.
        let error = NSError(
            domain: "com.church.presenter.network",
            code: -1,
            userInfo: [
                NSLocalizedDescriptionKey       : message,
                "kotlin_exception_type"         : type,
                "kotlin_stack_trace"            : String(stackTrace.prefix(3_900)),
            ]
        )
        Crashlytics.crashlytics().record(error: error)
        SentrySDK.capture(error: error)
    }

    func setUserId(userId: String) {
        Crashlytics.crashlytics().setUserID(userId)
        let user = User()
        user.userId = userId
        SentrySDK.setUser(user)
    }

    func setCustomKey(key: String, value: String) {
        Crashlytics.crashlytics().setCustomValue(value, forKey: key)
        SentrySDK.configureScope { scope in
            scope.setTag(value: value, key: key)
        }
    }

    /// Toggles crash reporting per the user's privacy preference. Crashlytics
    /// collection stays off regardless (see the `didFinishLaunchingWithOptions`
    /// comment); Sentry doesn't have a native runtime flag, so it's closed when
    /// disabling and re-started (if not already running) when re-enabling.
    func setEnabled(enabled: Bool) {
        Crashlytics.crashlytics().setCrashlyticsCollectionEnabled(false)
        if enabled {
            if !SentrySDK.isEnabled {
                AppDelegate.startSentry()
            }
        } else {
            SentrySDK.close()
        }
    }
}

// MARK: - Analytics bridge

/**
 * Swift implementation of the Kotlin [IosAnalyticsReporter] interface.
 * Registered from [AppDelegate.application(_:didFinishLaunchingWithOptions:)]
 * so that Kotlin's Analytics can forward events to Firebase Analytics on iOS.
 */
class SwiftAnalyticsReporter: NSObject, IosAnalyticsReporter {
    func logEvent(name: String, params: [String: String]) {
        let analyticsParams: [String: Any] = params.reduce(into: [:]) { $0[$1.key] = $1.value }
        FirebaseAnalytics.Analytics.logEvent(name, parameters: analyticsParams.isEmpty ? nil : analyticsParams)
    }

    func logScreenView(screenName: String) {
        // Logs a screen_view event — populates Firebase "Pages and screens" with friendly names.
        FirebaseAnalytics.Analytics.logEvent(AnalyticsEventScreenView, parameters: [
            AnalyticsParameterScreenName:  screenName,
            AnalyticsParameterScreenClass: screenName,
        ])
    }

    func setEnabled(enabled: Bool) {
        FirebaseAnalytics.Analytics.setAnalyticsCollectionEnabled(enabled)
        AppDelegate.setInAppMessagingEnabled(enabled)
    }
}

