import ComposeApp
import GoogleCast
import UIKit

/**
 * Google Cast for Kotlin's `CastTvSink`: opens the list of TVs, and passes slides to the one chosen.
 *
 * The TV opens the page registered under `CAST_APP_ID`, and each slide goes to it as a message, so nothing
 * of this screen is streamed.
 */
final class CastTvController: NSObject, CastTv {

    /// Kept for as long as the app runs: Google's library holds its listeners weakly.
    private static var shared: CastTvController?

    private let channelName = CastSinkKt.CAST_SLIDE_CHANNEL
    private var channel: SlideChannel?
    private var kotlin: CastTvs { CastTvs.shared }

    /// Starts Google's library. A build with no app ID has no casting, and never asks to look for TVs.
    static func start() {
        guard let appId = Bundle.main.object(forInfoDictionaryKey: "CAST_APP_ID") as? String, !appId.isEmpty else {
            return
        }
        let options = GCKCastOptions(discoveryCriteria: GCKDiscoveryCriteria(applicationID: appId))
        // Looking for TVs makes iOS ask about the local network: only once a TV is wanted, not at launch.
        options.disableDiscoveryAutostart = true
        options.stopReceiverApplicationWhenEndingSession = true
        GCKCastContext.setSharedInstanceWith(options)

        let controller = CastTvController()
        GCKCastContext.sharedInstance().sessionManager.add(controller)
        shared = controller
        CastTvs.shared.tv = controller
    }

    // MARK: CastTv

    func choose() {
        let context = GCKCastContext.sharedInstance()
        context.discoveryManager.startDiscovery()
        context.presentCastDialog()
    }

    func stop() {
        GCKCastContext.sharedInstance().sessionManager.endSessionAndStopCasting(true)
    }

    func send(message: String) {
        guard let channel = channel, channel.isConnected else {
            debugLog("E/CastTv: slide not sent, no TV")
            return
        }
        var error: GCKError?
        if !channel.sendTextMessage(message, error: &error) {
            debugLog("E/CastTv: slide not sent: \(error?.localizedDescription ?? "unknown")")
        }
    }

    // MARK: Session

    private func open(_ session: GCKCastSession) {
        if let old = channel { session.remove(old) }
        let name = session.device.friendlyName
        let channel = SlideChannel(namespace: channelName)
        channel.onConnect = { [weak self] in self?.kotlin.connected(name: name) }
        channel.onDisconnect = { [weak self, weak channel] in
            guard let self = self, self.channel === channel else { return }
            self.kotlin.waiting()
        }
        self.channel = channel
        session.add(channel)
        if channel.isConnected { kotlin.connected(name: name) }
    }
}

// MARK: - GCKSessionManagerListener

extension CastTvController: GCKSessionManagerListener {

    func sessionManager(_ sessionManager: GCKSessionManager, willStart session: GCKCastSession) {
        kotlin.connecting()
    }

    func sessionManager(_ sessionManager: GCKSessionManager, didStart session: GCKCastSession) {
        open(session)
    }

    func sessionManager(
        _ sessionManager: GCKSessionManager,
        didFailToStart session: GCKCastSession,
        withError error: Error
    ) {
        debugLog("E/CastTv: could not connect: \(error)")
        channel = nil
        kotlin.failed(reason: error.localizedDescription)
    }

    func sessionManager(
        _ sessionManager: GCKSessionManager,
        didSuspend session: GCKCastSession,
        with reason: GCKConnectionSuspendReason
    ) {
        kotlin.waiting()
    }

    func sessionManager(_ sessionManager: GCKSessionManager, didResumeCastSession session: GCKCastSession) {
        open(session)
    }

    func sessionManager(_ sessionManager: GCKSessionManager, didEnd session: GCKCastSession, withError error: Error?) {
        channel = nil
        if let error = error {
            debugLog("E/CastTv: disconnected: \(error)")
            kotlin.failed(reason: error.localizedDescription)
        } else {
            kotlin.ended()
        }
    }
}

/// The channel slides travel on. It opens a moment after the session does, once the TV's page is up.
private final class SlideChannel: GCKCastChannel {
    var onConnect: () -> Void = {}
    var onDisconnect: () -> Void = {}

    override func didConnect() { onConnect() }
    override func didDisconnect() { onDisconnect() }
}
