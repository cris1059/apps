import SwiftUI
import ControlKit

/// Pestaña Registros (SP-04): jornadas por periodos de 14 días, correcciones y «Pedir una corrección».
/// Toda la lógica está en `RegistrosViewModel` (compartido con Android).
struct RegistrosView: View {
    /// Lo crea `InicioView`: así Hoy puede abrir la hoja de corrección de un marcaje rechazado.
    @ObservedObject var p: Pantalla<RegistrosViewModel, RegistrosUi>
    @Environment(\.scenePhase) private var fase

    var body: some View {
        let ui = p.ui
        ScrollView {
            VStack(alignment: .leading, spacing: Espacio.l) {
                BotonPrincipal(texto: TextosRegistrosKt.BOTON_PEDIR_CORRECCION) { p.vm.abrirCorreccion(marcaje: nil) }
                if let aviso = ui.aviso { AvisoTono(t: aviso) }

                HStack {
                    Button { p.vm.anterior() } label: { Image(systemName: "chevron.left").frame(width: Altura.tactil, height: Altura.tactil) }
                        .accessibilityLabel(TextosRegistrosKt.PERIODO_ANTERIOR)
                    VStack(spacing: 2) {
                        Text(ui.rango).font(.ac(.body, .semibold))
                        if let r = ui.resumenPeriodo { Text(r).font(.ac(.footnote)).foregroundStyle(Color.acTexto3) }
                    }
                    .frame(maxWidth: .infinity)
                    Button { p.vm.siguiente() } label: { Image(systemName: "chevron.right").frame(width: Altura.tactil, height: Altura.tactil) }
                        .disabled(ui.enHoy)
                        .accessibilityLabel(TextosRegistrosKt.PERIODO_SIGUIENTE)
                }
                .foregroundStyle(Color.acTexto)

                // La recarga falló con datos en pantalla: el error va encima de ellos.
                if ui.datos != nil, let e = ui.errorRecarga { MensajeError(texto: e) }

                if !ui.correcciones.isEmpty {
                    Text(TextosRegistrosKt.MIS_CORRECCIONES).font(.ac(.headline, .semibold)).accessibilityAddTraits(.isHeader)
                    Tarjeta {
                        ForEach(Array(ui.correcciones.prefix(8).enumerated()), id: \.offset) { i, c in
                            if i > 0 { Divider() }
                            FilaCorreccion(c: c)
                        }
                    }
                }

                if let datos = ui.datos {
                    if datos.jornadas.isEmpty {
                        Tarjeta { Text(TextosRegistrosKt.SIN_REGISTROS).font(.ac(.body, .semibold)).padding(.vertical, Espacio.m) }
                    } else {
                        ForEach(Array(datos.jornadas.enumerated()), id: \.offset) { _, j in
                            TarjetaJornada(j: j) { p.vm.abrirCorreccion(marcaje: $0) }
                        }
                    }
                    // Rechazados por quien administra (C8): fuera de las jornadas, con su motivo y la acción de corregir.
                    if !datos.rechazados.isEmpty { ListaRechazados(rechazados: datos.rechazados) { p.vm.abrirCorreccion(marcaje: $0) } }
                } else if let error = ui.errorCarga {
                    AvisoTono(t: TextoConTono(texto: error, tono: .error))
                    BotonReintentar(alPulsar: p.vm.reintentar)
                } else {
                    HStack(spacing: Espacio.m) { ProgressView(); Text(TextosRegistrosKt.CARGANDO_REGISTROS).foregroundStyle(Color.acTexto3) }
                }
            }
            .padding(Espacio.xl)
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
    var body: some View {
        Tarjeta {
            VStack(alignment: .leading, spacing: 4) {
                Text(TextosRegistrosKt.fechaCorta(fecha: j.fecha).capitalizandoPrimera).font(.ac(.body, .bold)).accessibilityAddTraits(.isHeader)
                Text(TextosRegistrosKt.textoJornada(j: j, de24: usa24Horas)).font(.ac(.callout)).foregroundStyle(Color.acTexto3)
                let etiquetas = TextosRegistrosKt.etiquetasJornada(j: j)
                if !etiquetas.isEmpty {
                    HStack { ForEach(Array(etiquetas.enumerated()), id: \.offset) { _, e in Etiqueta(t: e) } }
                }
            }
            .padding(.vertical, Espacio.s)
            Divider()
            ForEach(Array(j.marcajes.enumerated()), id: \.offset) { _, m in
                Registro(m: m) {
                    // Más de 31 días: el servidor ya no acepta la corrección, así que no se ofrece.
                    if TextosRegistrosKt.esCorregible(m: m, ahoraMs: Int64(Date().timeIntervalSince1970 * 1000)) {
                        Button { alCorregir(m) } label: { Image(systemName: "pencil").frame(width: Altura.tactil, height: Altura.tactil) }
                            .foregroundStyle(Color.acTexto3)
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
            .navigationTitle(f.titulo)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button(TextosRegistrosKt.CORRECCION_CANCELAR) { vm.cerrarCorreccion() }.disabled(f.enviando) }
                ToolbarItem(placement: .confirmationAction) {
                    if f.enviando {
                        ProgressView().accessibilityLabel(TextosRegistrosKt.CORRECCION_ENVIANDO)
                    } else {
                        Button(TextosRegistrosKt.CORRECCION_ENVIAR) { vm.enviarCorreccion() }.font(.ac(.body, .semibold))
                    }
                }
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
