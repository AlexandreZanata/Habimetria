import HabimetriaKit
import PhotosUI
import UniformTypeIdentifiers
import UIKit

// The Photos picker is for Property covers. Evidence always comes from
// the camera. Files handles PDFs, packages and A1 certificates.
@MainActor
final class SwiftFiles: NSObject, @preconcurrency IosFileSource, UIDocumentPickerDelegate,
                        PHPickerViewControllerDelegate, UIAdaptivePresentationControllerDelegate {
    private struct Request {
        let target: URL
        let limit: Int64
        let reply: IosPickerReply
    }

    private var active: Request?

    func pick(mime: String, maxBytes: Int64, targetPath: String, reply: IosPickerReply) {
        DispatchQueue.main.async {
            guard self.active == nil, let host = foregroundPresenter() else {
                reply.failed()
                return
            }
            self.active = Request(target: URL(fileURLWithPath: targetPath), limit: maxBytes, reply: reply)
            let picker: UIViewController
            if mime == "image/*" {
                var config = PHPickerConfiguration()
                config.filter = .images
                config.selectionLimit = 1
                let photos = PHPickerViewController(configuration: config)
                photos.delegate = self
                picker = photos
            } else {
                let type: UTType
                switch mime {
                case "application/zip": type = .zip
                case "application/pdf": type = .pdf
                default: type = .data
                }
                let files = UIDocumentPickerViewController(forOpeningContentTypes: [type], asCopy: false)
                files.allowsMultipleSelection = false
                files.delegate = self
                picker = files
            }
            picker.presentationController?.delegate = self
            host.present(picker, animated: true)
        }
    }

    func presentationControllerDidDismiss(_ presentationController: UIPresentationController) { cancelled() }
    func documentPickerWasCancelled(_ controller: UIDocumentPickerViewController) { cancelled() }

    private func cancelled() {
        let pending = active
        active = nil
        pending?.reply.cancelled()
    }

    func picker(_ picker: PHPickerViewController, didFinishPicking results: [PHPickerResult]) {
        picker.dismiss(animated: true)
        guard let request = active else { return }
        active = nil
        guard let photo = results.first?.itemProvider else { return request.reply.cancelled() }
        photo.loadFileRepresentation(forTypeIdentifier: UTType.image.identifier) { url, error in
            guard let url, error == nil else {
                DispatchQueue.main.async { request.reply.failed() }
                return
            }
            // The provider deletes its URL as soon as this closure returns.
            Self.copy(url, request)
        }
    }

    func documentPicker(_ controller: UIDocumentPickerViewController, didPickDocumentsAt urls: [URL]) {
        guard let request = active else { return }
        active = nil
        guard let url = urls.first else { return request.reply.cancelled() }
        DispatchQueue.global(qos: .userInitiated).async {
            let scoped = url.startAccessingSecurityScopedResource()
            defer { if scoped { url.stopAccessingSecurityScopedResource() } }
            var error: NSError?
            var handled = false
            NSFileCoordinator(filePresenter: nil).coordinate(readingItemAt: url, options: [], error: &error) { file in
                handled = true
                Self.copy(file, request)
            }
            if !handled { DispatchQueue.main.async { request.reply.failed() } }
        }
    }

    nonisolated private static func copy(_ source: URL, _ request: Request) {
        do {
            let info = try source.resourceValues(forKeys: [.isRegularFileKey, .fileSizeKey])
            guard info.isRegularFile == true else { throw CocoaError(.fileReadUnknown) }
            if let size = info.fileSize, Int64(size) > request.limit {
                DispatchQueue.main.async { request.reply.tooLarge() }
                return
            }
            let input = try FileHandle(forReadingFrom: source)
            defer { try? input.close() }
            try Data().write(to: request.target, options: [.withoutOverwriting, .completeFileProtection])
            let output = try FileHandle(forWritingTo: request.target)
            defer { try? output.close() }
            var size: Int64 = 0
            while let bytes = try input.read(upToCount: 65_536), !bytes.isEmpty {
                size += Int64(bytes.count)
                guard size <= request.limit else {
                    DispatchQueue.main.async { request.reply.tooLarge() }
                    return
                }
                try output.write(contentsOf: bytes)
            }
            try output.synchronize()
            let empty = size == 0
            DispatchQueue.main.async {
                if empty { request.reply.empty() }
                else { request.reply.picked(name: source.lastPathComponent) }
            }
        } catch {
            DispatchQueue.main.async { request.reply.failed() }
        }
    }
}
