import MapKit
import SwiftUI
import ControlKit

/// Mapa de «Mi ubicación» (C1) y del detalle de un marcaje (C3) con MapKit.
/// Es fijo: no se arrastra ni hace zoom, así el scroll de la pestaña o de la hoja no se pelea con él.
/// Para moverse está «Abrir en Mapas». Colores y medidas de `MapaAC` (tokens).
struct MapaUbicacion: View {
    let punto: CLLocationCoordinate2D?
    let colorPunto: Color
    let circulos: [CirculoMapa]
    let etiqueta: String
    let alto: CGFloat

    var body: some View {
        Map(position: .constant(.region(region)), interactionModes: []) {
            ForEach(Array(circulos.enumerated()), id: \.offset) { _, c in
                let color = c.esGeocerca ? ColoresMapa.geocerca : ColoresMapa.precision
                MapCircle(center: CLLocationCoordinate2D(latitude: c.latitud, longitude: c.longitud), radius: c.radio)
                    .foregroundStyle(color.opacity(ColoresMapa.relleno))
                    .stroke(color.opacity(ColoresMapa.trazo), lineWidth: MedidasMapa.trazo)
            }
            if let punto {
                Annotation("", coordinate: punto, anchor: .center) {
                    Circle()
                        .fill(colorPunto)
                        .frame(width: MedidasMapa.radioPunto * 2, height: MedidasMapa.radioPunto * 2)
                        .overlay(Circle().stroke(ColoresMapa.bordePunto, lineWidth: MedidasMapa.bordePunto))
                }
                .annotationTitles(.hidden)
            }
        }
        .mapControls {}
        .frame(height: alto)
        .clipShape(RoundedRectangle(cornerRadius: Radio.medio, style: .continuous))
        .allowsHitTesting(false)
        // Un solo elemento para VoiceOver: la distancia y si está dentro de la zona.
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(etiqueta)
    }

    /// Región que contiene los círculos y el punto, con aire alrededor.
    private var region: MKCoordinateRegion {
        var zonas = circulos.map { (lat: $0.latitud, lng: $0.longitud, radio: $0.radio) }
        if let punto { zonas.append((lat: punto.latitude, lng: punto.longitude, radio: MedidasMapa.radioMinimoEncuadre)) }
        guard !zonas.isEmpty else { return MKCoordinateRegion() }
        var norte = -90.0, sur = 90.0, este = -180.0, oeste = 180.0
        for z in zonas {
            let r = z.radio * MedidasMapa.margenEncuadre
            let dLat = r / metrosPorGrado
            let dLng = r / (metrosPorGrado * max(cos(z.lat * .pi / 180), 0.01))
            norte = max(norte, z.lat + dLat)
            sur = min(sur, z.lat - dLat)
            este = max(este, z.lng + dLng)
            oeste = min(oeste, z.lng - dLng)
        }
        return MKCoordinateRegion(
            center: CLLocationCoordinate2D(latitude: (norte + sur) / 2, longitude: (este + oeste) / 2),
            span: MKCoordinateSpan(latitudeDelta: norte - sur, longitudeDelta: este - oeste)
        )
    }
}

private let metrosPorGrado = 111_195.0

/// Color del punto de un marcaje según su estado, como `Mapa.jsx` de la web.
func colorPuntoMarcaje(_ estado: String) -> Color {
    switch estado {
    case "validado": ColoresMapa.puntoValidado
    case "fuera_de_zona": ColoresMapa.puntoFuera
    default: ColoresMapa.puntoNeutro
    }
}

/// Tarjeta «Lugar» con «Mi ubicación» (C1): dónde le toca marcar, la insignia de precisión, el mapa con mi punto,
/// la geocerca y la precisión, y si ya está dentro. Sin permiso se ve solo la geocerca, con la nota de que se
/// pedirá al marcar.
struct TarjetaLugar: View {
    let lugar: String
    let u: EstadoMiUbicacion?
    let leyendo: Bool

    var body: some View {
        Tarjeta {
            VStack(alignment: .leading, spacing: Espacio.s) {
                HStack(alignment: .center, spacing: Espacio.s) {
                    Dato(etiqueta: TextosHoyKt.HOY_ETIQUETA_LUGAR, valor: lugar)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    if let i = u?.insignia { Etiqueta(t: i) }
                }
                if let u, u.hayMapa {
                    MapaUbicacion(
                        punto: u.lectura.map { CLLocationCoordinate2D(latitude: $0.latitud, longitude: $0.longitud) },
                        colorPunto: ColoresMapa.puntoYo,
                        circulos: u.circulos,
                        etiqueta: u.etiquetaMapa,
                        alto: MedidasMapa.altoHoy
                    )
                }
                if let u {
                    if !leyendo {
                        Nota(texto: TextosUbicacionKt.UBICACION_SIN_PERMISO_MAPA)
                    } else if u.lectura == nil {
                        Nota(texto: TextosUbicacionKt.UBICACION_BUSCANDO)
                    }
                    if let a = u.aviso {
                        let color = a.tono == .neutro ? Color.acTexto3 : colores(a.tono).texto
                        Label {
                            Text(a.texto).font(.acEtiqueta())
                        } icon: {
                            Image(systemName: a.tono == .aviso ? "exclamationmark.triangle.fill" : "checkmark.circle.fill")
                                .accessibilityHidden(true)
                        }
                        .foregroundStyle(color)
                        .accessibilityElement(children: .combine)
                    }
                    if let nota = u.notaPrecision { AvisoTono(t: TextoConTono(texto: nota, tono: .aviso)) }
                }
                if leyendo {
                    Text(TextosUbicacionKt.UBICACION_PRIVACIDAD).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                }
            }
            .padding(.vertical, Espacio.xs)
        }
    }
}
