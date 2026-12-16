import SwiftUI
import ControlKit

/// Pestaña Registros (SP-04): jornadas por periodos de 14 días, correcciones y «Pedir una corrección».
/// Toda la lógica está en `RegistrosViewModel` (compartido con Android).
struct RegistrosView: View {
    /// Lo crea `InicioView`: así Hoy puede abrir la hoja de corrección de un marcaje rechazado.
    @ObservedObject var p: Pantalla<RegistrosViewModel, RegistrosUi>
    @Environment(\.scenePhase) private var fase
    /// Detalle de un marcaje con su mapa (C3).
    @State private var detalle: Marcaje?
    /// Selector de rango libre (C8).
    @State private var eligiendoRango = false

    var body: some View {
        let ui = p.ui
        ScrollView {
            VStack(alignment: .leading, spacing: Espacio.l) {
                BotonPrincipal(texto: TextosRegistrosKt.BOTON_PEDIR_CORRECCION) { p.vm.abrirCorreccion(marcaje: nil) }
                if let aviso = ui.aviso { AvisoTono(t: aviso) }

                HStack {
                    Button { p.vm.anterior() } label: { Image(systemName: "chevron.left").frame(width: Altura.tactil, height: Altura.tactil) }
                        .buttonStyle(EstiloBotonAC(variante: .icono))
                        .accessibilityLabel(TextosRegistrosKt.PERIODO_ANTERIOR)
                    // Tocar el periodo abre el selector de fechas (C8).
                    Button { p.vm.descartarErrorRango(); eligiendoRango = true } label: {
                        Label(ui.rango, systemImage: "calendar")
                            .font(.ac(.body, .semibold))
                            .frame(maxWidth: .infinity, minHeight: Altura.tactil)
                            .contentShape(Rectangle())
                    }
                    .buttonStyle(EstiloFilaAC())
                    .accessibilityLabel("\(ui.rango). \(TextosRegistrosKt.RANGO_ABRIR)")
                    Button { p.vm.siguiente() } label: { Image(systemName: "chevron.right").frame(width: Altura.tactil, height: Altura.tactil) }
                        .buttonStyle(EstiloBotonAC(variante: .icono))
                        .disabled(ui.enHoy)
                        .accessibilityLabel(TextosRegistrosKt.PERIODO_SIGUIENTE)
                }
                .foregroundStyle(Color.acTexto)

                if ui.rangoLibre {
                    Button(TextosRegistrosKt.RANGO_VOLVER) { p.vm.volverAlPeriodo() }
                        .font(.ac(.subheadline, .semibold))
                        .frame(minHeight: Altura.tactil)
                        .buttonStyle(EstiloEnlaceAC())
                        .frame(maxWidth: .infinity)
                }

                // Resumen del periodo en cifras (A4).
                if let jornadas = ui.cifraJornadas, let horas = ui.cifraHoras {
                    Tarjeta {
                        HStack(alignment: .top, spacing: Espacio.xl) {
                            Cifra(etiqueta: TextosRegistrosKt.CIFRA_JORNADAS, valor: jornadas)
                            Cifra(etiqueta: TextosRegistrosKt.CIFRA_HORAS_TRABAJADAS, valor: horas)
                        }
                        .padding(.vertical, Espacio.s)
                    }
                }

                // Compartir el periodo como texto con la hoja del sistema (C9, D5).
                if let texto = ui.textoParaCompartir(de24: usa24Horas) {
                    ShareLink(item: texto) {
                        Label(TextosRegistrosKt.COMPARTIR_PERIODO, systemImage: "square.and.arrow.up")
                            .font(.ac(.body, .semibold))
                            .frame(maxWidth: .infinity, minHeight: Altura.boton)
                    }
                    .buttonStyle(EstiloBotonAC(variante: .secundario))
                }

                // La recarga falló con datos en pantalla: el error va encima de ellos.
                if ui.datos != nil, let e = ui.errorRecarga { MensajeError(texto: e) }

                if let datos = ui.datos {
                    if datos.jornadas.isEmpty {
                        Tarjeta { Vacio(titulo: TextosRegistrosKt.SIN_REGISTROS) }
                    } else {
                        // Jornadas agrupadas por semana (B2), de la más reciente a la más antigua.
                        ForEach(Array(TextosRegistrosKt.agruparPorSemana(jornadas: datos.jornadas).enumerated()), id: \.offset) { _, semana in
                            if !semana.titulo.isEmpty {
                                Text(semana.titulo).font(.ac(.subheadline, .semibold)).foregroundStyle(Color.acTexto3)
                                    .padding(.top, Espacio.s)
                                    .accessibilityAddTraits(.isHeader)
                            }
                            ForEach(Array(semana.jornadas.enumerated()), id: \.offset) { _, j in
                                TarjetaJornada(j: j, alCorregir: { p.vm.abrirCorreccion(marcaje: $0) }, alVerDetalle: { detalle = $0 })
                            }
                        }
                    }
                    // Rechazados por quien administra (C8): fuera de las jornadas, con su motivo y la acción de corregir.
                    if !datos.rechazados.isEmpty { ListaRechazados(rechazados: datos.rechazados) { p.vm.abrirCorreccion(marcaje: $0) } }
                } else if let error = ui.errorCarga {
                    AvisoTono(t: TextoConTono(texto: error, tono: .error))
                    BotonReintentar(alPulsar: p.vm.reintentar)
                } else {
                    EsqueletoLista(descripcion: TextosRegistrosKt.CARGANDO_REGISTROS)
                }

                // Solicitudes de corrección con su estado, al final (B2).
                if !ui.correcciones.isEmpty {
                    Text(TextosRegistrosKt.MIS_CORRECCIONES).font(.ac(.headline, .semibold)).accessibilityAddTraits(.isHeader)
                    Tarjeta {
                        ForEach(Array(ui.correcciones.prefix(8).enumerated()), id: \.offset) { i, c in
                            if i > 0 { Divider() }
                            FilaCorreccion(c: c)
                        }
                    }
                }
            }
            .padding(Espacio.xl)
            .entradaPantalla()
        }
        .background(Color.acFondo)
        .navigationTitle(TextosRegistrosKt.TITULO_REGISTROS)
        .refreshable { try? await p.vm.recargar() }
        .onAppear { p.vm.cargar() }
        // La confirmación de la última corrección no sigue a la vista al volver a la pestaña.
        .onDisappear { p.vm.descartarAviso() }
        .onChange(of: fase) { _, f in if f == .active { p.vm.cargar() } }
        .sheet(isPresented: Binding(get: { p.ui.formulario != nil }, set: { if !$0 { p.vm.cerrarCorreccion() } })) {
            if let f = p.ui.formulario { HojaCorreccion(f: f, vm: p.vm) }
        }
        .sheet(isPresented: Binding(get: { detalle != nil }, set: { if !$0 { detalle = nil } })) {
            if let m = detalle { HojaDetalleMarcaje(m: m) }
        }
        .sheet(isPresented: $eligiendoRango, onDismiss: { p.vm.descartarErrorRango() }) {
            HojaRango(p: p)
        }
    }
}

/// Rango libre de fechas (C8): dos selectores nativos en una hoja, hasta 62 días y sin fechas futuras.
private struct HojaRango: View {
    @ObservedObject var p: Pantalla<RegistrosViewModel, RegistrosUi>
    @Environment(\.dismiss) private var cerrar
    @State private var desde = Date()
    @State private var hasta = Date()

    var body: some View {
        let minima = fechaDe(p.vm.fechaMinimaRango)
        let maxima = fechaDe(p.vm.fechaMaximaRango)
        NavigationStack {
            Form {
                Section {
                    Text(TextosRegistrosKt.RANGO_AYUDA).font(.ac(.callout)).foregroundStyle(Color.acTexto3)
                }
                Section {
                    DatePicker(TextosRegistrosKt.RANGO_DESDE, selection: $desde, in: minima...maxima, displayedComponents: .date)
                    DatePicker(TextosRegistrosKt.RANGO_HASTA, selection: $hasta, in: minima...maxima, displayedComponents: .date)
                }
                .environment(\.timeZone, zona)
            }
            // Botón fijo abajo con el patrón lima (D9); el error va encima, siempre a la vista.
            .safeAreaInset(edge: .bottom) {
                VStack(spacing: Espacio.s) {
                    if let e = p.ui.errorRango { MensajeError(texto: e) }
                    BotonPrincipal(texto: TextosRegistrosKt.RANGO_APLICAR) {
                        if p.vm.elegirRango(desde: texto(desde, "yyyy-MM-dd"), hasta: texto(hasta, "yyyy-MM-dd")) { cerrar() }
                    }
                }
                .padding(.horizontal, Espacio.xl)
                .padding(.vertical, Espacio.m)
                .background(Color.acFondo)
            }
            .navigationTitle(TextosRegistrosKt.TITULO_ELEGIR_RANGO)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(TextosRegistrosKt.RANGO_CANCELAR) { cerrar() } }
            }
            .tint(Color.acTexto)
        }
        .onAppear {
            desde = fechaDe(p.ui.desde)
            hasta = fechaDe(p.ui.hasta)
        }
        .presentationDetents([.medium, .large])
    }
}

private struct FilaCorreccion: View {
    let c: Correccion
    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack {
                Text(TextosRegistrosKt.tituloCorreccion(c: c, de24: usa24Horas)).font(.ac(.body, .medium))
                Spacer()
                Etiqueta(t: TextoConTono(texto: c.estado.texto, tono: c.estado.tono))
            }
            Text(c.motivo).font(.ac(.footnote)).foregroundStyle(Color.acTexto3).lineLimit(2)
            if let r = c.comentario { Text(TextosRegistrosKt.textoRespuesta(comentario: r)).font(.ac(.footnote)) }
        }
        .padding(.vertical, Espacio.s)
        .accessibilityElement(children: .combine)
    }
}

private struct TarjetaJornada: View {
    let j: JornadaDia
    let alCorregir: (Marcaje) -> Void
    let alVerDetalle: (Marcaje) -> Void
    var body: some View {
        Tarjeta {
            VStack(alignment: .leading, spacing: 4) {
                Text(TextosRegistrosKt.fechaCorta(fecha: j.fecha).capitalizandoPrimera).font(.ac(.body, .bold)).accessibilityAddTraits(.isHeader)
                Text(TextosRegistrosKt.textoJornada(j: j, de24: usa24Horas)).font(.acEtiqueta()).foregroundStyle(Color.acTexto3)
                let etiquetas = TextosRegistrosKt.etiquetasJornada(j: j)
                if !etiquetas.isEmpty {
                    // Las etiquetas se envuelven a otra línea si no caben, como en Android (A6).
                    Envuelto { ForEach(Array(etiquetas.enumerated()), id: \.offset) { _, e in Etiqueta(t: e) } }
                }
            }
            .padding(.vertical, Espacio.s)
            Divider()
            ForEach(Array(j.marcajes.enumerated()), id: \.offset) { _, m in
                Registro(m: m, alTocar: { alVerDetalle(m) }) {
                    // Más de 31 días: el servidor ya no acepta la corrección, así que no se ofrece.
                    if TextosRegistrosKt.esCorregible(m: m, ahoraMs: Int64(Date().timeIntervalSince1970 * 1000)) {
                        Button { alCorregir(m) } label: { Image(systemName: "pencil").frame(width: Altura.tactil, height: Altura.tactil) }
                            .buttonStyle(EstiloBotonAC(variante: .icono))
                            .accessibilityLabel(TextosRegistrosKt.etiquetaCorregir(m: m, de24: usa24Horas))
                    }
                }
            }
        }
    }
}

private let zona = TimeZone(identifier: "America/Mexico_City")!

private func fechaDe(_ s: String) -> Date {
    let f = DateFormatter()
    f.calendar = Calendar(identifier: .gregorian)
    f.timeZone = zona
    f.dateFormat = "yyyy-MM-dd"
    return f.date(from: s) ?? Date()
}

private func texto(_ d: Date, _ formato: String) -> String {
    let f = DateFormatter()
    f.calendar = Calendar(identifier: .gregorian)
    f.timeZone = zona
    f.locale = Locale(identifier: "en_US_POSIX")
    f.dateFormat = formato
    return f.string(from: d)
}

/// Formulario «Pedir una corrección» (igual que el de la web).
private struct HojaCorreccion: View {
    let f: FormCorreccion
    let vm: RegistrosViewModel
    private let tipos: [TipoMarcaje] = [.entrada, .inicioDescanso, .finDescanso, .salida]

    var body: some View {
        NavigationStack {
            Form {
                // El error va arriba: abajo quedaría fuera de la vista con el teclado o en pantallas chicas.
                if let e = f.error {
                    Section { MensajeError(texto: e) }.listRowInsets(EdgeInsets()).listRowBackground(Color.clear)
                }
                Section {
                    Text(TextosRegistrosKt.CORRECCION_EXPLICACION)
                        .font(.ac(.callout)).foregroundStyle(Color.acTexto3)
                }
                Section(TextosRegistrosKt.CORRECCION_REGISTRO) {
                    Picker(TextosRegistrosKt.CORRECCION_REGISTRO, selection: Binding(get: { f.tipo }, set: { vm.cambiarTipo(tipo: $0) })) {
                        ForEach(tipos, id: \.self) { Text($0.texto).tag($0) }
                    }
                    .pickerStyle(.inline)
                    .labelsHidden()
                }
                Section {
                    DatePicker(
                        TextosRegistrosKt.CORRECCION_FECHA,
                        selection: Binding(get: { fechaDe(f.fecha) }, set: { vm.cambiarFecha(fecha: texto($0, "yyyy-MM-dd")) }),
                        in: fechaDe(f.fechaMinima)...fechaDe(f.fechaMaxima),
                        displayedComponents: .date
                    )
                    DatePicker(
                        TextosRegistrosKt.CORRECCION_HORA,
                        selection: Binding(
                            get: { horaDe(f.hora) },
                            set: { vm.cambiarHora(hora: texto($0, "HH:mm")) }
                        ),
                        displayedComponents: .hourAndMinute
                    )
                    .environment(\.timeZone, zona)
                }
                .environment(\.timeZone, zona)
                Section(TextosRegistrosKt.CORRECCION_MOTIVO) {
                    TextField(TextosRegistrosKt.CORRECCION_MOTIVO_EJEMPLO,
                              text: Binding(get: { f.motivo }, set: { vm.cambiarMotivo(motivo: $0) }), axis: .vertical)
                        .lineLimit(3...6)
                }
            }
            .disabled(f.enviando)
            // «Enviar» fijo abajo con el patrón lima (D9), siempre visible sobre el teclado.
            .safeAreaInset(edge: .bottom) {
                BotonPrincipal(texto: TextosRegistrosKt.CORRECCION_ENVIAR, cargando: f.enviando) { vm.enviarCorreccion() }
                    .accessibilityLabel(f.enviando ? TextosRegistrosKt.CORRECCION_ENVIANDO : TextosRegistrosKt.CORRECCION_ENVIAR)
                    .padding(.horizontal, Espacio.xl)
                    .padding(.vertical, Espacio.m)
                    .background(Color.acFondo)
            }
            .navigationTitle(f.titulo)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(TextosRegistrosKt.CORRECCION_CANCELAR) { vm.cerrarCorreccion() }.disabled(f.enviando) }
            }
            .tint(Color.acTexto)
        }
        // A medio envío no se cierra: la respuesta (o su error) debe llegar al formulario.
        .interactiveDismissDisabled(f.enviando)
    }

    /// La hora del formulario en su fecha (el ViewModel siempre trae una: la del marcaje o las 9:00).
    private func horaDe(_ hora: String) -> Date {
        let partes = hora.split(separator: ":").compactMap { Int($0) }
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = zona
        return cal.date(bySettingHour: partes.first ?? 9, minute: partes.count > 1 ? partes[1] : 0, second: 0, of: fechaDe(f.fecha)) ?? Date()
    }
}
