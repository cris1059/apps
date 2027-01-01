import XCTest

/// «Cerrar sesión» siempre pide confirmación (SP-06B, E7): toca el botón destructivo de la alerta.
/// Si no aparece (sesión ya cerrada), no hace nada.
func confirmarCierreDeSesion(_ app: XCUIApplication) {
    let confirmar = app.alerts.buttons.matching(NSPredicate(format: "label BEGINSWITH 'Cerrar sesión'")).firstMatch
    if confirmar.waitForExistence(timeout: 5) { confirmar.tap() }
}

/// iOS ofrece «¿Guardar contraseña?» al entrar (los campos declaran usuario y contraseña).
/// Si aparece, tapa la pestaña que la prueba quiere tocar: se descarta.
func descartarGuardarContrasena(_ app: XCUIApplication) {
    let springboard = XCUIApplication(bundleIdentifier: "com.apple.springboard")
    // Con la Mac cargada el aviso tarda varios segundos: se busca en los dos lados por turnos.
    for _ in 0..<5 {
        for fuente in [app, springboard] {
            let ahoraNo = fuente.buttons["Ahora no"]
            if ahoraNo.waitForExistence(timeout: 1) {
                ahoraNo.tap()
                return
            }
        }
    }
}

/// Toca el campo hasta que tenga el foco del teclado y escribe. Con el simulador lento, el primer toque puede perderse.
func enfocarYEscribir(_ campo: XCUIElement, _ texto: String) {
    for _ in 0..<3 {
        campo.tap()
        let foco = XCTNSPredicateExpectation(predicate: NSPredicate(format: "hasKeyboardFocus == true"), object: campo)
        if XCTWaiter().wait(for: [foco], timeout: 4) == .completed { break }
    }
    campo.typeText(texto)
}
