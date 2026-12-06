import SwiftUI
import ControlKit

/// Un ViewModel de Kotlin con su estado (`StateFlow`) publicado para SwiftUI.
/// El ViewModel vive mientras viva la pantalla que lo creó (`@StateObject`).
@MainActor
final class Pantalla<VM: AnyObject, UI>: ObservableObject {
    let vm: VM
    @Published private(set) var ui: UI
    private var tarea: Task<Void, Never>?

    init(_ vm: VM, _ flujo: (VM) -> SkieSwiftStateFlow<UI>) {
        self.vm = vm
        let f = flujo(vm)
        ui = f.value
        tarea = Task { [weak self] in
            for await valor in f { self?.ui = valor }
        }
    }

    deinit { tarea?.cancel() }
}

/// Un `StateFlow` suelto publicado para SwiftUI.
@MainActor
final class Observado<T>: ObservableObject {
    @Published private(set) var valor: T
    private var tarea: Task<Void, Never>?

    init(_ flujo: SkieSwiftStateFlow<T>) {
        valor = flujo.value
        tarea = Task { [weak self] in
            for await v in flujo { self?.valor = v }
        }
    }

    deinit { tarea?.cancel() }
}

/// Un `StateFlow` que puede ser nulo (`StateFlow<T?>` de Kotlin).
@MainActor
final class ObservadoOpcional<T>: ObservableObject {
    @Published private(set) var valor: T?
    private var tarea: Task<Void, Never>?

    init(_ flujo: SkieSwiftOptionalStateFlow<T>) {
        valor = flujo.value
        tarea = Task { [weak self] in
            for await v in flujo { self?.valor = v }
        }
    }

    deinit { tarea?.cancel() }
}
