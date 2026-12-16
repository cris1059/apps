import SwiftUI
import ControlKit

/// «Mis actividades» en Hoy (C5, D4): las abiertas (hasta 3) con «Empezar» o «Enviar a revisión»,
/// y «Ver todas» en una hoja por estado. Sin actividades no ocupa espacio. Lógica en `ActividadesViewModel`.
struct TarjetaActividades: View {
    @ObservedObject var p: Pantalla<ActividadesViewModel, ActividadesUi>
    @State private var todas = false
    @State private var detalle: Int32?

    var body: some View {
        let ui = p.ui
        if ui.mostrarEnHoy {
            Tarjeta {
                VStack(alignment: .leading, spacing: Espacio.s) {
                    HStack(alignment: .center) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(TextosActividadesKt.TITULO_ACTIVIDADES).font(.ac(.headline, .semibold)).accessibilityAddTraits(.isHeader)
                            if let r = TextosActividadesKt.resumenActividades(lista: ui.actividades ?? []) {
                                Text(r).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                            }
                        }
                        Spacer(minLength: Espacio.s)
                        Button { todas = true } label: {
                            Text(TextosActividadesKt.VER_TODAS_ACTIVIDADES).font(.ac(.subheadline, .semibold)).frame(minHeight: Altura.tactil)
                        }
                        .buttonStyle(EstiloEnlaceAC())
                    }
                    if let e = ui.error { AvisoTono(t: TextoConTono(texto: e, tono: .error)) }
                    if ui.enHoy.isEmpty {
                        Text(TextosActividadesKt.SIN_ACTIVIDADES_PENDIENTES).font(.ac(.body, .semibold))
                        Text(TextosActividadesKt.SIN_ACTIVIDADES_AYUDA).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                    }
                    ForEach(Array(ui.enHoy.enumerated()), id: \.element.id) { i, a in
                        if i > 0 { Divider() }
                        FilaActividad(a: a, ui: ui, alAvanzar: { p.vm.avanzar(id: $0) }, alAbrir: { detalle = a.id })
                    }
                }
                .padding(.vertical, Espacio.xs)
            }
            .sheet(isPresented: $todas) {
                HojaTodasActividades(p: p, alAbrir: { id in todas = false; detalle = id })
            }
            .sheet(isPresented: Binding(get: { detalle != nil }, set: { if !$0 { detalle = nil } })) {
                if let id = detalle, let a = (p.ui.actividades ?? []).first(where: { $0.id == id }) {
                    HojaDetalleActividad(a: a, p: p)
                }
            }
        }
    }
}

/// Una actividad: título, estado, prioridad y fecha (tocarla abre el detalle) y su acción.
private struct FilaActividad: View {
    let a: Actividad
    let ui: ActividadesUi
    let alAvanzar: (Int32) -> Void
    let alAbrir: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: Espacio.s) {
            Button(action: alAbrir) {
                VStack(alignment: .leading, spacing: Espacio.xs) {
                    Text(a.titulo).font(.ac(.body, .semibold)).foregroundStyle(Color.acTexto).multilineTextAlignment(.leading)
                    Insignias(a: a)
                    if let f = TextosActividadesKt.textoFechaLimite(a: a) { FechaLimite(t: f) }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.vertical, Espacio.xs)
                .contentShape(Rectangle())
            }
            .buttonStyle(EstiloFilaAC())
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(TextosActividadesKt.etiquetaActividad(a: a))
            .accessibilityAddTraits(.isButton)
            AccionActividad(a: a, ui: ui, alAvanzar: alAvanzar)
        }
    }
}

private struct Insignias: View {
    let a: Actividad
    var body: some View {
        HStack(spacing: Espacio.s) {
            Etiqueta(t: TextosActividadesKt.insigniaEstado(estado: a.estadoActividad))
            Etiqueta(t: TextosActividadesKt.insigniaPrioridad(prioridad: a.prioridad))
        }
    }
}

private struct FechaLimite: View {
    let t: TextoConTono
    var body: some View {
        let aviso = t.tono == .aviso
        Text(t.texto)
            .font(.ac(.footnote, aviso ? .semibold : .regular))
            .foregroundStyle(aviso ? colores(.aviso).texto : Color.acTexto3)
    }
}

/// «Empezar» / «Enviar a revisión» a todo el ancho, o por qué ya no se puede avanzar.
private struct AccionActividad: View {
    let a: Actividad
    let ui: ActividadesUi
    let alAvanzar: (Int32) -> Void

    var body: some View {
        if let siguiente = a.siguiente {
            let ocupada = ui.cambiando != nil
            Button { alAvanzar(a.id) } label: {
                HStack(spacing: Espacio.s) {
                    if ui.cambiando?.int32Value == a.id { ProgressView() }
                    Text(TextosActividadesKt.textoAvanzar(siguiente: siguiente)).font(.ac(.body, .semibold))
                }
                .frame(maxWidth: .infinity, minHeight: Altura.tactil)
            }
            .buttonStyle(EstiloBotonAC(variante: .secundario))
            .disabled(ocupada)
        } else if let t = TextosActividadesKt.textoSinAccion(a: a) {
            Text(t).font(.ac(.footnote))
                .foregroundStyle(a.estadoActividad == .completada ? colores(.ok).texto : Color.acTexto3)
        }
    }
}

private struct HojaTodasActividades: View {
    @ObservedObject var p: Pantalla<ActividadesViewModel, ActividadesUi>
    let alAbrir: (Int32) -> Void
    @Environment(\.dismiss) private var cerrar

    var body: some View {
        let ui = p.ui
        ScrollView {
            VStack(alignment: .leading, spacing: Espacio.m) {
                Text(TextosActividadesKt.TITULO_ACTIVIDADES).font(.ac(.title2, .bold)).accessibilityAddTraits(.isHeader)
                if let e = ui.error { AvisoTono(t: TextoConTono(texto: e, tono: .error)) }
                ForEach(ui.grupos, id: \.estado) { g in
                    Text("\(g.estado.texto) · \(g.actividades.count)")
                        .font(.ac(.subheadline, .semibold)).foregroundStyle(Color.acTexto3)
                        .padding(.top, Espacio.s)
                        .accessibilityAddTraits(.isHeader)
                    Tarjeta {
                        VStack(alignment: .leading, spacing: Espacio.s) {
                            ForEach(Array(g.actividades.enumerated()), id: \.element.id) { i, a in
                                if i > 0 { Divider() }
                                FilaActividad(a: a, ui: ui, alAvanzar: { p.vm.avanzar(id: $0) }, alAbrir: { alAbrir(a.id) })
                            }
                        }
                        .padding(.vertical, Espacio.xs)
                    }
                }
                Button { cerrar() } label: {
                    Text(TextosActividadesKt.CERRAR_ACTIVIDADES).frame(maxWidth: .infinity, minHeight: Altura.tactil)
                }
                .buttonStyle(EstiloEnlaceAC())
            }
            .padding(Espacio.xl)
        }
        .background(Color.acFondo)
        .presentationDetents([.large])
    }
}

private struct HojaDetalleActividad: View {
    let a: Actividad
    @ObservedObject var p: Pantalla<ActividadesViewModel, ActividadesUi>
    @Environment(\.dismiss) private var cerrar

    var body: some View {
        // La versión más nueva (cambia de estado mientras la hoja está abierta).
        let actual = (p.ui.actividades ?? []).first(where: { $0.id == a.id }) ?? a
        ScrollView {
            VStack(alignment: .leading, spacing: Espacio.m) {
                Text(actual.titulo).font(.ac(.title2, .bold)).accessibilityAddTraits(.isHeader)
                Insignias(a: actual)
                if let d = actual.descripcion, !d.isEmpty { Text(d).font(.ac(.body)) }
                Text(TextosActividadesKt.textoAsignada(a: actual)).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                if let f = TextosActividadesKt.textoFechaLimite(a: actual) { FechaLimite(t: f) }
                if let e = p.ui.error { AvisoTono(t: TextoConTono(texto: e, tono: .error)) }
                AccionActividad(a: actual, ui: p.ui, alAvanzar: { p.vm.avanzar(id: $0) })
                    .padding(.top, Espacio.s)
                Button { cerrar() } label: {
                    Text(TextosActividadesKt.CERRAR_ACTIVIDADES).frame(maxWidth: .infinity, minHeight: Altura.tactil)
                }
                .buttonStyle(EstiloEnlaceAC())
            }
            .padding(Espacio.xl)
        }
        .presentationDetents([.medium, .large])
    }
}
