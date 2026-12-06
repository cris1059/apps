import SwiftUI
import ControlKit

/// Pestaña Registros (SP-04): jornadas por periodos de 14 días, correcciones y «Pedir una corrección».
/// Toda la lógica está en `RegistrosViewModel` (compartido con Android).
struct RegistrosView: View {
    @StateObject private var p = Pantalla(ControlViewModels.shared.registros()) { $0.ui }
    @Environment(\.scenePhase) private var fase

    var body: some View {
        let ui = p.ui
        ScrollView {
            VStack(alignment: .leading, spacing: Espacio.l) {
                BotonPrincipal(texto: "Pedir una corrección") { p.vm.abrirCorreccion(marcaje: nil) }
                if let aviso = ui.aviso { AvisoTono(t: aviso) }

                HStack {
                    Button { p.vm.anterior() } label: { Image(systemName: "chevron.left").frame(width: 44, height: 44) }
                        .accessibilityLabel("Periodo anterior")
                    VStack(spacing: 2) {
                        Text(ui.rango).fontWeight(.semibold)
                        if let r = ui.resumenPeriodo { Text(r).font(.footnote).foregroundStyle(Color.acTexto3) }
                    }
                    .frame(maxWidth: .infinity)
                    Button { p.vm.siguiente() } label: { Image(systemName: "chevron.right").frame(width: 44, height: 44) }
                        .disabled(ui.enHoy)
                        .accessibilityLabel("Periodo siguiente")
                }
                .foregroundStyle(Color.acTexto)

                if !ui.correcciones.isEmpty {
                    Text("Mis correcciones").font(.headline).accessibilityAddTraits(.isHeader)
                    Tarjeta {
                        ForEach(Array(ui.correcciones.prefix(8).enumerated()), id: \.offset) { i, c in
                            if i > 0 { Divider() }
                            FilaCorreccion(c: c)
                        }
                    }
                }

                if let datos = ui.datos {
                    if datos.jornadas.isEmpty {
                        Tarjeta { Text("Sin registros en estas fechas").fontWeight(.semibold).padding(.vertical, Espacio.m) }
                    } else {
                        ForEach(Array(datos.jornadas.enumerated()), id: \.offset) { _, j in
                            TarjetaJornada(j: j) { p.vm.abrirCorreccion(marcaje: $0) }
                        }
                    }
                } else if let error = ui.errorCarga {
                    AvisoTono(t: TextoConTono(texto: error, tono: .error))
                    Button("Reintentar", action: p.vm.reintentar).buttonStyle(.bordered)
                } else {
                    HStack(spacing: Espacio.m) { ProgressView(); Text("Cargando…").foregroundStyle(Color.acTexto3) }
                }
            }
            .padding(Espacio.xl)
        }
        .background(Color.acFondo)
        .navigationTitle("Mis registros")
        .refreshable { p.vm.cargar() }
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
                Text("\(c.tipo.texto) · \(TextosRegistrosKt.fechaCorta(fecha: c.fechaLocal)) \(c.horaLocal)").fontWeight(.medium)
                Spacer()
                Etiqueta(t: TextoConTono(texto: c.estado.texto, tono: c.estado.tono))
            }
            Text(c.motivo).font(.footnote).foregroundStyle(Color.acTexto3).lineLimit(2)
            if let r = c.comentario { Text("Respuesta: \(r)").font(.footnote) }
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
                Text(TextosRegistrosKt.fechaCorta(fecha: j.fecha).capitalizandoPrimera).fontWeight(.bold).accessibilityAddTraits(.isHeader)
                Text(TextosRegistrosKt.textoJornada(j: j)).font(.callout).foregroundStyle(Color.acTexto3)
                let etiquetas = TextosRegistrosKt.etiquetasJornada(j: j)
                if !etiquetas.isEmpty {
                    HStack { ForEach(Array(etiquetas.enumerated()), id: \.offset) { _, e in Etiqueta(t: e) } }
                }
            }
            .padding(.vertical, Espacio.s)
            Divider()
            ForEach(Array(j.marcajes.enumerated()), id: \.offset) { _, m in
                Registro(m: m) {
                    if m.metodo != "correccion" {
                        Button { alCorregir(m) } label: { Image(systemName: "pencil").frame(width: 44, height: 44) }
                            .foregroundStyle(Color.acTexto3)
                            .accessibilityLabel("Corregir \(m.tipo.texto.lowercased()) de las \(m.horaLocal)")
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
                    Text("Tu administrador la revisa. Si la aprueba, el registro queda con la hora correcta y el original se conserva.")
                        .font(.callout).foregroundStyle(Color.acTexto3)
                }
                Section("Registro") {
                    Picker("Registro", selection: Binding(get: { f.tipo }, set: { vm.cambiarTipo(tipo: $0) })) {
                        ForEach(tipos, id: \.self) { Text($0.texto).tag($0) }
                    }
                    .pickerStyle(.inline)
                    .labelsHidden()
                }
                Section {
                    DatePicker(
                        "Fecha",
                        selection: Binding(get: { fechaDe(f.fecha) }, set: { vm.cambiarFecha(fecha: texto($0, "yyyy-MM-dd")) }),
                        in: fechaDe(f.fechaMinima)...fechaDe(f.fechaMaxima),
                        displayedComponents: .date
                    )
                    DatePicker(
                        "Hora correcta",
                        selection: Binding(
                            get: { horaDe(f.hora) },
                            set: { vm.cambiarHora(hora: texto($0, "HH:mm")) }
                        ),
                        displayedComponents: .hourAndMinute
                    )
                    .environment(\.timeZone, zona)
                    if f.hora.isEmpty {
                        Text("Elige la hora correcta.").font(.footnote).foregroundStyle(Color.acTexto3)
                    }
                }
                .environment(\.timeZone, zona)
                Section("¿Qué pasó?") {
                    TextField("Ej. Llegué a las 8:58 pero no tenía señal para marcar.",
                              text: Binding(get: { f.motivo }, set: { vm.cambiarMotivo(motivo: $0) }), axis: .vertical)
                        .lineLimit(3...6)
                }
            }
            .navigationTitle(f.titulo)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancelar") { vm.cerrarCorreccion() } }
                ToolbarItem(placement: .confirmationAction) {
                    if f.enviando { ProgressView() } else { Button("Enviar") { vm.enviarCorreccion() }.fontWeight(.semibold) }
                }
            }
            .tint(Color.acTexto)
        }
    }

    /// La hora elegida en la fecha del formulario; sin hora, las 9:00.
    private func horaDe(_ hora: String) -> Date {
        let partes = hora.split(separator: ":").compactMap { Int($0) }
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = zona
        return cal.date(bySettingHour: partes.first ?? 9, minute: partes.count > 1 ? partes[1] : 0, second: 0, of: fechaDe(f.fecha)) ?? Date()
    }
}
