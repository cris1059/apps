import LocalAuthentication

/// Face ID / Touch ID con respaldo del código del equipo (como `BIOMETRIC_STRONG | DEVICE_CREDENTIAL` en Android).
enum Biometria {
    static var disponible: Bool {
        LAContext().canEvaluatePolicy(.deviceOwnerAuthentication, error: nil)
    }

    /// Devuelve nil si se verificó; si no, el motivo para mostrar (nil también si la persona canceló).
    static func pedir(_ razon: String) async -> (ok: Bool, error: String?) {
        do {
            let ok = try await LAContext().evaluatePolicy(.deviceOwnerAuthentication, localizedReason: razon)
            return (ok, nil)
        } catch let e as LAError where e.code == .userCancel || e.code == .appCancel || e.code == .systemCancel {
            return (false, nil)
        } catch {
            return (false, error.localizedDescription)
        }
    }
}
