import AppKit

// Sample reading surfaces, allowing for color profiles, text and the
// persistent green header and footer. A blank launch screen must fail.
func check(_ file: URL, light: Bool) throws {
    let data = try Data(contentsOf: file)
    guard let image = NSBitmapImageRep(data: data) else { fatalError("Unreadable screenshot") }
    var samples = 0
    var green = 0
    var paper = 0
    for y in stride(from: 0, to: image.pixelsHigh, by: 16) {
        for x in stride(from: 0, to: image.pixelsWide, by: 16) {
            guard let color = image.colorAt(x: x, y: y)?.usingColorSpace(.sRGB) else { continue }
            samples += 1
            if color.greenComponent > 0.17 && color.greenComponent < 0.32 &&
                color.redComponent < 0.14 && color.blueComponent < 0.30 { green += 1 }
            if min(color.redComponent, color.greenComponent, color.blueComponent) > 0.82 { paper += 1 }
        }
    }
    print(file.lastPathComponent, "green", green, "light", paper, "of", samples)
    guard green * 20 > samples, (paper * 5 > samples) == light else {
        fatalError("Unexpected home screen appearance for \(file.lastPathComponent)")
    }
}

let frames = URL(fileURLWithPath: CommandLine.arguments[1])
for family in ["iPhone", "iPad"] {
    for mode in ["first", "system-dark", "system-light", "dark"] {
        try check(frames.appendingPathComponent("\(family)-\(mode).png"), light: mode == "first" || mode == "system-light")
    }
}
