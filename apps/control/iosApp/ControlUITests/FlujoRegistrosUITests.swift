import XCTest

/// SP-04 contra `scripts/control-falso.js` (esquema «Control Local»): Registros → corregir un marcaje →
/// Avisos (insignia, abrir uno lleva a Registros) → preferencias (administrador) → PIN del kiosco.
/// Antes: `node scripts/control-falso.js` recién iniciado (historial y avisos de ejemplo).
final class FlujoRegistrosUITests: XCTestCase {
    override func setUp() { continueAfterFailure = false }

    private func entrar(_ app: XCUIApplication, correo: String) {
        if app.tabBars.buttons["Perfil"].waitForExistence(timeout: 5) {
            app.tabBars.buttons["Perfil"].tap()
            app.buttons["Cerrar sesión"].tap()
            confirmarCierreDeSesion(app)
        }
        let c = app.textFields["Correo"]
        XCTAssertTrue(c.waitForExistence(timeout: 15))
        enfocarYEscribir(c, correo)
        let s = app.secureTextFields["Contraseña"]
        enfocarYEscribir(s, "Secreta123")
        app.buttons["Entrar"].tap()
        XCTAssertTrue(app.tabBars.buttons["Registros"].waitForExistence(timeout: 15))
        descartarGuardarContrasena(app)
    }

    func testRegistrosCorreccionYAvisos() {
        let app = XCUIApplication()
        app.launch()
        entrar(app, correo: "ana@demo.mx")

        // Registros: periodo de 14 días con su resumen
        app.tabBars.buttons["Registros"].tap()
        let resumen = app.staticTexts.matching(NSPredicate(format: "label CONTAINS 'trabajadas'")).firstMatch
        XCTAssertTrue(resumen.waitForExistence(timeout: 10))
        attach("1-registros")

        // Corregir la primera entrada: el formulario llega con tipo, fecha y hora
        let corregir = app.buttons.matching(NSPredicate(format: "label BEGINSWITH 'Corregir entrada'")).firstMatch
        XCTAssertTrue(corregir.waitForExistence(timeout: 5))
        corregir.tap()
        XCTAssertTrue(app.navigationBars["Corregir este registro"].waitForExistence(timeout: 5))
        app.buttons["Enviar"].tap()
        XCTAssertTrue(app.staticTexts["Explica en pocas palabras qué pasó."].waitForExistence(timeout: 5))
        // El motivo queda debajo del botón fijo «Enviar»: hay que subirlo.
        app.swipeUp()
        let motivo = app.textFields.firstMatch
        motivo.tap()
        motivo.typeText("Llegue antes pero no tenia senal")
        attach("2-formulario")
        app.buttons["Enviar"].tap()
        XCTAssertTrue(app.staticTexts["Por revisar"].waitForExistence(timeout: 10))
        attach("3-enviada")

        // Avisos: con insignia; abrir uno que lleva a Registros
        let pestanaAvisos = app.tabBars.buttons["Avisos"]
        XCTAssertTrue((pestanaAvisos.value as? String)?.isEmpty == false, "La pestaña debería mostrar cuántos no ha leído")
        pestanaAvisos.tap()
        let extra = app.buttons.matching(NSPredicate(format: "label CONTAINS 'Horas extra aprobadas'")).firstMatch
        XCTAssertTrue(extra.waitForExistence(timeout: 10))
        attach("4-avisos")
        extra.tap()
        XCTAssertTrue(app.navigationBars["Mis registros"].waitForExistence(timeout: 5))
    }

    func testAdministradorVePreferenciasYCambiaSuPin() {
        let app = XCUIApplication()
        app.launch()
        entrar(app, correo: "admin@demo.mx")

        app.tabBars.buttons["Avisos"].tap()
        let titulo = app.staticTexts["Avisos automáticos de la empresa"]
        XCTAssertTrue(titulo.waitForExistence(timeout: 10))
        app.swipeUp()
        let descanso = app.switches.matching(NSPredicate(format: "label CONTAINS 'Próximo descanso obligatorio'")).firstMatch
        XCTAssertTrue(descanso.waitForExistence(timeout: 5))
        let antes = descanso.value as? String
        descanso.switches.firstMatch.tap()
        // Un toque justo después de desplazar puede perderse: se repite una vez si el valor no cambió.
        let cambio = XCTNSPredicateExpectation(predicate: NSPredicate(format: "value != %@", antes ?? ""), object: descanso)
        if XCTWaiter().wait(for: [cambio], timeout: 5) != .completed {
            descanso.switches.firstMatch.tap()
            let otro = XCTNSPredicateExpectation(predicate: NSPredicate(format: "value != %@", antes ?? ""), object: descanso)
            XCTAssertEqual(XCTWaiter().wait(for: [otro], timeout: 10), .completed)
        }
        attach("5-preferencias")

        app.tabBars.buttons["Perfil"].tap()
        app.buttons["PIN del kiosco"].tap()
        // El ojo dice qué muestra: los dos campos del PIN, «PIN»; el de la contraseña, «contraseña».
        XCTAssertTrue(app.buttons["Mostrar PIN"].firstMatch.waitForExistence(timeout: 5))
        XCTAssertEqual(app.buttons.matching(identifier: "Mostrar PIN").count, 2)
        XCTAssertEqual(app.buttons.matching(identifier: "Mostrar contraseña").count, 1)
        let pin = app.secureTextFields["PIN nuevo"]
        XCTAssertTrue(pin.waitForExistence(timeout: 5))
        enfocarYEscribir(pin, "1111")
        let conf = app.secureTextFields["Confirma el PIN"]
        enfocarYEscribir(conf, "1111")
        let c = app.secureTextFields["Tu contraseña"]
        enfocarYEscribir(c, "Secreta123")
        app.buttons["Guardar PIN"].tap()
        XCTAssertTrue(app.staticTexts["Elige un PIN menos obvio (no repetido ni seguido)."].waitForExistence(timeout: 5))
        enfocarYEscribir(pin, String(repeating: XCUIKeyboardKey.delete.rawValue, count: 4) + "2580")
        enfocarYEscribir(conf, String(repeating: XCUIKeyboardKey.delete.rawValue, count: 4) + "2580")
        app.buttons["Guardar PIN"].tap()
        let listo = app.staticTexts.matching(NSPredicate(format: "label BEGINSWITH 'Listo.'")).firstMatch
        XCTAssertTrue(listo.waitForExistence(timeout: 10))
        attach("6-pin")
    }

    private func attach(_ nombre: String) {
        let a = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        a.name = nombre
        a.lifetime = .keepAlways
        add(a)
    }
}
