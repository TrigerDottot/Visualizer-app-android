# Visualizer App (Android)

Aplicación Android nativa en **Kotlin + Jetpack Compose** para crear videos musicales reactivos al audio (espectro, oscilador, kaleidoscopio, imagen de fondo con filtros/tramas y capas de texto) con exportación local a **MP4 (H.264 / AAC)** y proyectos portables `.vproj`.

## Funcionalidades principales

- **Motor de audio y análisis FFT**: Decodificación local con `MediaExtractor` + `MediaCodec`, reproducción por rango (`inicio` / `fin`), preescucha de los primeros 5s y últimos 10s, fundidos de entrada/salida y control de volumen independiente de la señal usada para el espectro.
- **Visualizadores multicapa**:
  - **Espectro**: Presets `Barras sólidas`, `Bloques`, `Puntos`, `Puntos finos`, `Línea`, `Área` y `Radial` con suavizado de subida/bajada, rango de frecuencias (Hz), espejo y degradados multi-parada.
  - **Oscilador**: Forma de onda temporal o magnitudes FFT con amplitud, grosor y muestras configurables.
  - **Kaleidoscopio**: Muestreo radial del fondo transformado/filtrado o geometría radial reactiva de respaldo.
- **Imagen de fondo y tramas**: Selección mediante Android Photo Picker, posición/escala/rotación/volteo, brillo/contraste/saturación/opacidad y tramas configurables (`Cuadrícula`, `Puntos`, `Líneas`).
- **Capas de texto**: Múltiples textos con fuentes locales, sombra, desenfoque, espaciado y reacción al ritmo del audio.
- **Proyectos `.vproj` y plantillas**: Guardado y apertura de archivos `.vproj` (ZIP portable con `project.json`, audio e imagen de fondo, y compatibilidad con archivos JSON heredados) además de plantillas sin audio.
- **Exportación MP4**: Renderizado determinista fuera del hilo de UI con `MediaCodec` (H.264 + AAC) y `MediaMuxer` en formatos `16:9`, `4:3` y `1:1` a `24`, `30` o `60 FPS`, con barra de progreso y cancelación segura.
