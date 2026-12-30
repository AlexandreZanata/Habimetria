import HabimetriaKit
import UIKit

// Keep a weak link from the Compose controller back to its status bar owner.
private final class WindowChrome: IosChrome {
    weak var owner: ContentView?

    func appearance(mode: String) {
        DispatchQueue.main.async { [weak self] in
            self?.owner?.overrideUserInterfaceStyle =
                mode == "system" ? .unspecified : (mode == "dark" ? .dark : .light)
        }
    }

    func status(lightIcons: Bool) {
        DispatchQueue.main.async { [weak self] in
            self?.owner?.lightIcons = lightIcons
        }
    }
}

final class ContentView: UIViewController {
    fileprivate var lightIcons = false {
        didSet {
            if oldValue != lightIcons { setNeedsStatusBarAppearanceUpdate() }
        }
    }
    override var preferredStatusBarStyle: UIStatusBarStyle { lightIcons ? .lightContent : .darkContent }

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = UIColor(named: "Marfim")
        overrideUserInterfaceStyle = .light
        openApp()
    }

    private func openApp() {
        guard let delegate = UIApplication.shared.delegate as? AppDelegate else { return }
        do {
            let chrome = WindowChrome()
            chrome.owner = self
            let child = try delegate.open().controller(chrome: chrome)
            addChild(child)
            // The shared shell applies safe areas, keyboard and rail insets once.
            child.view.frame = view.bounds
            child.view.autoresizingMask = [.flexibleWidth, .flexibleHeight]
            view.addSubview(child.view)
            child.didMove(toParent: self)
        } catch {
            let retry = UIButton(type: .system)
            retry.setTitle("Tentar novamente", for: .normal)
            retry.addAction(UIAction { [weak self, weak retry] _ in
                retry?.superview?.removeFromSuperview()
                self?.openApp()
            }, for: .touchUpInside)
            let message = UILabel()
            message.text = "Não foi possível abrir os dados neste dispositivo. Desbloqueie o aparelho e confira o espaço livre."
            message.font = .preferredFont(forTextStyle: .body)
            message.adjustsFontForContentSizeCategory = true
            message.numberOfLines = 0
            let stack = UIStackView(arrangedSubviews: [message, retry])
            stack.axis = .vertical
            stack.spacing = 16
            stack.translatesAutoresizingMaskIntoConstraints = false
            view.addSubview(stack)
            let guide = view.readableContentGuide
            NSLayoutConstraint.activate([
                stack.leadingAnchor.constraint(equalTo: guide.leadingAnchor),
                stack.trailingAnchor.constraint(equalTo: guide.trailingAnchor),
                stack.centerYAnchor.constraint(equalTo: guide.centerYAnchor),
                retry.heightAnchor.constraint(greaterThanOrEqualToConstant: 48)
            ])
        }
    }
}
