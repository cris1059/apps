import SwiftUI
import ControlKit

/// Pestaña Hoy (SP-03): reloj del servidor, estado del día y marcaje con GPS o con el QR del kiosco.
/// Toda la lógica está en `HoyViewModel` (compartido con Android).
struct HoyView: View {
    let nombre: String
    /// Nombre de la empresa para el encabezado (B1).
    var empresa: String? = nil
    /// «Pedir corrección» de un rechazado: Inicio abre la hoja de Registros con ese marcaje.
    var alCorregirRechazado: (Marcaje) -> Void = { _ in }
    @StateObject private var p = Pantalla(ControlViewModels.shared.hoy()) { $0.ui }
    /// Mis actividades (C5, D4).
    @StateObject private var actividades = Pantalla(ControlViewModels.shared.actividades()) { $0.ui }
    @StateObject private var enlace = ObservadoOpcional(ControlViewModels.shared.buzon().qr)
    @StateObject private var permiso = PermisoUbicacion()
    @State private var escaneando = false
    /// Detalle de un marcaje de hoy con su mapa (C3).
    @State private var detalle: Marcaje?
    /// «Mi ubicación» (C1) se sigue solo con Hoy a la vista y la app activa; cada inicio va con su fin.
    @State private var siguiendo = false
    @Environment(\.scenePhase) private var fase
    @Environment(\.openURL) private var abrir

    var body: some View {
        let ui = p.ui
        ScrollView {
            VStack(alignment: .leading, spacing: Espacio.l) {
                if let d = ui.datos {
                    contenido(ui, d)
                } else if let error = ui.errorCarga {
                    AvisoTono(t: TextoConTono(texto: error, tono: .error))
                    BotonReintentar(alPulsar: p.vm.reintentar)
                } else {
                    // Esqueleto con brillo (E3); VoiceOver lee «Cargando tu jornada…».
                    EsqueletoLista(descripcion: TextosHoyKt.HOY_CARGANDO, filas: 2)
                }
            }
            .padding(Espacio.xl)
            .entradaPantalla()
        }
        .background(Color.acFondo)
        .navigationTitle(TextosHoyKt.saludoHoy(nombre: nombre))
        .refreshable {
            try? await p.vm.recargar()
            try? await actividades.vm.recargar()
        }
        .sheet(isPresented: $escaneando) { HojaLectorQR(alLeer: p.vm.alLeerQR(texto:)) }
        .sheet(isPresented: Binding(get: { detalle != nil }, set: { if !$0 { detalle = nil } })) {
            if let m = detalle { HojaDetalleMarcaje(m: m, lugar: ui.datos?.lugar) }
        }
        // Antes de marcar fuera de zona se pregunta (C1).
        .alert(
            ui.confirmarFuera?.titulo ?? "",
            isPresented: Binding(get: { p.ui.confirmarFuera != nil }, set: { if !$0 { p.vm.cancelarMarcarFuera() } }),
            presenting: ui.confirmarFuera
        ) { _ in
            Button(TextosUbicacionKt.UBICACION_BOTON_MARCAR_FUERA) { p.vm.confirmarMarcarFuera() }
            Button(TextosUbicacionKt.UBICACION_BOTON_CANCELAR, role: .cancel) { p.vm.cancelarMarcarFuera() }
        } message: { a in
            Text(a.texto)
        }
        .onAppear {
            permiso.alNegar = { p.vm.permisoUbicacionNegado() }
            seguirUbicacion(true)
        }
        .onDisappear { seguirUbicacion(false) }
        // Recarga al volver a la app y cada minuto; el resultado del último marcaje no sigue a la vista horas después.
        .onChange(of: fase) { _, f in
            if f == .active { p.vm.cargar() }
            if f == .background { p.vm.descartarAviso() }
            seguirUbicacion(f == .active)
        }
        .task {
            while !Task.isCancelled {
                try? await Task.sleep(for: .seconds(60))
                p.vm.cargar()
            }
        }
        // El QR del kiosco escaneado con la cámara normal abrió la app.
        // Sin aceptar antes el aviso de ubicación no se usa: el enlace espera a que lo acepte.
        .onChange(of: EnlaceListo(enlace: enlace.valor as String?, cargado: ui.datos?.aceptoUbicacion == true), initial: true) { _, e in
            if e.enlace != nil, e.cargado { permiso.conUbicacion { p.vm.usarEnlace() } }
        }
        // E1: vibración al terminar de marcar (éxito o error).
        .sensoryFeedback(trigger: ui.aviso?.texto) { _, _ -> SensoryFeedback? in
            switch p.ui.aviso?.tono {
            case .ok: .success
            case .error: .error
            default: nil
            }
        }
    }

    @ViewBuilder
    private func contenido(_ ui: HoyUi, _ d: Hoy) -> some View {
        // Encabezado de dos tonos (B1): empresa y fecha en gris bajo el saludo.
        Text(TextosHoyKt.lineaEmpresaFecha(empresa: empresa, fecha: d.fecha)).foregroundStyle(Color.acTexto3)

        // E6: sin permiso de ubicación no se puede marcar; el banner queda fijo arriba hasta que se resuelva.
        if d.registraJornada, permiso.negado { BannerUbicacion { abrir(URL(string: UIApplication.openSettingsURLString)!) } }

        if let errorRecarga = ui.errorRecarga {
            AvisoTono(t: TextoConTono(texto: errorRecarga, tono: .error))
        }

        if !d.registraJornada {
            AvisoTono(t: TextoConTono(texto: ui.textoSinJornada, tono: .info))
        } else {
            // Tarjeta principal (B1): reloj, estado de la jornada y la siguiente acción (o el aviso de ubicación, una vez).
            VStack(spacing: Espacio.l) {
                TimelineView(.periodic(from: .now, by: 1)) { ctx in
                    let ahora = Int64(ctx.date.timeIntervalSince1970 * 1000)
                    VStack(spacing: Espacio.s) {
                        // Formato del sistema (12 o 24 h); la letra crece con el tamaño de texto.
                        RelojHoyAjustado(vm: p.vm, horaServidor: ui.horaServidor(ahoraMs: ahora), de24: usa24Horas,
                                         progreso: ui.progreso(ahoraMs: ahora))
                        if let e = ui.estado(ahoraMs: ahora, de24: usa24Horas) { Etiqueta(t: e) }
                        if ui.qr != nil {
                            Etiqueta(t: TextoConTono(texto: TextosHoyKt.HOY_MARCANDO_CON_QR, tono: .info))
                            BotonTexto(texto: TextosHoyKt.HOY_BOTON_CANCELAR_QR, alPulsar: p.vm.cancelarQR)
                        }
                    }
                    .frame(maxWidth: .infinity)
                }

                if !d.aceptoUbicacion {
                    VStack(alignment: .leading, spacing: Espacio.s) {
                        Text(TextosJornadaKt.TITULO_AVISO_UBICACION).font(.ac(.body, .semibold))
                        Text(TextosJornadaKt.TEXTO_AVISO_UBICACION).font(.acEtiqueta()).foregroundStyle(Color.acTexto3)
                        BotonTexto(texto: TextosComunesKt.ROTULO_AVISO_PRIVACIDAD) { abrir(URL(string: TextosComunesKt.URL_AVISO_PRIVACIDAD)!) }
                        BotonPrincipal(texto: TextosHoyKt.HOY_BOTON_ACEPTO_AVISO, cargando: ui.aceptandoAviso, alPulsar: p.vm.aceptarAvisoUbicacion)
                    }
                } else {
                    // El destello (A3) sale del centro de los botones cuando el servidor confirma un marcaje.
                    ConDestello(disparos: Int(ui.marcajesConfirmados)) {
                        VStack(spacing: Espacio.s) {
                            ForEach(ui.botones, id: \.self) { tipo in
                                BotonMarcar(
                                    texto: ui.marcando == tipo ? (ui.paso?.texto ?? tipo.accion) : tipo.accion,
                                    icono: icono(tipo),
                                    principal: ui.esPrincipal(tipo: tipo),
                                    cargando: ui.marcando == tipo,
                                    habilitado: ui.marcando == nil
                                ) { permiso.conUbicacion { p.vm.marcar(tipo: tipo) } }
                            }
                            if ui.puedeEscanearQR {
                                BotonMarcar(texto: TextosHoyKt.HOY_BOTON_MARCAR_CON_QR, icono: "qrcode.viewfinder", principal: ui.botones.isEmpty,
                                            cargando: false, habilitado: ui.marcando == nil) {
                                    // Primero el permiso: tras leer el QR se marca de inmediato.
                                    permiso.conUbicacion {
                                        if LectorQR.disponible { escaneando = true } else { p.vm.mostrarError(mensaje: TextosHoyKt.HOY_SIN_LECTOR_QR) }
                                    }
                                }
                            }
                            if let nota = ui.notaKiosco { Nota(texto: nota) }
                            if let t = d.terminada {
                                Nota(texto: TextosHoyKt.notaJornadaTerminada(entrada: t.entrada, salida: t.salida, de24: usa24Horas))
                            }
                        }
                        .frame(minHeight: Altura.boton)
                    }
                }
            }
            .padding(.horizontal, Espacio.l)
            .padding(.vertical, Espacio.l)
            .frame(maxWidth: .infinity, alignment: .leading)
            .tarjetaAC()

            if let aviso = ui.aviso {
                // Con el permiso negado el banner de arriba ya explica y lleva a Ajustes (E6).
                if !(ui.permisoNegado && permiso.negado) { AvisoTono(t: aviso) }
            }

            // Tu lugar (B1) con «Mi ubicación» (C1): mapa, precisión y si ya está dentro de su zona.
            TarjetaLugar(lugar: TextosJornadaKt.textoLugar(d: d), u: ui.ubicacion, leyendo: permiso.concedido && d.aceptoUbicacion)

            // Cifras del día (B1): tiempo trabajado y turno, lado a lado.
            let turno = TextosJornadaKt.cifraTurno(d: d, de24: usa24Horas)
            HStack(alignment: .top, spacing: Espacio.m) {
                TimelineView(.periodic(from: .now, by: 1)) { ctx in
                    Cifra(etiqueta: TextosHoyKt.HOY_ETIQUETA_TIEMPO_TRABAJADO,
                          valor: TextosJornadaKt.reloj(segundos: ui.segundosTrabajados(ahoraMs: Int64(ctx.date.timeIntervalSince1970 * 1000))))
                }
                .tarjetaCifra()
                Cifra(etiqueta: TextosHoyKt.HOY_ETIQUETA_TURNO, valor: turno.valor, detalle: turno.detalle)
                    .tarjetaCifra()
            }
            .fixedSize(horizontal: false, vertical: true)

            // Mis actividades (C5, D4): solo si tiene.
            TarjetaActividades(p: actividades)

            Text(TextosHoyKt.HOY_TITULO_REGISTROS).font(.ac(.headline, .semibold)).accessibilityAddTraits(.isHeader)
            // Lo más reciente arriba, como la web.
            let registros = ui.registrosRecientesPrimero
            if registros.isEmpty {
                Tarjeta { Vacio(titulo: TextosHoyKt.HOY_SIN_REGISTROS) }
            } else {
                // Línea de tiempo del día (B1).
                Tarjeta { LineaTiempo(marcajes: registros, alTocar: { detalle = $0 }) }
            }
            // Rechazados por quien administra (C8): no cuentan en la jornada; se puede pedir una corrección.
            if !ui.rechazadosDeHoy.isEmpty { ListaRechazados(rechazados: ui.rechazadosDeHoy, alCorregir: alCorregirRechazado) }
            // Marcajes hechos sin red que esperan en el teléfono (se envían solos al volver la señal).
            if let pendientes = ui.notaPendientes {
                Label(pendientes, systemImage: "icloud.slash")
                    .font(.ac(.footnote, .semibold))
                    .foregroundStyle(Color.acTexto3)
            }
            Text(TextosHoyKt.HOY_NOTA_REGISTROS).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
        }
    }

    /// Empieza o deja de leer mi ubicación para el mapa (C1), sin repetir: el ViewModel cuenta cada inicio.
    private func seguirUbicacion(_ si: Bool) {
        guard si != siguiendo else { return }
        siguiendo = si
        if si { p.vm.seguirUbicacion() } else { p.vm.dejarDeSeguirUbicacion() }
    }

    private func icono(_ tipo: TipoMarcaje) -> String? {
        switch tipo {
        case .entrada: "play.fill"
        case .salida: "rectangle.portrait.and.arrow.right"
        default: nil
        }
    }
}

/// Banner fijo de Hoy cuando la ubicación se negó (E6): explica el bloqueo y lleva a Ajustes.
private struct BannerUbicacion: View {
    let alAbrirAjustes: () -> Void
    var body: some View {
        let c = colores(.aviso)
        VStack(alignment: .leading, spacing: Espacio.s) {
            HStack(alignment: .top, spacing: Espacio.s) {
                Image(systemName: "location.slash.fill").accessibilityHidden(true)
                VStack(alignment: .leading, spacing: Espacio.xs) {
                    Text(TextosSeguridadKt.BANNER_UBICACION_TITULO).font(.ac(.body, .semibold)).accessibilityAddTraits(.isHeader)
                    Text(TextosSeguridadKt.BANNER_UBICACION_TEXTO).font(.acEtiqueta())
                }
            }
            .accessibilityElement(children: .combine)
            Button(action: alAbrirAjustes) {
                Text(TextosSeguridadKt.BOTON_ABRIR_AJUSTES_PERMISO).font(.ac(.body, .semibold)).frame(maxWidth: .infinity, minHeight: Altura.boton)
            }
            .buttonStyle(EstiloBotonAC(variante: .secundario))
        }
        .foregroundStyle(c.texto)
        .padding(.horizontal, Espacio.l)
        .padding(.vertical, Espacio.m)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(c.fondo, in: RoundedRectangle(cornerRadius: Radio.grande, style: .continuous))
    }
}

private struct EnlaceListo: Equatable {
    let enlace: String?
    let cargado: Bool
}

private struct BotonMarcar: View {
    let texto: String
    let icono: String?
    let principal: Bool
    let cargando: Bool
    let habilitado: Bool
    let alPulsar: () -> Void

    var body: some View {
        Button(action: alPulsar) {
            HStack(spacing: Espacio.s) {
                if cargando { ProgressView() }
                else if let icono { Image(systemName: icono).accessibilityHidden(true) }
                Text(texto).font(.ac(.body, .semibold))
            }
            .frame(maxWidth: .infinity, minHeight: Altura.boton)
        }
        // El fondo y el estado presionado (lima) van dentro del estilo; mientras marca no se atenúa.
        .buttonStyle(EstiloBotonAC(variante: principal ? .principal : .secundario, atenuar: !cargando))
        .disabled(!habilitado)
        // Mientras marca, VoiceOver anuncia el paso en curso («Obteniendo tu ubicación…», «Guardando…»).
        .onChange(of: texto) { _, nuevo in
            if cargando { UIAccessibility.post(notification: .announcement, argument: nuevo) }
        }
    }
}

private extension View {
    /// Tarjeta de una cifra: misma forma que `Tarjeta`, con alto parejo en una fila.
    func tarjetaCifra() -> some View {
        padding(.horizontal, Espacio.l)
            .padding(.vertical, Espacio.m)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
            .tarjetaAC()
    }
}

extension String {
    var capitalizandoPrimera: String { prefix(1).uppercased() + dropFirst() }
}
