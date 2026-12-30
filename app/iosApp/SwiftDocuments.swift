import HabimetriaKit
import QuickLook
import UIKit

@MainActor
func foregroundPresenter() -> UIViewController? {
    let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
    var top = scenes.filter { $0.activationState == .foregroundActive || $0.activationState == .foregroundInactive }
        .flatMap(\.windows).first(where: \.isKeyWindow)?.rootViewController
    while let next = top?.presentedViewController { top = next }
    guard let top, top.viewIfLoaded?.window != nil, !top.isBeingDismissed else { return nil }
    return top
}

// Each handoff owns a unique, named copy. Quick Look and the share sheet
// never remove one another's files, even for two versions with the same name.
@MainActor
final class SwiftDocuments: NSObject, @preconcurrency PlatformDocuments,
                            QLPreviewControllerDataSource, @preconcurrency QLPreviewControllerDelegate {
    private let folder = FileManager.default.temporaryDirectory.appendingPathComponent("shared", isDirectory: true)
    private var previewed: URL?
    private var preparing = false

    override init() {
        super.init()
        // A previous process might have stopped with a sheet on screen.
        try? FileManager.default.removeItem(at: folder)
    }

    func share(path: String, mime: String, fileName: String) {
        guard !preparing else { return }
        preparing = true
        let directory = folder
        Task {
            let url = await Task.detached(priority: .userInitiated) {
                Self.namedCopy(of: path, as: fileName, in: directory)
            }.value
            // A large ZIP can finish while this scene is in the background.
            if UIApplication.shared.applicationState == .background {
                for await _ in NotificationCenter.default.notifications(named: UIApplication.didBecomeActiveNotification) {
                    break
                }
            }
            preparing = false
            guard let host = foregroundPresenter() else {
                if let url { Self.removeCopy(url) }
                return
            }
            guard let url else {
                let alert = UIAlertController(title: "Não foi possível compartilhar o arquivo.",
                                              message: "Confira o espaço livre e tente de novo.", preferredStyle: .alert)
                alert.addAction(UIAlertAction(title: "Fechar", style: .default))
                host.present(alert, animated: true)
                return
            }
            let sheet = UIActivityViewController(activityItems: [url], applicationActivities: nil)
            sheet.popoverPresentationController?.sourceView = host.view
            sheet.popoverPresentationController?.sourceRect =
                CGRect(x: host.view.bounds.midX, y: host.view.bounds.maxY - 1, width: 1, height: 1)
            sheet.completionWithItemsHandler = { _, _, _, _ in Self.removeCopy(url) }
            host.present(sheet, animated: true)
        }
    }

    func open(path: String, mime: String, fileName: String) -> Bool {
        guard previewed == nil, let host = foregroundPresenter(),
              let url = Self.namedCopy(of: path, as: fileName, in: folder) else { return false }
        guard QLPreviewController.canPreview(url as NSURL) else {
            Self.removeCopy(url)
            return false
        }
        previewed = url
        let preview = QLPreviewController()
        preview.dataSource = self
        preview.delegate = self
        host.present(preview, animated: true)
        return true
    }

    func numberOfPreviewItems(in controller: QLPreviewController) -> Int { previewed == nil ? 0 : 1 }

    func previewController(_ controller: QLPreviewController, previewItemAt index: Int) -> QLPreviewItem {
        previewed! as NSURL
    }

    func previewControllerDidDismiss(_ controller: QLPreviewController) {
        if let url = previewed { Self.removeCopy(url) }
        previewed = nil
    }

    nonisolated private static func namedCopy(of path: String, as fileName: String, in folder: URL) -> URL? {
        guard !fileName.isEmpty, !fileName.contains("/"), fileName != ".", fileName != ".." else { return nil }
        let parent = folder.appendingPathComponent(UUID().uuidString, isDirectory: true)
        let target = parent.appendingPathComponent(fileName)
        do {
            try FileManager.default.createDirectory(at: parent, withIntermediateDirectories: true)
            try FileManager.default.copyItem(at: URL(fileURLWithPath: path), to: target)
            return target
        } catch {
            removeCopy(target)
            return nil
        }
    }

    nonisolated private static func removeCopy(_ target: URL) {
        try? FileManager.default.removeItem(at: target.deletingLastPathComponent())
    }
}
