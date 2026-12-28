import ComposeApp
import SwiftUI
import UIKit

struct ComposeView: UIViewControllerRepresentable {
    func makeCoordinator() -> ExternalDisplayAccessory { ExternalDisplayAccessory() }

    func makeUIViewController(context: Context) -> UIViewController {
        let controller = MainViewControllerKt.mainViewController()
        context.coordinator.register(on: controller)
        return controller
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
    }
}

/**
 * Asks iOS for the TV's screen, over AirPlay or a cable.
 *
 * An app built with the iOS 27 SDK is no longer offered that screen by itself: without this the TV
 * only mirrors the phone, and Settings → Display waits for a screen that never comes. Before iOS 27
 * the system offers it through `AppDelegate.application(_:configurationForConnecting:options:)`.
 *
 * It is on only while standalone mode wants a screen, so in every other mode the TV keeps mirroring.
 */
@MainActor
final class ExternalDisplayAccessory {

    /// A `UISceneAccessoryRegistration`, untyped because a stored property cannot be limited to iOS 27.
    private var registration: AnyObject?

    func register(on controller: UIViewController) {
        guard #available(iOS 27.0, *) else { return }
        let configuration = UISceneConfiguration(name: nil, sessionRole: .windowExternalDisplayNonInteractive)
        configuration.delegateClass = ExternalDisplaySceneDelegate.self
        let registration = controller.registerSceneAccessory(
            .externalNonInteractive(sceneConfiguration: configuration)
        )
        self.registration = registration
        ExternalDisplayScenes.shared.observeWanted { wanted in
            debugLog("D/ExternalDisplay: accessory enabled=\(wanted.boolValue)")
            registration.isEnabled = wanted.boolValue
        }
    }
}
