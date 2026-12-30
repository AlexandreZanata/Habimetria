import HabimetriaKit
import Network
import UIKit

// Kotlin serializes queue changes and dispatches scheduler calls on main.
// No view controller is needed to continue a user-requested export.
@MainActor
final class DriveJobs: NSObject, @preconcurrency IosDriveScheduler {
    private let wakeups = DriveWakeups()
    private var worker: IosDriveJobs?
    private var monitor: NWPathMonitor?
    private var path: NWPath?
    private var wifiOnly: Bool?
    private var running = false
    private var retry: DispatchWorkItem?
    private var delay: TimeInterval = 30
    private var active: Bool { UIApplication.shared.applicationState == .active }

    // Called once before application launch finishes, even if opening the
    // local store fails. Losing a wakeup never removes the queue.
    func register() {
        wakeups.register(start: { [weak self] in self?.inspect() }, expired: { [weak self] in
            guard let self else { return }
            self.interrupt()
            self.wakeups.schedule(after: self.delay)
        })
        let events = NotificationCenter.default
        events.addObserver(self, selector: #selector(entered), name: UIApplication.didBecomeActiveNotification, object: nil)
        events.addObserver(self, selector: #selector(left), name: UIApplication.didEnterBackgroundNotification, object: nil)
    }

    func attach(worker: IosDriveJobs) {
        self.worker = worker
        if active || wakeups.processing { inspect() }
    }

    @objc private func entered() {
        wakeups.endExtension()
        if !running { inspect() }
    }

    @objc private func left() {
        dropTimer()
        if running {
            wakeups.extend { [weak self] in
                guard let self, !self.active, !self.wakeups.processing else { return }
                self.interrupt()
            }
        }
    }

    private func inspect() {
        // Opening the store already checked that the app's files are
        // accessible. Drive's Keychain item remains usable after relocking.
        guard let worker else {
            if wakeups.processing { deferRun() }
            return
        }
        worker.inspectQueue()
    }

    func inspected(success: Bool) {
        if !success { deferRun() }
        else if wifiOnly == nil { cancel() }
        else { startIfPossible() }
    }

    func request(wifiOnly: Bool) {
        interrupt()
        dropTimer()
        delay = 30
        self.wifiOnly = wifiOnly
        wakeups.schedule(after: delay)
        if monitor == nil {
            let current = NWPathMonitor()
            monitor = current
            current.pathUpdateHandler = { [weak self, weak current] path in
                DispatchQueue.main.async {
                    guard let self, let current, self.monitor === current else { return }
                    self.path = path
                    self.startIfPossible()
                }
            }
            current.start(queue: .main)
        }
        startIfPossible()
    }

    private func startIfPossible() {
        guard let path, let wifiOnly, let worker else { return }
        guard path.status == .satisfied && (!wifiOnly || (path.usesInterfaceType(.wifi) && !path.isExpensive)) else {
            interrupt()
            if wakeups.processing { deferRun() }
            return
        }
        guard !running, retry == nil, active || wakeups.processing else { return }
        running = true
        worker.startSending()
    }

    func finished(retry: Bool) {
        running = false
        if retry { deferRun() }
        else { cancel() }
    }

    func cancel() {
        interrupt()
        dropTimer()
        monitor?.cancel()
        monitor = nil
        path = nil
        wifiOnly = nil
        wakeups.cancel()
        wakeups.complete(success: true)
    }

    private func interrupt() {
        if running { worker?.stopSending() }
        running = false
        wakeups.endExtension()
    }

    private func deferRun() {
        interrupt()
        wakeups.schedule(after: delay)
        wakeups.complete(success: false)
        dropTimer()
        if active {
            let next = DispatchWorkItem { [weak self] in
                guard let self else { return }
                self.retry = nil
                if self.wifiOnly == nil { self.inspect() }
                else { self.startIfPossible() }
            }
            retry = next
            DispatchQueue.main.asyncAfter(deadline: .now() + delay, execute: next)
        }
        delay = min(5 * 60 * 60, delay * 2)
    }

    private func dropTimer() {
        retry?.cancel()
        retry = nil
    }
}
