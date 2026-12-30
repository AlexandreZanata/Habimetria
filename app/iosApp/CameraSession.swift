import AVFoundation
import Foundation

// AVFoundation session setup, running and photo writes stay off the UI thread.
// Only the original JPEG reaches pending storage.
final class CameraSession: NSObject, AVCapturePhotoCaptureDelegate {
    let session = AVCaptureSession()
    private let output = AVCapturePhotoOutput()
    private let queue = DispatchQueue(label: "habimetria.camera")
    private var device: AVCaptureDevice?
    private var destination: URL?
    private var completion: ((Bool) -> Void)?

    func start(_ ready: @escaping (_ running: Bool, _ flash: Bool) -> Void) {
        queue.async {
            guard self.configure() else {
                DispatchQueue.main.async { ready(false, false) }
                return
            }
            self.session.startRunning()
            let running = self.session.isRunning
            let flash = self.output.supportedFlashModes.contains(.on)
            DispatchQueue.main.async { ready(running, flash) }
        }
    }

    private func configure() -> Bool {
        guard let camera = AVCaptureDevice.default(.builtInWideAngleCamera, for: .video, position: .back)
                ?? AVCaptureDevice.default(for: .video),
              let input = try? AVCaptureDeviceInput(device: camera) else { return false }
        session.beginConfiguration()
        defer { session.commitConfiguration() }
        guard session.canAddInput(input) else { return false }
        session.addInput(input)
        guard session.canAddOutput(output), session.canSetSessionPreset(.photo) else { return false }
        session.addOutput(output)
        session.sessionPreset = .photo
        device = camera
        return true
    }

    func stop() {
        queue.async {
            if self.session.isRunning { self.session.stopRunning() }
        }
    }

    func focus(at point: CGPoint) {
        queue.async {
            guard let camera = self.device, (try? camera.lockForConfiguration()) != nil else { return }
            defer { camera.unlockForConfiguration() }
            if camera.isFocusPointOfInterestSupported && camera.isFocusModeSupported(.autoFocus) {
                camera.focusPointOfInterest = point
                camera.focusMode = .autoFocus
            }
            if camera.isExposurePointOfInterestSupported && camera.isExposureModeSupported(.continuousAutoExposure) {
                camera.exposurePointOfInterest = point
                camera.exposureMode = .continuousAutoExposure
            }
        }
    }

    func capture(to url: URL, orientation: AVCaptureVideoOrientation, flash: Bool,
                 completion: @escaping (Bool) -> Void) {
        queue.async {
            guard let connection = self.output.connection(with: .video), connection.isActive,
                  self.session.isRunning, self.completion == nil else {
                DispatchQueue.main.async { completion(false) }
                return
            }
            if connection.isVideoOrientationSupported { connection.videoOrientation = orientation }
            let settings = AVCapturePhotoSettings()
            if flash && self.output.supportedFlashModes.contains(.on) { settings.flashMode = .on }
            self.destination = url
            self.completion = completion
            self.output.capturePhoto(with: settings, delegate: self)
        }
    }

    func photoOutput(_ output: AVCapturePhotoOutput, didFinishProcessingPhoto photo: AVCapturePhoto,
                     error: Error?) {
        let bytes = error == nil ? photo.fileDataRepresentation() : nil
        queue.async {
            guard let url = self.destination, let bytes, !bytes.isEmpty else {
                self.finish(false)
                return
            }
            do {
                try bytes.write(to: url, options: [.atomic, .completeFileProtectionUntilFirstUserAuthentication])
                self.finish(true)
            } catch {
                self.finish(false)
            }
        }
    }

    // A failed capture can skip didFinishProcessingPhoto entirely.
    func photoOutput(_ output: AVCapturePhotoOutput, didFinishCaptureFor resolvedSettings: AVCaptureResolvedPhotoSettings,
                     error: Error?) {
        queue.async { self.finish(false) }
    }

    private func finish(_ saved: Bool) {
        guard let complete = completion else { return }
        completion = nil
        destination = nil
        DispatchQueue.main.async { complete(saved) }
    }
}
