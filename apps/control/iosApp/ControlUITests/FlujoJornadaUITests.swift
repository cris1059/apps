import XCTest

/// Recorre login → aviso de ubicación → permiso → entrada contra `scripts/control-falso.js` (esquema «Control Local»).
/// Antes: `node scripts/control-falso.js`, `curl -X POST localhost:5200/api/falso/config -d '{"reiniciar":true,"acepto":false}'`
/// y `xcrun simctl location booted set 19.4326,-99.1332`.
final class FlujoJornadaUITests: XCTestCase {
    override func setUp() { continueAfterFailure = false }

    func testEntrarAceptarAvisoYMarcarEntrada() {
        let app = XCUIApplication()
        app.launch()

        // Si quedó una sesión de una corrida anterior, se cierra desde Perfil.
        if app.tabBars.buttons["Perfil"].waitForExistence(timeout: 5) {
            app.tabBars.buttons["Perfil"].tap()
            app.buttons["Cerrar sesión"].tap()
            confirmarCierreDeSesion(app)
        }

        let correo = app.textFields["Correo"]
        XCTAssertTrue(correo.waitForExistence(timeout: 15))
        correo.tap()
        correo.typeText("ana@demo.mx")
        let contrasena = app.secureTextFields["Contraseña"]
        contrasena.tap()
        contrasena.typeText("Secreta123")
        app.buttons["Entrar"].tap()

        // Hoy: aviso de ubicación
        let acepto = app.buttons["Entendido, acepto"]
        XCTAssertTrue(acepto.waitForExistence(timeout: 15))
        attach("1-aviso")
        acepto.tap()

        let entrada = app.buttons["Registrar entrada"]
        XCTAssertTrue(entrada.waitForExistence(timeout: 10))
        entrada.tap()

        // Permiso de ubicación del sistema
        let springboard = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        let permitir = springboard.buttons.matching(NSPredicate(format: "label CONTAINS[c] 'While Using' OR label CONTAINS[c] 'Al usar'")).firstMatch
        if permitir.waitForExistence(timeout: 8) {
            attach("2-permiso")
            permitir.tap()
        }

        let registrada = app.staticTexts.matching(NSPredicate(format: "label BEGINSWITH 'Entrada registrada'")).firstMatch
        XCTAssertTrue(registrada.waitForExistence(timeout: 20))
        XCTAssertTrue(app.buttons["Registrar salida"].exists)
        XCTAssertTrue(app.buttons["Iniciar descanso"].exists)
        attach("3-entrada")

        app.tabBars.buttons["Perfil"].tap()
        XCTAssertTrue(app.staticTexts["Ana Pérez"].waitForExistence(timeout: 5))
        attach("4-perfil")
    }

    private func attach(_ nombre: String) {
        let a = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        a.name = nombre
        a.lifetime = .keepAlways
        add(a)
    }
}
