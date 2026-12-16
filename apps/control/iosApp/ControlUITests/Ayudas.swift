import XCTest

/// «Cerrar sesión» siempre pide confirmación (SP-06B, E7): toca el botón destructivo de la alerta.
/// Si no aparece (sesión ya cerrada), no hace nada.
func confirmarCierreDeSesion(_ app: XCUIApplication) {
    let confirmar = app.alerts.buttons.matching(NSPredicate(format: "label BEGINSWITH 'Cerrar sesión'")).firstMatch
    if confirmar.waitForExistence(timeout: 5) { confirmar.tap() }
}
