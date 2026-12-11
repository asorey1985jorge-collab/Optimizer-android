# Storage Optimizer (Android)

Primera versión: escanea fotos y videos del teléfono, muestra duplicados (por contenido) y archivos de 100 MB o más. **No borra nada todavía.**

## Cómo abrirlo

1. Abrí la carpeta `storage-optimizer-android` en Android Studio (Ladybug o más nueva).
2. Dejá que sincronice Gradle. Si pide generar el wrapper, aceptá.
3. Conectá tu teléfono con depuración USB activada, o usá un emulador con Android 8.0 o superior.
4. Presioná Run.

## Antes de publicar

- Cambiá `com.example.storageoptimizer` por tu namespace en `app/build.gradle.kts` y en la carpeta de paquete.
- El escaneo de Descargas y otras carpetas todavía no está incluido. La próxima versión lo agrega con el Storage Access Framework.
- Con acceso parcial a fotos (Android 14 y posteriores), la app solo ve las fotos que el usuario eligió.

## Próximos pasos

1. Escaneo de Descargas y documentos con selector de carpeta.
2. Vista previa de cada duplicado y selección manual.
3. Borrado con confirmación del sistema (`MediaStore.createDeleteRequest`).
4. Pantalla de almacenamiento por app, con acceso directo a ajustes para borrar caché.
