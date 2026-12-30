import BackgroundTasks
import UIKit

// One outstanding background request for all Reports. iOS decides when
// to grant time. A refusal leaves the durable queue available on launch.
@MainActor
final class DriveWakeups {
    private let identifier = (Bundle.main.bundleIdentifier ?? "") + ".drive-upload"
    private var task: BGTask?
    private var assertion = UIBackgroundTaskIdentifier.invalid
    private var registered = false

    var processing: Bool { task != nil }

    func register(start: @escaping () -> Void, expired: @escaping () -> Void) {
        registered = BGTaskScheduler.shared.register(forTaskWithIdentifier: identifier, using: .main) {
            [weak self] task in
            MainActor.assumeIsolated {
                guard let self, self.task == nil else {
                    task.setTaskCompleted(success: false)
                    return
                }
                self.task = task
                task.expirationHandler = { [weak self, weak task] in
                    DispatchQueue.main.async {
                        guard let self, let task, self.task === task else { return }
                        expired()
                        self.complete(success: false)
                    }
                }
                start()
            }
        }
        if !registered { NSLog("Drive background processing unavailable") }
    }

    func schedule(after seconds: TimeInterval) {
        guard registered else { return }
        let next = BGProcessingTaskRequest(identifier: identifier)
        next.requiresNetworkConnectivity = true
        next.earliestBeginDate = Date(timeIntervalSinceNow: seconds)
        do {
            try BGTaskScheduler.shared.submit(next)
        } catch {
            NSLog("Drive background request declined")
        }
    }

    func cancel() {
        BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: identifier)
    }

    // Give an upload started in the foreground a chance to finish. If
    // time expires, leave its request with the system for a later run.
    func extend(expired: @escaping () -> Void) {
        guard assertion == .invalid, !processing else { return }
        assertion = UIApplication.shared.beginBackgroundTask(withName: "Google Drive") { [weak self] in
            self?.endExtension()
            expired()
        }
        if assertion == .invalid { expired() }
    }

    func endExtension() {
        guard assertion != .invalid else { return }
        UIApplication.shared.endBackgroundTask(assertion)
        assertion = .invalid
    }

    func complete(success: Bool) {
        endExtension()
        task?.expirationHandler = nil
        task?.setTaskCompleted(success: success)
        task = nil
    }
}
