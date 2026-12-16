import SwiftUI
import ControlKit

struct PerfilView: View {
    let perfil: Perfil
    @ObservedObject var p: Pantalla<PerfilViewModel, KotlinBoolean>
    let alCambiarContrasena: () -> Void
    /// Resultado de cambiar la contraseña: se muestra al volver y se descarta al salir de Perfil.
    @StateObject private var aviso: ObservadoOpcional<String>
    @State private var error: String?
    @State private var pin = false
    /// Hoja de dos pasos (C2): `nil` cerrada; `true` activar; `false` desactivar.
    @State private var dosPasos: Bool?
    /// Marcajes sin enviar: pregunta antes de salir (`PerfilViewModel.pedirCerrarSesion`).
    @StateObject private var confirmacion: ObservadoOpcional<ConfirmacionSalida>
    @StateObject private var comprobando: Observado<KotlinBoolean>
    /// Estilo del reloj de Hoy y barra de jornada (D8).
    @StateObject private var reloj: Observado<PreferenciaReloj>

    init(perfil: Perfil, p: Pantalla<PerfilViewModel, KotlinBoolean>, alCambiarContrasena: @escaping () -> Void) {
        self.perfil = perfil
        self.p = p
        self.alCambiarContrasena = alCambiarContrasena
        _aviso = StateObject(wrappedValue: ObservadoOpcional(p.vm.aviso))
        _confirmacion = StateObject(wrappedValue: ObservadoOpcional(p.vm.confirmacionSalida))
        _comprobando = StateObject(wrappedValue: Observado(p.vm.comprobandoSalida))
        _reloj = StateObject(wrappedValue: Observado(p.vm.reloj))
    }

    var body: some View {
        let u = perfil.usuario
        ScrollView {
            VStack(alignment: .leading, spacing: Espacio.l) {
                if let texto = aviso.valor { AvisoTono(t: TextoConTono(texto: texto, tono: .ok)) }
                SeccionPerfil(texto: TextosPerfilKt.PERFIL_SECCION_CUENTA)
                Tarjeta {
                    Dato(etiqueta: TextosPerfilKt.ETIQUETA_NOMBRE, valor: u.nombre)
                    if let c = u.correo { Dato(etiqueta: TextosSesionKt.ETIQUETA_CORREO, valor: c) }
                    Dato(etiqueta: TextosPerfilKt.ETIQUETA_ROL, valor: TextosPerfilKt.nombreRol(rol: u.rol))
                    if let pu = u.puesto { Dato(etiqueta: TextosPerfilKt.ETIQUETA_PUESTO, valor: pu) }
                    if let n = u.numeroEmpleado { Dato(etiqueta: TextosPerfilKt.ETIQUETA_NUMERO_EMPLEADO, valor: n) }
                    Dato(etiqueta: TextosPerfilKt.ETIQUETA_EMPRESA, valor: perfil.empresa.nombre)
                }
                // Seguridad: contraseña, verificación en dos pasos (C2), PIN del kiosco y biometría.
                SeccionPerfil(texto: TextosPerfilKt.PERFIL_SECCION_SEGURIDAD)
                Tarjeta {
                    FilaPerfil(texto: TextosPerfilKt.FILA_CAMBIAR_CONTRASENA, alPulsar: alCambiarContrasena)
                    Divider()
                    FilaPerfil(texto: TextosSeguridadKt.FILA_DOS_PASOS, valor: TextosSeguridadKt.estadoDosPasos(activa: u.dosPasosActivo)) {
                        dosPasos = !u.dosPasosActivo
                    }
                    Divider()
                    if u.registraJornada {
                        FilaPerfil(texto: TextosPerfilKt.FILA_PIN_KIOSCO) { pin = true }
                        Divider()
                    }
                    if Biometria.disponible {
                        Toggle(isOn: Binding(get: { p.ui.boolValue }, set: cambiar)) {
                            VStack(alignment: .leading) {
                                Text(TextosPerfilKt.ETIQUETA_BIOMETRIA)
                                Text(TextosPerfilKt.AYUDA_BIOMETRIA).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                            }
                        }
                        .tint(Color.acNegro)
                        .padding(.vertical, Espacio.s)
                        .frame(minHeight: Altura.tactil)
                    } else {
                        Text(TextosPerfilKt.TEXTO_SIN_BIOMETRIA)
                            .font(.ac(.footnote)).foregroundStyle(Color.acTexto3).padding(.vertical, Espacio.s)
                    }
                }
                MensajeError(texto: error)
                // Apariencia (D8): estilo del reloj de Hoy y barra de jornada. Solo si registra jornada (si no, Hoy no tiene reloj).
                if u.registraJornada {
                    SeccionPerfil(texto: RelojKt.PERFIL_SECCION_APARIENCIA)
                    Tarjeta {
                        Picker(selection: Binding(get: { reloj.valor.estilo }, set: { p.vm.cambiarEstiloReloj(estilo: $0) })) {
                            ForEach(EstiloReloj.allCases, id: \.self) { e in
                                Text(e.nombre).tag(e)
                            }
                        } label: {
                            VStack(alignment: .leading) {
                                Text(RelojKt.ETIQUETA_ESTILO_RELOJ)
                                Text(reloj.valor.estilo.descripcion).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                            }
                        }
                        .pickerStyle(.navigationLink)
                        .tint(Color.acTexto)
                        .padding(.vertical, Espacio.s)
                        .frame(minHeight: Altura.tactil)
                        Divider()
                        Toggle(isOn: Binding(get: { reloj.valor.barra }, set: { p.vm.cambiarBarraJornada(visible: $0) })) {
                            VStack(alignment: .leading) {
                                Text(RelojKt.ETIQUETA_BARRA_JORNADA)
                                Text(RelojKt.AYUDA_BARRA_JORNADA).font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                            }
                        }
                        .tint(Color.acNegro)
                        .padding(.vertical, Espacio.s)
                        .frame(minHeight: Altura.tactil)
                    }
                }
                // Permisos del equipo (C7): ubicación para marcar y cámara para el QR del kiosco.
                if u.registraJornada {
                    SeccionPerfil(texto: TextosSeguridadKt.PERFIL_SECCION_PERMISOS)
                    Tarjeta { PermisosView() }
                }
                SeccionPerfil(texto: TextosPerfilKt.PERFIL_SECCION_LEGAL)
                EnlacesLegales()
                Text("Versión \(version)").font(.ac(.footnote)).foregroundStyle(Color.acTexto3)
                    .frame(maxWidth: .infinity)
                // Cerrar sesión al final (B4).
                Button(action: p.vm.pedirCerrarSesion) {
                    Text(TextosPerfilKt.BOTON_CERRAR_SESION).frame(maxWidth: .infinity, minHeight: Altura.boton)
                }
                .buttonStyle(EstiloBotonAC(variante: .secundario))
                .disabled(comprobando.valor.boolValue)
            }
            .padding(Espacio.xl)
            .entradaPantalla()
        }
        .background(Color.acFondo)
        .navigationTitle(TextosPerfilKt.TITULO_PERFIL)
        .onDisappear { p.vm.descartarAviso() }
        .alert(
            confirmacion.valor?.titulo ?? "",
            isPresented: Binding(get: { confirmacion.valor != nil }, set: { if !$0 { p.vm.cancelarSalida() } }),
            presenting: confirmacion.valor
        ) { c in
            Button(c.confirmar, role: .destructive) { p.vm.confirmarSalida() }
            Button(c.cancelar, role: .cancel) { p.vm.cancelarSalida() }
        } message: { c in
            Text(c.texto)
        }
        .sheet(isPresented: Binding(get: { dosPasos != nil }, set: { if !$0 { dosPasos = nil } })) {
            DosPasosCuentaView(activar: dosPasos ?? true)
        }
        .sheet(isPresented: $pin) {
            PinView(sinContrasena: u.conContrasena?.boolValue == false, alCrearContrasena: {
                pin = false
                alCambiarContrasena()
            })
        }
    }

    /// Para activarlo se confirma primero que funciona en este equipo.
    private func cambiar(_ activar: Bool) {
        error = nil
        guard activar else { p.vm.cambiarBiometria(activa: false); return }
        Task {
            let r = await Biometria.pedir(TextosPerfilKt.TITULO_ACTIVAR_BIOMETRIA)
            if r.ok { p.vm.cambiarBiometria(activa: true) } else { error = r.error }
        }
    }

    private var version: String {
        let i = Bundle.main.infoDictionary
        return "\(i?["CFBundleShortVersionString"] as? String ?? "") · \(i?["AMBIENTE"] as? String ?? "")"
    }
}

/// Fila tocable de Perfil con su valor opcional a la derecha («Activada») y flecha (E9). Fondo lima suave al presionar (D9).
private struct FilaPerfil: View {
    let texto: String
    var valor: String?
    let alPulsar: () -> Void
    var body: some View {
        Button(action: alPulsar) {
            HStack {
                Text(texto)
                Spacer()
                if let valor { Text(valor).foregroundStyle(Color.acTexto3) }
                // E9: la flecha dice que la fila abre algo (decorativa).
                Image(systemName: "chevron.right")
                    .font(.ac(.footnote, .semibold))
                    .foregroundStyle(Color.acTexto3)
                    .accessibilityHidden(true)
            }
            .frame(maxWidth: .infinity, minHeight: Altura.tactil, alignment: .leading)
            .padding(.vertical, Espacio.s)
            .contentShape(Rectangle())
        }
        .buttonStyle(EstiloFilaAC())
        .foregroundStyle(Color.acTexto)
        .accessibilityElement(children: .combine)
    }
}

/// Encabezado de una sección de Perfil (B4).
private struct SeccionPerfil: View {
    let texto: String
    var body: some View {
        Text(texto).font(.ac(.subheadline, .semibold)).foregroundStyle(Color.acTexto3)
            .padding(.top, Espacio.s)
            .accessibilityAddTraits(.isHeader)
    }
}
