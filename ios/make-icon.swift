import AppKit
import Foundation

// Generates the GOBLE app icon (exact BrandMark geometry) at build time:
// dark #1C1B19 background, 285 degree arc in #ECEAE3 with 16% stroke,
// horizontal accent bar #E8762D from center to the right edge.
// Usage: swift make-icon.swift [output-directory]

let size: CGFloat = 1024
let outputDir = CommandLine.arguments.count > 1
    ? CommandLine.arguments[1]
    : "GOBLE/Assets.xcassets/AppIcon.appiconset"

let rep = NSBitmapImageRep(
    bitmapDataPlanes: nil,
    pixelsWide: Int(size), pixelsHigh: Int(size),
    bitsPerSample: 8, samplesPerPixel: 4, hasAlpha: true, isPlanar: false,
    colorSpaceName: .deviceRGB, bytesPerRow: 0, bitsPerPixel: 0)!

NSGraphicsContext.saveGraphicsState()
NSGraphicsContext.current = NSGraphicsContext(bitmapImageRep: rep)

NSColor(red: 0x1C / 255, green: 0x1B / 255, blue: 0x19 / 255, alpha: 1).setFill()
NSRect(x: 0, y: 0, width: size, height: size).fill()

let arc = NSBezierPath()
arc.lineWidth = size * 0.16
arc.lineCapStyle = .butt
arc.appendArc(withCenter: NSPoint(x: size / 2, y: size / 2),
              radius: size * 0.388,
              startAngle: 33, endAngle: 318, clockwise: false)
NSColor(red: 0xEC / 255, green: 0xEA / 255, blue: 0xE3 / 255, alpha: 1).setStroke()
arc.stroke()

NSColor(red: 0xE8 / 255, green: 0x76 / 255, blue: 0x2D / 255, alpha: 1).setFill()
NSRect(x: size / 2, y: size / 2 - size * 0.08,
       width: size * 0.388, height: size * 0.16).fill()

NSGraphicsContext.restoreGraphicsState()

let fm = FileManager.default
try fm.createDirectory(atPath: outputDir, withIntermediateDirectories: true)
let png = rep.representation(using: .png, properties: [:])!
try png.write(to: URL(fileURLWithPath: outputDir + "/Icon-1024.png"))

let contents = """
{
  "images" : [
    {
      "filename" : "Icon-1024.png",
      "idiom" : "universal",
      "platform" : "ios",
      "size" : "1024x1024"
    }
  ],
  "info" : {
    "author" : "xcode",
    "version" : 1
  }
}
"""
try contents.write(toFile: outputDir + "/Contents.json", atomically: true, encoding: .utf8)
print("Icon written to \(outputDir)/Icon-1024.png")
