import MapKit
import SwiftUI
import ControlKit

/// Detalle de un marcaje en una hoja (C3), como `VerUbicacion.jsx`: el mapa con el punto y la geocerca,
/// lugar, estado, distancia, coordenadas con precisión y notas; «Abrir en Mapas» y «Listo» fijos abajo.
/// `lugar` es el de Hoy: da la geocerca cuando el marcaje no la trae.
struct HojaDetalleMarcaje: View {
    let m: Marcaje
    var lugar: Lugar? = nil
    /// Lo abre quien administra desde Equipo (P27): «Distancia a la zona», no «a tu zona».
    var deOtraPersona = false
    @Environment(\.dismiss) private var cerrar
    @Environment(\.openURL) private var abrir

    var body: some View {
        let d = UbicacionMapaKt.detalleUbicacion(m: m, lugar: lugar, deOtraPersona: deOtraPersona)
        let lat = d.latitud?.doubleValue
        let lng = d.longitud?.doubleValue
        VStack(spacing: 0) {
            ScrollView {
                VStack(alignment: .leading, spacing: Espacio.m) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(TextosUbicacionKt.tituloDetalleMarcaje(m: m, de24: usa24Horas))
                            .font(.ac(.title2, .bold))
                            .accessibilityAddTraits(.isHeader)
                        Text(TextosUbicacionKt.subtituloDetalleMarcaje(m: m)).foregroundStyle(Color.acTexto3)
                    }
                    if let lat, let lng {
                        MapaUbicacion(
                            punto: CLLocationCoordinate2D(latitude: lat, longitude: lng),
                            colorPunto: colorPuntoMarcaje(m.estado),
                            circulos: d.circulos,
                            etiqueta: d.etiquetaMapa,
                            alto: MedidasMapa.altoDetalle
                        )
                    } else {
                        Nota(texto: d.sinMapa)
                    }
                    if let nota = d.notaAproximada { AvisoTono(t: TextoConTono(texto: nota, tono: .aviso)) }
                    VStack(alignment: .leading, spacing: 0) {
                        ForEach(Array(d.datos.enumerated()), id: \.offset) { _, dato in
                            Dato(etiqueta: dato.etiqueta, valor: dato.valor)
                        }
                    }
                    ForEach(Array(TextosJornadaKt.notasMarcaje(m: m, de24: usa24Horas, zona: TextosRegistrosKt.ZONA_EMPRESA).enumerated()), id: \.offset) { _, n in
                        Nota(texto: n)
                    }
                }
                .padding(Espacio.xl)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            // Botones fijos abajo, fuera del scroll.
            HStack(spacing: Espacio.m) {
                if let lat, let lng {
                    Button {
                        if let url = URL(string: UbicacionMapaKt.enlaceAppleMaps(latitud: lat, longitud: lng, etiqueta: m.lugar)) { abrir(url) }
                    } label: {
                        Text(TextosUbicacionKt.DETALLE_ABRIR_MAPAS).font(.ac(.body, .semibold)).frame(maxWidth: .infinity, minHeight: Altura.boton)
                    }
                    .buttonStyle(EstiloBotonAC(variante: .secundario))
                }
                Button { cerrar() } label: {
                    Text(TextosUbicacionKt.DETALLE_LISTO).font(.ac(.body, .semibold)).frame(maxWidth: .infinity, minHeight: Altura.boton)
                }
                .buttonStyle(EstiloBotonAC(variante: .principal))
            }
            .padding(.horizontal, Espacio.xl)
            .padding(.vertical, Espacio.m)
        }
        .background(Color.acFondo)
        .presentationDragIndicator(.visible)
        .presentationCornerRadius(Radio.hoja)
    }
}
