import SwiftUI
import ControlKit

/// Las dos vistas de la pestaña Equipo (D7).
enum SeccionEquipo: Hashable { case porResolver, equipoHoy }

/// Un ViewModel de Kotlin que solo existe para algunas personas (p. ej. quien gestiona): sin él, `vm` y `ui` son nulos.
@MainActor
final class PantallaOpcional<VM: AnyObject, UI>: ObservableObject {
    let vm: VM?
    @Published private(set) var ui: UI?
    private var tarea: Task<Void, Never>?

    init(_ vm: VM?, _ flujo: (VM) -> SkieSwiftStateFlow<UI>) {
        self.vm = vm
        guard let vm else { return }
        let f = flujo(vm)
        ui = f.value
        tarea = Task { [weak self] in
            for await valor in f { self?.ui = valor }
        }
    }

    deinit { tarea?.cancel() }
}

/// Pestaña Equipo de quien gestiona la jornada (D7): «Por resolver» (F1 + F2), «Equipo hoy» (F4) y «Más en la web» (F6).
struct EquipoView: View {
    let porResolver: PorResolverViewModel
    let pendientes: PorResolverUi
    @Binding var seccion: SeccionEquipo
    @StateObject private var hoy = Pantalla(ControlViewModels.shared.equipoHoy()) { $0.ui }
    @State private var masWeb = false
    @State private var detalle: Marcaje?

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: Espacio.l) {
                Picker(TextosEquipoKt.EQUIPO_TITULO, selection: $seccion) {
                    Text(pendientes.total > 0 ? "\(TextosEquipoKt.SECCION_POR_RESOLVER) · \(pendientes.total)" : TextosEquipoKt.SECCION_POR_RESOLVER)
                        .tag(SeccionEquipo.porResolver)
                        .accessibilityLabel(TextosEquipoKt.etiquetaPorResolver(n: pendientes.total))
                    Text(TextosEquipoKt.SECCION_EQUIPO_HOY).tag(SeccionEquipo.equipoHoy)
                }
                .pickerStyle(.segmented)

                switch seccion {
                case .porResolver: PorResolverSeccion(vm: porResolver, ui: pendientes, detalle: $detalle)
                case .equipoHoy: EquipoHoySeccion(p: hoy, detalle: $detalle)
                }
            }
            .padding(Espacio.xl)
            .entradaPantalla()
        }
        .background(Color.acFondo)
        .navigationTitle(TextosEquipoKt.EQUIPO_TITULO)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button(TextosEquipoKt.MAS_EN_LA_WEB) { masWeb = true }.buttonStyle(EstiloEnlaceAC())
            }
        }
        .refreshable {
            switch seccion {
            case .porResolver: try? await porResolver.recargar()
            case .equipoHoy: try? await hoy.vm.recargar()
            }
        }
        // Como la web: «Equipo hoy» se actualiza cada minuto mientras está a la vista.
        .task(id: seccion) {
            guard seccion == .equipoHoy else { return }
            while !Task.isCancelled {
                try? await Task.sleep(for: .seconds(60))
                hoy.vm.cargar()
            }
        }
        .sheet(isPresented: $masWeb) { HojaMasEnLaWeb(enlace: hoy.vm.enlacePanel) }
        .sheet(isPresented: Binding(get: { detalle != nil }, set: { if !$0 { detalle = nil } })) {
            if let m = detalle { HojaDetalleMarcaje(m: m, deOtraPersona: true) }
        }
        // Validar o aprobar: alerta nativa. Rechazar: hoja con el motivo o comentario.
        .alert(
            pendientes.confirmacion?.titulo ?? "",
            isPresented: Binding(
                get: { pendientes.confirmacion.map { !$0.pideTexto } ?? false },
                set: { if !$0 { porResolver.cancelar() } }
            ),
            presenting: pendientes.confirmacion
        ) { c in
            Button(TextosEquipoKt.BOTON_CANCELAR_DECISION, role: .cancel) { porResolver.cancelar() }
            Button(c.boton) { porResolver.confirmar() }
        } message: { c in
            Text([c.texto, c.registro, c.error].compactMap { $0 }.joined(separator: "\n\n"))
        }
        .sheet(isPresented: Binding(
            get: { pendientes.confirmacion?.pideTexto ?? false },
            set: { if !$0 { porResolver.cancelar() } }
        )) {
            if let c = pendientes.confirmacion { HojaRechazo(c: c, vm: porResolver) }
        }
    }
}

// MARK: - Por resolver (F1 + F2)

private struct PorResolverSeccion: View {
    let vm: PorResolverViewModel
    let ui: PorResolverUi
    @Binding var detalle: Marcaje?

    var body: some View {
        if let aviso = ui.aviso { AvisoTono(t: aviso) }
        if let error = ui.errorRecarga { AvisoTono(t: TextoConTono(texto: error, tono: .error)) }
        if let revisiones = ui.revisiones, let correcciones = ui.correcciones {
            if ui.vacio {
                Tarjeta { Vacio(titulo: TextosEquipoKt.POR_RESOLVER_VACIO_TITULO, texto: TextosEquipoKt.POR_RESOLVER_VACIO_TEXTO) }
            } else {
                if !revisiones.isEmpty {
                    Encabezado(titulo: TextosEquipoKt.POR_RESOLVER_REVISIONES, ayuda: TextosEquipoKt.POR_RESOLVER_REVISIONES_AYUDA)
                    ForEach(revisiones, id: \.id) { m in
                        TarjetaRevision(m: m, puede: vm.puedeResolver(m: m), alVer: { detalle = m }) {
                            vm.pedirRevision(m: m, decision: $0, de24: usa24Horas)
                        }
                    }
                }
                if !correcciones.isEmpty {
                    Encabezado(titulo: TextosEquipoKt.POR_RESOLVER_CORRECCIONES, ayuda: TextosEquipoKt.POR_RESOLVER_CORRECCIONES_AYUDA)
                    ForEach(correcciones, id: \.id) { c in
                        TarjetaCorreccion(c: c, puede: vm.puedeResolverCorreccion(c: c)) {
                            vm.pedirCorreccion(c: c, decision: $0, de24: usa24Horas)
                        }
                    }
                }
            }
        } else if let error = ui.errorCarga {
            AvisoTono(t: TextoConTono(texto: error, tono: .error))
            BotonReintentar(alPulsar: vm.reintentar)
        } else {
            CargandoFila()
        }
    }
}

private struct Encabezado: View {
    let titulo: String
    let ayuda: String
    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(titulo).font(.ac(.headline, .semibold)).accessibilityAddTraits(.isHeader)
            Text(ayuda).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
        }
    }
}

private struct TarjetaRevision: View {
    let m: Marcaje
    let puede: Bool
    let alVer: () -> Void
    let alDecidir: (Decision) -> Void

    var body: some View {
        Tarjeta {
            VStack(alignment: .leading, spacing: Espacio.s) {
                Text(m.persona ?? "").font(.ac(.subheadline, .semibold))
                Text(TextosEquipoKt.tituloRevision(m: m, de24: usa24Horas)).font(.ac(.body))
                if let lugar = TextosEquipoKt.lugarRevision(m: m) { Nota(texto: lugar) }
                FlujoEtiquetas(etiquetas: TextosEquipoKt.insigniasRevision(m: m))
                if m.latitud != nil && m.longitud != nil {
                    Button(action: alVer) {
                        Text(TextosEquipoKt.VER_UBICACION).font(.ac(.subheadline, .semibold)).frame(minHeight: Altura.tactil)
                    }
                    .buttonStyle(EstiloEnlaceAC())
                    .frame(maxWidth: .infinity)
                }
                if puede {
                    BotonesDecision(
                        principal: TextosEquipoKt.BOTON_VALIDAR,
                        etiquetaRechazar: TextosEquipoKt.etiquetaDecisionRevision(decision: .rechazar, m: m, de24: usa24Horas),
                        etiquetaPrincipal: TextosEquipoKt.etiquetaDecisionRevision(decision: .validar, m: m, de24: usa24Horas),
                        alRechazar: { alDecidir(.rechazar) },
                        alAceptar: { alDecidir(.validar) }
                    )
                } else {
                    Nota(texto: TextosEquipoKt.PROPIO_REVISION)
                }
            }
            .padding(.vertical, Espacio.s)
        }
    }
}

private struct TarjetaCorreccion: View {
    let c: Correccion
    let puede: Bool
    let alDecidir: (Decision) -> Void

    var body: some View {
        Tarjeta {
            VStack(alignment: .leading, spacing: Espacio.s) {
                Text(c.persona?.nombre ?? "").font(.ac(.subheadline, .semibold))
                Text(TextosEquipoKt.textoPideCorreccion(c: c, de24: usa24Horas)).font(.ac(.body))
                if let reemplaza = TextosEquipoKt.textoReemplaza(c: c, de24: usa24Horas) { Nota(texto: reemplaza) }
                Text(TextosEquipoKt.textoMotivoCorreccion(c: c)).font(.ac(.callout))
                    .padding(Espacio.m).frame(maxWidth: .infinity, alignment: .leading)
                    .background(Color.acGris150, in: RoundedRectangle(cornerRadius: Radio.chico))
                if puede {
                    BotonesDecision(
                        principal: TextosEquipoKt.BOTON_APROBAR,
                        etiquetaRechazar: TextosEquipoKt.etiquetaDecisionCorreccion(decision: .rechazar, c: c),
                        etiquetaPrincipal: TextosEquipoKt.etiquetaDecisionCorreccion(decision: .aprobar, c: c),
                        alRechazar: { alDecidir(.rechazar) },
                        alAceptar: { alDecidir(.aprobar) }
                    )
                } else {
                    Nota(texto: TextosEquipoKt.PROPIA_CORRECCION)
                }
            }
            .padding(.vertical, Espacio.s)
        }
    }
}

/// «Rechazar» (secundario) y la acción principal, 50/50. En iOS la principal va a la derecha.
private struct BotonesDecision: View {
    let principal: String
    let etiquetaRechazar: String
    let etiquetaPrincipal: String
    let alRechazar: () -> Void
    let alAceptar: () -> Void

    var body: some View {
        HStack(spacing: Espacio.m) {
            Button(action: alRechazar) {
                Text(TextosEquipoKt.BOTON_RECHAZAR).font(.ac(.body, .semibold)).frame(maxWidth: .infinity, minHeight: Altura.boton)
            }
            .buttonStyle(EstiloBotonAC(variante: .secundario))
            .accessibilityLabel(etiquetaRechazar)
            Button(action: alAceptar) {
                Text(principal).font(.ac(.body, .semibold)).frame(maxWidth: .infinity, minHeight: Altura.boton)
            }
            .buttonStyle(EstiloBotonAC())
            .accessibilityLabel(etiquetaPrincipal)
        }
    }
}

/// Rechazar: motivo o comentario opcional, con «Rechazar» fijo abajo y el error arriba.
private struct HojaRechazo: View {
    let c: ConfirmacionDecision
    let vm: PorResolverViewModel

    var body: some View {
        NavigationStack {
            Form {
                if let e = c.error {
                    Section { MensajeError(texto: e) }.listRowInsets(EdgeInsets()).listRowBackground(Color.clear)
                }
                Section {
                    Text(c.texto).font(.ac(.callout)).foregroundStyle(Color.acTexto3)
                    Text(c.registro).font(.ac(.callout, .semibold))
                }
                Section(c.etiquetaTexto ?? "") {
                    TextField(c.ejemploTexto ?? "", text: Binding(get: { c.textoLibre }, set: { vm.cambiarTexto(texto: $0) }), axis: .vertical)
                        .lineLimit(2...5)
                }
            }
            .disabled(c.enviando)
            .safeAreaInset(edge: .bottom) {
                BotonPrincipal(texto: c.boton, cargando: c.enviando) { vm.confirmar() }
                    .padding(.horizontal, Espacio.xl)
                    .padding(.vertical, Espacio.m)
                    .background(Color.acFondo)
            }
            .navigationTitle(c.titulo)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(TextosEquipoKt.BOTON_CANCELAR_DECISION) { vm.cancelar() }.disabled(c.enviando)
                }
            }
            .tint(Color.acTexto)
        }
        .interactiveDismissDisabled(c.enviando)
    }
}

// MARK: - Equipo hoy (F4)

private struct EquipoHoySeccion: View {
    @ObservedObject var p: Pantalla<EquipoHoyViewModel, EquipoHoyUi>
    @Binding var detalle: Marcaje?

    var body: some View {
        let ui = p.ui
        if let error = ui.errorRecarga { AvisoTono(t: TextoConTono(texto: error, tono: .error)) }
        if let d = ui.datos {
            if ui.sinPersonas {
                Tarjeta { Vacio(titulo: TextosEquipoKt.EQUIPO_VACIO_TITULO, texto: TextosEquipoKt.EQUIPO_VACIO_TEXTO) }
            } else {
                let r = d.resumen
                Grid(horizontalSpacing: Espacio.m, verticalSpacing: Espacio.m) {
                    GridRow {
                        TarjetaCifra { Cifra(etiqueta: TextosEquipoKt.CIFRA_TRABAJANDO, valor: "\(r.trabajando)", detalle: TextosEquipoKt.detallePersonas(n: r.personas)) }
                        TarjetaCifra { Cifra(etiqueta: TextosEquipoKt.CIFRA_DESCANSO, valor: "\(r.descanso)") }
                    }
                    GridRow {
                        TarjetaCifra { Cifra(etiqueta: TextosEquipoKt.CIFRA_SIN_ENTRADA, valor: "\(r.sinEntrada)", detalle: TextosEquipoKt.detalleRetardos(n: r.retardos)) }
                        TarjetaCifra { Cifra(etiqueta: TextosEquipoKt.CIFRA_FUERA_DE_ZONA, valor: "\(r.fueraDeZona)", detalle: TextosEquipoKt.FUERA_DE_ZONA_DETALLE) }
                    }
                }
                Filtros(actual: ui.filtro) { p.vm.elegirFiltro(filtro: $0) }
                if ui.personas.isEmpty {
                    Nota(texto: TextosEquipoKt.EQUIPO_FILTRO_VACIO)
                } else {
                    Tarjeta {
                        ForEach(Array(ui.personas.enumerated()), id: \.element.id) { i, persona in
                            if i > 0 { Divider() }
                            FilaPersona(p: persona) { detalle = persona.ultima }
                        }
                    }
                }
                Nota(texto: TextosEquipoKt.EQUIPO_NOTA)
            }
        } else if let error = ui.errorCarga {
            AvisoTono(t: TextoConTono(texto: error, tono: .error))
            BotonReintentar(alPulsar: p.vm.reintentar)
        } else {
            CargandoFila()
        }
    }
}

/// Tarjeta de una cifra: las dos de una fila con el mismo alto.
private struct TarjetaCifra<Contenido: View>: View {
    @ViewBuilder let contenido: () -> Contenido
    var body: some View {
        contenido()
            .padding(.horizontal, Espacio.l).padding(.vertical, Espacio.m)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            .tarjetaAC()
    }
}

/// Filtros con scroll horizontal: el elegido en negro, los demás con borde.
private struct Filtros: View {
    let actual: FiltroEquipo
    let alElegir: (FiltroEquipo) -> Void

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: Espacio.s) {
                ForEach(FiltroEquipo.allCases, id: \.self) { f in
                    let elegido = f == actual
                    Button { alElegir(f) } label: {
                        Text(f.texto).font(.ac(.subheadline, .medium))
                            .foregroundStyle(elegido ? Color.acBlanco : Color.acTexto)
                            .padding(.horizontal, Espacio.l)
                            .frame(minHeight: Altura.tactil)
                            .background(elegido ? Color.acNegro : Color.clear, in: Capsule())
                            .overlay(Capsule().stroke(elegido ? Color.acNegro : Color.acBorde, lineWidth: 1))
                    }
                    .buttonStyle(.plain)
                    .accessibilityAddTraits(elegido ? .isSelected : [])
                }
            }
        }
        .accessibilityLabel(TextosEquipoKt.ETIQUETA_FILTROS)
    }
}

private struct FilaPersona: View {
    let p: PersonaEquipo
    let alPulsar: () -> Void

    private var conUbicacion: Bool { p.ultima?.latitud != nil && p.ultima?.longitud != nil }

    var body: some View {
        if conUbicacion {
            Button(action: alPulsar) { contenido.contentShape(Rectangle()) }
                .buttonStyle(EstiloFilaAC())
                .accessibilityHint(TextosEquipoKt.VER_UBICACION)
        } else {
            contenido
        }
    }

    private var contenido: some View {
        VStack(alignment: .leading, spacing: Espacio.xs) {
            Text(p.nombre).font(.ac(.body, .semibold)).foregroundStyle(Color.acTexto)
            Text(TextosEquipoKt.subtituloPersona(p: p, de24: usa24Horas)).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
            FlujoEtiquetas(etiquetas: TextosEquipoKt.insigniasPersona(p: p))
            if let linea = TextosEquipoKt.lineaPersona(p: p, de24: usa24Horas) {
                Text(linea).font(.ac(.callout)).foregroundStyle(Color.acTexto)
            }
            if conUbicacion { Text(TextosEquipoKt.VER_UBICACION).font(.ac(.subheadline, .semibold)).foregroundStyle(Color.acTexto) }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.vertical, Espacio.m)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(TextosEquipoKt.descripcionPersona(p: p, de24: usa24Horas))
    }
}

/// Insignias en renglones que se acomodan al ancho.
private struct FlujoEtiquetas: View {
    let etiquetas: [TextoConTono]
    var body: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: Espacio.xs) { ForEach(etiquetas, id: \.texto) { Etiqueta(t: $0) } }
            VStack(alignment: .leading, spacing: Espacio.xs) { ForEach(etiquetas, id: \.texto) { Etiqueta(t: $0) } }
        }
    }
}

private struct CargandoFila: View {
    var body: some View {
        EsqueletoLista(descripcion: TextosEquipoKt.EQUIPO_CARGANDO)
    }
}

// MARK: - Más en la web (F6)

private struct HojaMasEnLaWeb: View {
    let enlace: String
    @Environment(\.dismiss) private var cerrar
    @Environment(\.openURL) private var abrir

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: Espacio.l) {
                Text(TextosEquipoKt.MAS_WEB_TITULO).font(.ac(.title2, .bold)).accessibilityAddTraits(.isHeader)
                Text(TextosEquipoKt.MAS_WEB_TEXTO).font(.ac(.callout)).foregroundStyle(Color.acTexto3)
                VStack(alignment: .leading, spacing: Espacio.s) {
                    ForEach(TextosEquipoKt.MAS_WEB_FUNCIONES, id: \.self) { f in
                        HStack(alignment: .top, spacing: Espacio.s) {
                            Text("•").accessibilityHidden(true)
                            Text(f).font(.ac(.body))
                        }
                        .accessibilityElement(children: .combine)
                    }
                }
                BotonPrincipal(texto: TextosEquipoKt.MAS_WEB_ABRIR) {
                    if let url = URL(string: enlace) { abrir(url) }
                    cerrar()
                }
                Button(TextosEquipoKt.MAS_WEB_CERRAR) { cerrar() }
                    .buttonStyle(EstiloEnlaceAC())
                    .frame(maxWidth: .infinity)
            }
            .padding(Espacio.xl)
        }
        .presentationDetents([.medium, .large])
    }
}
