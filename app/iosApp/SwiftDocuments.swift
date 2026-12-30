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
    private var preparation: UIAlertController?
    private var conflictingRequests = false

    override init() {
        super.init()
        // A previous process might have stopped with a sheet on screen.
        try? FileManager.default.removeItem(at: folder)
    }

    func share(path: String, mime: String, fileName: String) {
        // The modal blocks other taps. If two already queued requests arrive
        // together, never guess which document the user meant to send.
        if let preparation {
            conflictingRequests = true
            preparation.title = "Escolha um arquivo por vez"
            preparation.message = "Nenhum arquivo foi compartilhado. Toque em Cancelar e escolha o arquivo novamente."
            return
        }
        let progress = UIAlertController(title: "Preparando para compartilhar…", message: fileName, preferredStyle: .alert)
        preparation = progress
        conflictingRequests = false
        progress.addAction(UIAlertAction(title: "Cancelar", style: .cancel) { [weak self, weak progress] _ in
            if self?.preparation === progress { self?.preparation = nil }
        })
        let directory = folder
        Task {
            await waitForForeground()
            guard let host = foregroundPresenter() else {
                preparation = nil
                return
            }
            host.present(progress, animated: false)
            guard !conflictingRequests else { return }
            let url = await Task.detached(priority: .userInitiated) {
                Self.namedCopy(of: path, as: fileName, in: directory)
            }.value
            await waitForForeground()
            guard preparation === progress, !conflictingRequests else {
                if let url { Self.removeCopy(url) }
                return
            }
            progress.dismiss(animated: false) {
                // Keep ownership until UIKit finishes the transition.
                guard self.preparation === progress, !self.conflictingRequests else {
                    if let url { Self.removeCopy(url) }
                    if self.preparation === progress { host.present(progress, animated: false) }
                    return
                }
                self.preparation = nil
                self.presentShare(url, from: host)
            }
        }
    }

    // Either the original export or its named copy may finish in the background.
    private func waitForForeground() async {
        guard UIApplication.shared.applicationState != .active else { return }
        for await _ in NotificationCenter.default.notifications(named: UIApplication.didBecomeActiveNotification) {
            return
        }
    }

    private func presentShare(_ url: URL?, from host: UIViewController) {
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

    func open(path: String, mime: String, fileName: String) -> Bool {
        guard preparation == nil, previewed == nil, let host = foregroundPresenter(),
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
