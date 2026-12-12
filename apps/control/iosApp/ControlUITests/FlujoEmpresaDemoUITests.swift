import XCTest
import CryptoKit

/// Contra el backend REAL en local con «Empresa Demo» (scripts/pruebas-locales). Se salta si no se pide:
/// `TEST_RUNNER_EMPRESA_DEMO=1 TEST_RUNNER_SECRETO_2FA=<de .secretos-2fa.json> xcodebuild … -only-testing:ControlUITests/FlujoEmpresaDemoUITests test`
final class FlujoEmpresaDemoUITests: XCTestCase {
    private let env = ProcessInfo.processInfo.environment

    override func setUpWithError() throws {
        continueAfterFailure = false
        try XCTSkipUnless(env["EMPRESA_DEMO"] == "1", "Solo con el entorno de pruebas locales (Empresa Demo).")
    }

    private func entrar(_ app: XCUIApplication, _ correo: String, _ contrasena: String = "Prueba2026x") {
        if app.tabBars.buttons["Perfil"].waitForExistence(timeout: 5) {
            app.tabBars.buttons["Perfil"].tap()
            app.buttons["Cerrar sesión"].tap()
        }
        let c = app.textFields["Correo"]
        XCTAssertTrue(c.waitForExistence(timeout: 15))
        c.tap()
        // La app recuerda el último correo: se borra antes de escribir.
        if let v = c.value as? String, !v.isEmpty, v != "Correo" {
            c.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: v.count))
        }
        c.typeText(correo)
        let s = app.secureTextFields["Contraseña"]
        s.tap()
        s.typeText(contrasena)
        app.buttons["Entrar"].tap()
        descartarGuardarContrasena(app)
    }

    /// iOS ofrece «¿Guardar contraseña?» al entrar (los campos declaran usuario y contraseña).
    /// Si aparece, tapa la pestaña que la prueba quiere tocar: se descarta.
    private func descartarGuardarContrasena(_ app: XCUIApplication) {
        let springboard = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        for fuente in [app, springboard] {
            let ahoraNo = fuente.buttons["Ahora no"]
            if ahoraNo.waitForExistence(timeout: 3) {
                ahoraNo.tap()
                return
            }
        }
    }

    func testEmpleadoConCorreccionAprobada() {
        let app = XCUIApplication()
        app.launch()
        entrar(app, "empleado1@ejemplo.mx")
        XCTAssertTrue(app.tabBars.buttons["Registros"].waitForExistence(timeout: 15))
        attach("demo-1-hoy")
        app.tabBars.buttons["Registros"].tap()
        XCTAssertTrue(app.staticTexts["Aprobada"].waitForExistence(timeout: 10))
        attach("demo-2-registros")
        app.tabBars.buttons["Avisos"].tap()
        XCTAssertTrue(app.buttons.matching(NSPredicate(format: "label CONTAINS 'Corrección aprobada'")).firstMatch.waitForExistence(timeout: 10))
        attach("demo-3-avisos")
    }

    /// C8: los marcajes rechazados de empleado1 se ven en Hoy y Registros con «Rechazado» y «Pedir corrección».
    func testMarcajesRechazados() {
        let app = XCUIApplication()
        app.launch()
        entrar(app, "empleado1@ejemplo.mx")
        XCTAssertTrue(app.tabBars.buttons["Registros"].waitForExistence(timeout: 15))
        attach("rechazados-1-hoy")
        let rechazadoHoy = app.staticTexts["Rechazado"].firstMatch
        for _ in 0..<4 where !rechazadoHoy.isHittable { app.swipeUp() }
        XCTAssertTrue(rechazadoHoy.waitForExistence(timeout: 5))
        attach("rechazados-2-hoy-abajo")
        app.tabBars.buttons["Registros"].tap()
        let rechazadoRegistros = app.staticTexts["Rechazado"].firstMatch
        for _ in 0..<12 where !rechazadoRegistros.isHittable { app.swipeUp() }
        XCTAssertTrue(rechazadoRegistros.isHittable)
        XCTAssertTrue(app.buttons.matching(NSPredicate(format: "label BEGINSWITH 'Pedir corrección de'")).firstMatch.exists)
        attach("rechazados-3-registros")
        app.tabBars.buttons["Perfil"].tap()
        XCTAssertTrue(app.buttons["Cerrar sesión"].waitForExistence(timeout: 5))
        attach("rechazados-4-perfil")
    }

    func testDosPasosConCodigoReal() throws {
        let secreto = try XCTUnwrap(env["SECRETO_2FA"], "Falta TEST_RUNNER_SECRETO_2FA")
        let app = XCUIApplication()
        app.launch()
        entrar(app, "empleado2@ejemplo.mx")
        let codigo = app.textFields["Código"]
        XCTAssertTrue(codigo.waitForExistence(timeout: 10))
        codigo.tap()
        codigo.typeText(totp(secreto))
        if app.buttons["Verificar"].isHittable { app.buttons["Verificar"].tap() }
        XCTAssertTrue(app.tabBars.buttons["Hoy"].waitForExistence(timeout: 15))
        attach("demo-4-dos-pasos")
    }

    /// Modo kiosco con un código real (`node scripts/pruebas-locales/nuevo-kiosco.js`):
    /// activar, número 105 + PIN 2580 (Administrador Demo), marcar y salir del modo kiosco.
    func testModoKiosco() throws {
        let codigo = try XCTUnwrap(env["CODIGO_KIOSCO"], "Falta TEST_RUNNER_CODIGO_KIOSCO")
        let app = XCUIApplication()
        app.launch()
        if app.tabBars.buttons["Perfil"].waitForExistence(timeout: 5) {
            app.tabBars.buttons["Perfil"].tap()
            app.buttons["Cerrar sesión"].tap()
        }
        // Si una corrida anterior dejó el kiosco activo, se usa ese.
        let usar = app.buttons["Usar este equipo como kiosco"]
        if usar.waitForExistence(timeout: 10) {
            usar.tap()
            let campo = app.textFields["Código de activación"]
            XCTAssertTrue(campo.waitForExistence(timeout: 5))
            campo.tap()
            campo.typeText(codigo.lowercased())
            app.buttons["Activar"].tap()
        }

        XCTAssertTrue(app.staticTexts["Tu número de empleado"].waitForExistence(timeout: 15))
        XCTAssertTrue(app.images["Código QR temporal para marcar desde el celular"].waitForExistence(timeout: 10))
        attach("kiosco-1-inicio")
        for d in "105" { app.buttons[String(d)].tap() }
        app.buttons["Continuar"].tap()
        for d in "2580" { app.buttons[String(d)].tap() }
        app.buttons["Entrar"].tap()
        XCTAssertTrue(app.staticTexts["Hola, Administrador."].waitForExistence(timeout: 10))
        attach("kiosco-2-elegir")
        // Lo que siga en su jornada de hoy (entrada, descanso o salida).
        let opcion = app.buttons.matching(NSPredicate(format: "label IN {'Registrar entrada', 'Iniciar descanso', 'Terminar descanso', 'Registrar salida'}")).firstMatch
        XCTAssertTrue(opcion.waitForExistence(timeout: 5))
        opcion.tap()
        XCTAssertTrue(app.staticTexts.matching(NSPredicate(format: "label CONTAINS 'registrad'")).firstMatch.waitForExistence(timeout: 10))
        attach("kiosco-3-listo")
        // 5 s después vuelve al inicio para la siguiente persona.
        XCTAssertTrue(app.staticTexts["Tu número de empleado"].waitForExistence(timeout: 10))

        app.staticTexts["AvantCode Control"].press(forDuration: 1.5)
        app.alerts.buttons["Salir del modo kiosco"].tap()
        XCTAssertTrue(app.buttons["Usar este equipo como kiosco"].waitForExistence(timeout: 10))
    }

    /// TOTP (RFC 6238, SHA-1, 6 dígitos, 30 s), como una app autenticadora.
    private func totp(_ secreto: String) -> String {
        let alfabeto = Array("ABCDEFGHIJKLMNOPQRSTUVWXYZ234567")
        var bits = 0, valor = 0
        var bytes = [UInt8]()
        for c in secreto.uppercased() {
            guard let i = alfabeto.firstIndex(of: c) else { continue }
            valor = (valor << 5) | i
            bits += 5
            if bits >= 8 { bytes.append(UInt8((valor >> (bits - 8)) & 255)); bits -= 8 }
        }
        var contador = UInt64(Date().timeIntervalSince1970 / 30).bigEndian
        let mensaje = Data(bytes: &contador, count: 8)
        let h = Array(HMAC<Insecure.SHA1>.authenticationCode(for: mensaje, using: SymmetricKey(data: bytes)))
        let o = Int(h[h.count - 1] & 15)
        let n = (UInt32(h[o] & 0x7f) << 24 | UInt32(h[o + 1]) << 16 | UInt32(h[o + 2]) << 8 | UInt32(h[o + 3])) % 1_000_000
        return String(format: "%06d", n)
    }

    private func attach(_ nombre: String) {
        let a = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        a.name = nombre
        a.lifetime = .keepAlways
        add(a)
    }
}
