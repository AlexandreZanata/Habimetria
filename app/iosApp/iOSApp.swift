import HabimetriaKit
import UIKit

@main
final class AppDelegate: UIResponder, UIApplicationDelegate {
    private let jobs = DriveJobs()
    private var host: IosAppHost?

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions options: [UIApplication.LaunchOptionsKey: Any]?
    ) -> Bool {
        if Bundle.main.object(forInfoDictionaryKey: "GIDClientID") != nil {
            jobs.register()
        }
        // A background launch can have no scene. A locked phone can deny
        // access to protected files until the next foreground attempt.
        do { _ = try open() } catch { return true }
        return true
    }

    func open() throws -> IosAppHost {
        if let host { return host }
        let opened = try IosAppHost(
            documents: SwiftDocuments(), camera: SwiftCamera(), files: SwiftFiles(), scheduler: jobs
        )
        host = opened
        return opened
    }
}

final class SceneDelegate: UIResponder, UIWindowSceneDelegate {
    var window: UIWindow?

    func scene(_ scene: UIScene, willConnectTo session: UISceneSession, options: UIScene.ConnectionOptions) {
        guard let screen = scene as? UIWindowScene else { return }
        let window = UIWindow(windowScene: screen)
        self.window = window
        window.rootViewController = ContentView()
        window.makeKeyAndVisible()
    }
}
