# kotlinx.serialization, Ktor, Koin y OkHttp traen sus propias reglas (consumer rules).
-dontwarn org.slf4j.**

# ML Kit (lector de QR de Play Services): instancia sus ComponentRegistrar por reflexión con el
# constructor vacío. Sin esta regla R8 lo quita y GmsBarcodeScanning.getClient truena (SP-06, A2).
-keep class * implements com.google.firebase.components.ComponentRegistrar { <init>(); }
-dontwarn org.osmdroid.**
