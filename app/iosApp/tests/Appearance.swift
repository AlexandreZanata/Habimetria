import AppKit

// Sample reading surfaces, allowing for color profiles, text and the
// persistent green header and footer. A blank launch screen must fail.
func matches(_ file: URL, light: Bool) throws -> Bool {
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
    return green * 20 > samples && (paper * 5 > samples) == light
}

let file = URL(fileURLWithPath: CommandLine.arguments[1])
let expected = CommandLine.arguments[2]
precondition(expected == "light" || expected == "dark")
if try !matches(file, light: expected == "light") {
    exit(1)
}
