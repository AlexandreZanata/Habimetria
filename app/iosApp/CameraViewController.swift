import AVFoundation
import HabimetriaKit
import UIKit

final class CameraViewController: UIViewController {
    private let camera = CameraSession()
    private let destination: URL
    private var reply: IosCameraReply?
    private let preview = UIView()
    private lazy var video = AVCaptureVideoPreviewLayer(session: camera.session)
    private let shutter = UIButton(type: .system)
    private let cancel = UIButton(type: .system)
    private let flash = UIButton(type: .system)
    private let spinner = UIActivityIndicatorView(style: .large)
    private var firing = false
    private var started = false

    override var preferredStatusBarStyle: UIStatusBarStyle { .lightContent }

    init(destination: URL, reply: IosCameraReply) {
        self.destination = destination
        self.reply = reply
        super.init(nibName: nil, bundle: nil)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) { fatalError("CameraViewController requires a destination") }

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .black
        view.tintColor = .white
        video.videoGravity = .resizeAspect
        preview.layer.addSublayer(video)
        preview.addGestureRecognizer(UITapGestureRecognizer(target: self, action: #selector(focus(_:))))
        shutter.accessibilityLabel = "Fotografar"
        shutter.addTarget(self, action: #selector(takePhoto), for: .touchUpInside)
        shutter.layer.borderWidth = 3
        shutter.layer.borderColor = UIColor.white.cgColor
        shutter.layer.cornerRadius = 35
        shutter.backgroundColor = .white
        shutter.isEnabled = false
        shutter.alpha = 0.4
        cancel.setTitle("Cancelar", for: .normal)
        cancel.titleLabel?.font = .preferredFont(forTextStyle: .body)
        cancel.addTarget(self, action: #selector(cancelCapture), for: .touchUpInside)
        flash.accessibilityLabel = "Flash"
        flash.addTarget(self, action: #selector(toggleFlash), for: .touchUpInside)
        flash.isHidden = true
        updateFlash()
        spinner.color = .white
        spinner.startAnimating()
        for item in [preview, shutter, cancel, flash, spinner] {
            item.translatesAutoresizingMaskIntoConstraints = false
            view.addSubview(item)
        }
        let area = view.safeAreaLayoutGuide
        NSLayoutConstraint.activate([
            preview.topAnchor.constraint(equalTo: area.topAnchor),
            preview.bottomAnchor.constraint(equalTo: shutter.topAnchor, constant: -12),
            preview.leadingAnchor.constraint(equalTo: area.leadingAnchor),
            preview.trailingAnchor.constraint(equalTo: area.trailingAnchor),
            spinner.centerXAnchor.constraint(equalTo: preview.centerXAnchor),
            spinner.centerYAnchor.constraint(equalTo: preview.centerYAnchor),
            shutter.centerXAnchor.constraint(equalTo: area.centerXAnchor),
            shutter.bottomAnchor.constraint(equalTo: area.bottomAnchor, constant: -16),
            shutter.widthAnchor.constraint(equalToConstant: 70),
            shutter.heightAnchor.constraint(equalToConstant: 70),
            cancel.centerYAnchor.constraint(equalTo: shutter.centerYAnchor),
            cancel.leadingAnchor.constraint(equalTo: area.leadingAnchor, constant: 16),
            cancel.trailingAnchor.constraint(lessThanOrEqualTo: shutter.leadingAnchor, constant: -8),
            cancel.heightAnchor.constraint(greaterThanOrEqualToConstant: 48),
            flash.centerYAnchor.constraint(equalTo: shutter.centerYAnchor),
            flash.trailingAnchor.constraint(equalTo: area.trailingAnchor, constant: -16),
            flash.widthAnchor.constraint(equalToConstant: 48),
            flash.heightAnchor.constraint(equalToConstant: 48)
        ])
    }

    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated)
        guard !started else { return }
        started = true
        camera.start { [weak self] ready, hasFlash in
            guard let self, self.reply != nil else { return }
            guard ready else { return self.close { $0.failed() } }
            self.spinner.stopAnimating()
            self.shutter.isEnabled = true
            self.shutter.alpha = 1
            self.flash.isHidden = !hasFlash
            self.updateOrientation()
        }
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        video.frame = preview.bounds
        updateOrientation()
    }

    private var orientation: AVCaptureVideoOrientation {
        switch view.window?.windowScene?.interfaceOrientation {
        case .landscapeRight: return .landscapeRight
        case .landscapeLeft: return .landscapeLeft
        case .portraitUpsideDown: return .portraitUpsideDown
        default: return .portrait
        }
    }

    private func updateOrientation() {
        if let connection = video.connection, connection.isVideoOrientationSupported {
            connection.videoOrientation = orientation
        }
    }

    @objc private func focus(_ tap: UITapGestureRecognizer) {
        guard !firing else { return }
        camera.focus(at: video.captureDevicePointConverted(fromLayerPoint: tap.location(in: preview)))
    }

    @objc private func toggleFlash() {
        flash.isSelected.toggle()
        updateFlash()
    }

    private func updateFlash() {
        let icon = flash.isSelected ? "bolt.fill" : "bolt.slash"
        flash.setImage(UIImage(systemName: icon), for: .normal)
        flash.accessibilityValue = flash.isSelected ? "Ligado" : "Desligado"
    }

    @objc private func cancelCapture() {
        if !firing { close { $0.cancelled() } }
    }

    @objc private func takePhoto() {
        guard !firing, reply != nil else { return }
        firing = true
        spinner.startAnimating()
        for button in [cancel, shutter, flash] { button.isEnabled = false }
        camera.capture(to: destination, orientation: orientation, flash: flash.isSelected) { [weak self] saved in
            self?.close { reply in
                if saved { reply.saved() } else { reply.failed() }
            }
        }
    }

    private func close(_ finish: @escaping (IosCameraReply) -> Void) {
        guard let response = reply else { return }
        reply = nil
        camera.stop()
        dismiss(animated: true) { finish(response) }
    }
}
