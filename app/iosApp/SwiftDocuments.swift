import QuickLook
import UIKit
import shared

// Opens and shares finished files for the shared interface. Other apps
// receive a temporary copy named for people; the stored file never moves.
// Compiled on macOS only: the Linux build checks just the Kotlin side.
final class SwiftDocuments: NSObject, PlatformDocuments, QLPreviewControllerDataSource {
    private var previewed: URL?

    func share(path: String, mime: String, fileName: String) {
        guard let url = namedCopy(of: path, as: fileName), let host = topController() else { return }
        let sheet = UIActivityViewController(activityItems: [url], applicationActivities: nil)
        sheet.popoverPresentationController?.sourceView = host.view
        sheet.popoverPresentationController?.sourceRect =
            CGRect(x: host.view.bounds.midX, y: host.view.bounds.maxY - 1, width: 1, height: 1)
        host.present(sheet, animated: true)
    }

    func open(path: String, mime: String, fileName: String) -> Bool {
        guard let url = namedCopy(of: path, as: fileName), QLPreviewController.canPreview(url as NSURL),
              let host = topController() else { return false }
        previewed = url
        let preview = QLPreviewController()
        preview.dataSource = self
        host.present(preview, animated: true)
        return true
    }

    func numberOfPreviewItems(in controller: QLPreviewController) -> Int { previewed == nil ? 0 : 1 }

    func previewController(_ controller: QLPreviewController, previewItemAt index: Int) -> QLPreviewItem {
        previewed! as NSURL
    }

    private func namedCopy(of path: String, as fileName: String) -> URL? {
        let folder = FileManager.default.temporaryDirectory.appendingPathComponent("shared", isDirectory: true)
        let target = folder.appendingPathComponent(fileName)
        do {
            try? FileManager.default.removeItem(at: folder)
            try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
            try FileManager.default.copyItem(at: URL(fileURLWithPath: path), to: target)
            return target
        } catch {
            return nil
        }
    }

    private func topController() -> UIViewController? {
        let scenes = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
        var top = scenes.flatMap(\.windows).first(where: \.isKeyWindow)?.rootViewController
        while let next = top?.presentedViewController { top = next }
        return top
    }
}
