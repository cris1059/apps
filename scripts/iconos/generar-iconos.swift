// Genera los íconos de Control (B: fondo oscuro + anillo lima) y Academy (A: interior violeta) a partir del círculo oficial.
// Uso: swift scripts/iconos/generar-iconos.swift <ruta a sistemaavantcodev2/frontend/public/icon-512.png> <carpeta-salida>
// Luego copia: *-AppIcon-1024.png → Assets.xcassets/AppIcon.appiconset/AppIcon-1024.png; control-fondo/-frente-<dens>.png y academy-frente-<dens>.png → res/mipmap-<dens>/ic_launcher_background|foreground.png
import AppKit
let logoRep = NSBitmapImageRep(data: NSImage(contentsOf: URL(fileURLWithPath: CommandLine.arguments[1]))!.tiffRepresentation!)!
let out = CommandLine.arguments[2]
let espacio = CGColorSpace(name: CGColorSpace.sRGB)!
func col(_ h: UInt32) -> CGColor { CGColor(srgbRed: CGFloat((h>>16)&255)/255, green: CGFloat((h>>8)&255)/255, blue: CGFloat(h&255)/255, alpha: 1) }
func logo(gris: UInt32?) -> CGImage {
    let w = logoRep.pixelsWide, h = logoRep.pixelsHigh
    let ctx = CGContext(data: nil, width: w, height: h, bitsPerComponent: 8, bytesPerRow: w*4, space: espacio, bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
    ctx.draw(logoRep.cgImage!, in: CGRect(x: 0, y: 0, width: w, height: h))
    if let g = gris {
        let p = ctx.data!.bindMemory(to: UInt8.self, capacity: w*h*4)
        for i in 0..<(w*h) where p[i*4+3] >= 200 {
            let R = Int(p[i*4]), G = Int(p[i*4+1]), B = Int(p[i*4+2])
            if abs(R-G) < 12 && abs(G-B) < 12 && R >= 0x48 && R <= 0x9A {
                p[i*4] = UInt8((g>>16)&255); p[i*4+1] = UInt8((g>>8)&255); p[i*4+2] = UInt8(g&255)
            }
        }
    }
    return ctx.makeImage()!
}
let logoNormal = logo(gris: nil), logoVioleta = logo(gris: 0x6D3EF0)
enum Capa { case completo, fondo, frente }
/// Control B: fondo oscuro + anillo lima. `escala` es el diámetro del anillo respecto al lado.
func controlB(_ lado: Int, _ capa: Capa, anillo: CGFloat, _ nombre: String) {
    let opaco = capa != .frente
    let ctx = CGContext(data: nil, width: lado, height: lado, bitsPerComponent: 8, bytesPerRow: lado*4, space: espacio, bitmapInfo: (opaco ? CGImageAlphaInfo.noneSkipLast : CGImageAlphaInfo.premultipliedLast).rawValue)!
    let r = CGRect(x: 0, y: 0, width: lado, height: lado)
    if capa != .frente {
        let g = CGGradient(colorsSpace: espacio, colors: [col(0x2A2A2A), col(0x0D0D0D)] as CFArray, locations: [0, 1])!
        ctx.drawLinearGradient(g, start: CGPoint(x: 0, y: r.maxY), end: CGPoint(x: r.maxX, y: 0), options: [])
    }
    if capa != .fondo {
        let d = r.width*anillo, grosor = r.width*anillo*0.044
        ctx.setStrokeColor(col(0xD4FF3F)); ctx.setLineWidth(grosor)
        ctx.strokeEllipse(in: CGRect(x: r.midX-d/2, y: r.midY-d/2, width: d, height: d))
        let dl = d*0.85; ctx.interpolationQuality = .high
        ctx.draw(logoNormal, in: CGRect(x: r.midX-dl/2, y: r.midY-dl/2, width: dl, height: dl))
    }
    guardar(ctx, nombre)
}
/// Academy A: fondo blanco + interior violeta.
func academyA(_ lado: Int, opaco: Bool, escala: CGFloat, _ nombre: String) {
    let ctx = CGContext(data: nil, width: lado, height: lado, bitsPerComponent: 8, bytesPerRow: lado*4, space: espacio, bitmapInfo: (opaco ? CGImageAlphaInfo.noneSkipLast : CGImageAlphaInfo.premultipliedLast).rawValue)!
    if opaco { ctx.setFillColor(col(0xFFFFFF)); ctx.fill(CGRect(x: 0, y: 0, width: lado, height: lado)) }
    let d = CGFloat(lado)*escala; ctx.interpolationQuality = .high
    ctx.draw(logoVioleta, in: CGRect(x: (CGFloat(lado)-d)/2, y: (CGFloat(lado)-d)/2, width: d, height: d))
    guardar(ctx, nombre)
}
func guardar(_ ctx: CGContext, _ n: String) {
    try! NSBitmapImageRep(cgImage: ctx.makeImage()!).representation(using: .png, properties: [:])!.write(to: URL(fileURLWithPath: "\(out)/\(n)"))
}
controlB(1024, .completo, anillo: 0.80, "control-AppIcon-1024.png")
academyA(1024, opaco: true, escala: 0.80, "academy-AppIcon-1024.png")
for (dens, lado) in [("mdpi",108),("hdpi",162),("xhdpi",216),("xxhdpi",324),("xxxhdpi",432)] {
    controlB(lado, .fondo, anillo: 0.62, "control-fondo-\(dens).png")
    controlB(lado, .frente, anillo: 0.62, "control-frente-\(dens).png")
    academyA(lado, opaco: false, escala: 0.60, "academy-frente-\(dens).png")
}
print("ok")
