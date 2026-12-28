import XCTest

/// SP-02 en iOS contra `scripts/control-falso.js` (esquema «Control Local»): verificación en dos pasos,
/// primer acceso, cambio de contraseña y bloqueo con Face ID.
/// Para Face ID, antes: `xcrun simctl spawn booted notifyutil -s com.apple.BiometricKit.enrollmentChanged 1`
/// y `… notifyutil -p com.apple.BiometricKit.enrollmentChanged` (equipo con Face ID registrado), y mientras corre
/// mandar `… notifyutil -p com.apple.BiometricKit_Sim.pearl.match` (rostro reconocido) cada 2 s.
final class FlujoSeguridadUITests: XCTestCase {
    override func setUp() { continueAfterFailure = false }

    private func cerrarSesionSiHay(_ app: XCUIApplication) {
        if app.buttons["Desbloquear"].waitForExistence(timeout: 3) {
            app.buttons["Cerrar sesión"].tap()
        } else if app.tabBars.buttons["Perfil"].waitForExistence(timeout: 3) {
            app.tabBars.buttons["Perfil"].tap()
            app.buttons["Cerrar sesión"].tap()
            confirmarCierreDeSesion(app)
        }
    }

    private func escribir(_ app: XCUIApplication, _ campo: XCUIElement, _ texto: String) {
        XCTAssertTrue(campo.waitForExistence(timeout: 10))
        campo.tap()
        campo.typeText(texto)
    }

    private func login(_ app: XCUIApplication, _ correo: String, _ contrasena: String = "Secreta123") {
        escribir(app, app.textFields["Correo"], correo)
        escribir(app, app.secureTextFields["Contraseña"], contrasena)
        app.buttons["Entrar"].tap()
    }

    func testDosPasos() {
        let app = XCUIApplication()
        app.launch()
        cerrarSesionSiHay(app)
        login(app, "dos@demo.mx")
        XCTAssertTrue(app.staticTexts["Verificación en dos pasos"].waitForExistence(timeout: 10))
        attach("1-dos-pasos")
        escribir(app, app.textFields["Código"], "000000")
        app.buttons["Verificar"].tap()
        let error = app.staticTexts.matching(NSPredicate(format: "label CONTAINS 'no es correcto'")).firstMatch
        XCTAssertTrue(error.waitForExistence(timeout: 10))
        attach("2-codigo-incorrecto")
        let codigo = app.textFields["Código"]
        codigo.tap()
        codigo.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: 6) + "123456")
        if app.buttons["Verificar"].isHittable { app.buttons["Verificar"].tap() }
        XCTAssertTrue(app.tabBars.buttons["Hoy"].waitForExistence(timeout: 10))
        attach("3-dentro")
    }

    func testPrimerAccesoYCambioDeContrasena() {
        let app = XCUIApplication()
        app.launch()
        cerrarSesionSiHay(app)

        // Primer acceso: contraseña temporal → crear la propia
        login(app, "temporal@demo.mx", "Temporal1")
        XCTAssertTrue(app.staticTexts["Crea tu contraseña"].waitForExistence(timeout: 10))
        escribir(app, app.secureTextFields["Nueva contraseña"], "corta1")
        let regla = app.staticTexts["Usa al menos 8 caracteres."]
        XCTAssertTrue(regla.waitForExistence(timeout: 5))
        attach("4-primer-acceso-regla")
        let nueva = app.secureTextFields["Nueva contraseña"]
        nueva.tap()
        nueva.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: 6) + "Montana2026x")
        escribir(app, app.secureTextFields["Confirma la contraseña"], "Montana2026x")
        app.buttons["Guardar contraseña"].tap()
        XCTAssertTrue(app.tabBars.buttons["Perfil"].waitForExistence(timeout: 10))

        // Cambio desde Perfil, primero con la actual equivocada
        app.tabBars.buttons["Perfil"].tap()
        app.buttons["Cambiar contraseña"].tap()
        XCTAssertTrue(app.staticTexts["Cambiar contraseña"].waitForExistence(timeout: 10))
        escribir(app, app.secureTextFields["Contraseña actual"], "Equivocada1")
        escribir(app, app.secureTextFields["Nueva contraseña"], "Montana2027y")
        escribir(app, app.secureTextFields["Confirma la contraseña"], "Montana2027y")
        app.buttons["Guardar contraseña"].tap()
        let incorrecta = app.staticTexts["Tu contraseña actual no es correcta."]
        XCTAssertTrue(incorrecta.waitForExistence(timeout: 10))
        attach("5-actual-incorrecta")
        let actual = app.secureTextFields["Contraseña actual"]
        actual.tap()
        actual.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: 12) + "Secreta123")
        app.buttons["Guardar contraseña"].tap()
        XCTAssertTrue(app.tabBars.buttons["Perfil"].waitForExistence(timeout: 10))
        XCTAssertFalse(app.staticTexts["Cambiar contraseña"].exists && app.secureTextFields["Contraseña actual"].exists)
        // De vuelta en Perfil, el aviso de la web; se va al cambiar de pestaña.
        let aviso = app.staticTexts["Listo: tu contraseña cambió. Se cerraron tus sesiones en otros dispositivos."]
        XCTAssertTrue(aviso.waitForExistence(timeout: 10))
        attach("6-contrasena-cambiada")
        app.tabBars.buttons["Hoy"].tap()
        app.tabBars.buttons["Perfil"].tap()
        XCTAssertTrue(app.buttons["Cambiar contraseña"].waitForExistence(timeout: 5))
        XCTAssertFalse(aviso.exists)
    }

    func testBloqueoConFaceID() throws {
        let app = XCUIApplication()
        app.launch()
        cerrarSesionSiHay(app)
        login(app, "ana@demo.mx")
        XCTAssertTrue(app.tabBars.buttons["Perfil"].waitForExistence(timeout: 15))
        app.tabBars.buttons["Perfil"].tap()

        let interruptor = app.switches.matching(NSPredicate(format: "label CONTAINS 'Face ID'")).firstMatch
        XCTAssertTrue(interruptor.waitForExistence(timeout: 5), "El simulador debe tener Face ID registrado")
        interruptor.switches.firstMatch.tap()
        permitirFaceID()
        // Sin Face ID registrado iOS pide el código del equipo (comportamiento correcto de la app):
        // en ese caso no se puede seguir en el simulador.
        let sb = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        if sb.staticTexts.matching(NSPredicate(format: "label BEGINSWITH 'Ingresa el código' OR label BEGINSWITH 'Enter iPhone Passcode'")).firstMatch.waitForExistence(timeout: 3) {
            attach("7-pide-codigo")
            throw XCTSkip("El simulador no tiene Face ID registrado: iOS pidió el código del equipo. Probar en un iPhone real.")
        }
        // El rostro lo «reconoce» el host (notifyutil) mientras corre la prueba.
        expectation(for: NSPredicate(format: "value == '1'"), evaluatedWith: interruptor)
        waitForExpectations(timeout: 20)
        attach("7-face-id-activo")

        // A segundo plano y de regreso: pide desbloquear
        XCUIDevice.shared.press(.home)
        sleep(2)
        app.activate()
        let desbloquear = app.buttons["Desbloquear"]
        XCTAssertTrue(desbloquear.waitForExistence(timeout: 10))
        attach("8-bloqueada")
        if desbloquear.isHittable { desbloquear.tap() }
        XCTAssertTrue(app.tabBars.buttons["Perfil"].waitForExistence(timeout: 20))
        attach("9-desbloqueada")

        // Al cerrar sesión se apaga: quien entre después no queda bloqueado
        app.tabBars.buttons["Perfil"].tap()
        app.buttons["Cerrar sesión"].tap()
        confirmarCierreDeSesion(app)
        login(app, "ana@demo.mx")
        XCTAssertTrue(app.tabBars.buttons["Perfil"].waitForExistence(timeout: 15))
        app.tabBars.buttons["Perfil"].tap()
        XCTAssertEqual(interruptor.value as? String, "0")
    }

    /// La primera vez iOS pregunta si la app puede usar Face ID.
    private func permitirFaceID() {
        let sb = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        let ok = sb.buttons.matching(NSPredicate(format: "label IN {'OK', 'Aceptar', 'Permitir', 'Allow'}")).firstMatch
        if ok.waitForExistence(timeout: 4) { ok.tap() }
    }

    private func attach(_ nombre: String) {
        let a = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        a.name = nombre
        a.lifetime = .keepAlways
        add(a)
    }
}
