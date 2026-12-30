import AVFoundation
import HabimetriaKit
import UIKit

// CaptureController already persisted the destination before presenting.
// No location or photo library access is requested here.
@MainActor
final class SwiftCamera: NSObject, @preconcurrency IosCamera {
    func present(targetPath: String, reply: IosCameraReply) {
        DispatchQueue.main.async {
            guard AVCaptureDevice.default(for: .video) != nil else {
                reply.unavailable()
                return
            }
            switch AVCaptureDevice.authorizationStatus(for: .video) {
            case .notDetermined:
                AVCaptureDevice.requestAccess(for: .video) { allowed in
                    DispatchQueue.main.async {
                        if allowed { self.open(targetPath, reply) }
                        else { reply.denied() }
                    }
                }
            case .authorized:
                self.open(targetPath, reply)
            default:
                reply.denied()
            }
        }
    }

    private func open(_ path: String, _ reply: IosCameraReply) {
        guard let host = foregroundPresenter() else {
            reply.failed()
            return
        }
        let camera = CameraViewController(destination: URL(fileURLWithPath: path), reply: reply)
        camera.modalPresentationStyle = .fullScreen
        host.present(camera, animated: true)
    }
}
