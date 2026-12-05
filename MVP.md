# MVP — Visualizer App

## 1. Propósito

El MVP debe demostrar un flujo completo y usable para crear un video visualizer de una canción en Linux x86_64. La prioridad es que el espectro sea profundo, estable y muy personalizable; las demás capas deben ser funcionales, pero no competir con él en amplitud.

## 2. Flujo mínimo completo

1. Abrir la aplicación en tema oscuro.
2. Crear un proyecto nuevo.
3. Elegir 16:9, 4:3 o 1:1.
4. Importar un archivo `.wav` o `.mp3`.
5. Ajustar inicio y fin del rango de audio.
6. Importar opcionalmente una imagen de fondo.
7. Configurar un preset de espectro.
8. Añadir una o varias capas de texto.
9. Previsualizar con play, pausa, detener, barra de progreso y pantalla completa.
10. Guardar el proyecto portable.
11. Exportar un MP4 H.264/AAC a 24, 30 o 60 FPS.
12. Reabrir el proyecto y conservar todos los ajustes y recursos.

## 3. Alcance incluido

### 3.1 Interfaz

- Tema oscuro.
- Panel de capas.
- Panel de propiedades.
- Área central de previsualización.
- Reproductor integrado.
- Nuevo, abrir, guardar y guardar como.
- Deshacer y rehacer globales.
- Mensajes visibles de error, progreso y confirmación.

### 3.2 Audio

- Una única pista por proyecto.
- `.wav` y `.mp3`.
- Drag & drop y selector de archivo.
- Inicio predeterminado en segundo cero.
- Fin predeterminado al final del audio.
- Edición del inicio y fin.
- Escucha desde el inicio del rango.
- Escucha desde el final del rango.
- Volumen de salida independiente de la señal usada por el espectro.
- Fundido de entrada y salida.

### 3.3 Espectro

El visualizador se compone de capas independientes. El MVP incluye tres tipos que pueden coexistir y editarse por separado:

- **Espectro**: analiza magnitudes FFT y admite los presets descritos abajo.
- **Oscilador**: dibuja una línea a partir de la forma de onda temporal o de magnitudes FFT; la fuente se selecciona por capa (`waveform` o `fft`).
- **Kaleidoscopio**: replica radialmente el fondo ya transformado y filtrado cuando existe; si no hay imagen de fondo disponible, usa una geometría radial reactiva al audio como respaldo.

Cada visualizador conserva su propio estado, nombre, transformación, estilo y controles específicos. Añadir, seleccionar, renombrar o editar una capa no modifica las demás.

Los tres presets de espectro deben estar disponibles desde el MVP:

- Barras.
- Puntos.
- Líneas.

Controles mínimos compartidos:

- Posición X/Y.
- Escala.
- Rotación e inclinación.
- Cantidad de elementos.
- Tamaño.
- Rango de frecuencias expresado en Hz.
- Sensibilidad como velocidad de respuesta del motor del espectro.
- Altura máxima independiente de la sensibilidad.
- Suavidad configurable al subir y al bajar, con 0 como respuesta muy suave y 1 como respuesta rápida.
- Opacidad.
- Color sólido.
- Degradado editable.
- Sombra.
- Difuminado.
- Orientación y distribución.

Los controles de transformación compartidos se aplican por capa: posición X/Y, escala, rotación e inclinación horizontal. Sus valores se conservan al cambiar de selección o guardar el proyecto.

El color puede ser sólido o un degradado. En modo degradado, las paradas se interpretan en el orden de la lista, se distribuyen uniformemente desde 0 hasta 1 y se renderizan según el ángulo configurado. Se pueden añadir y reordenar paradas, pero nunca eliminar la última pareja: una capa en modo degradado debe conservar al menos dos paradas.

El editor permite eliminar visualizadores, pero siempre debe quedar al menos una capa de visualizador. La acción de eliminar se deshabilita cuando la capa seleccionada es la última.

El diseño debe permitir cambiar de preset sin perder el estado global compatible. Las propiedades específicas de un preset deben conservarse al volver a él cuando sea viable.

### 3.4 Fondo

- Una única capa siempre presente.
- Puede quedar vacía.
- Importación por drag & drop o selector.
- Posición, escala y rotación.
- Volteo X, Y o ambos.
- Opacidad.
- Brillo, contraste y saturación.
- Balance de blancos.
- Filtros básicos.
- Transparencia cuando la imagen la soporte.
- Una primera versión funcional de tramas derivadas de la imagen, con tipo de patrón, tamaño, separación, opacidad, color y ángulo configurables.

Si la trama resulta demasiado compleja para la primera iteración, debe implementarse como un efecto acotado y documentado, no eliminarse silenciosamente del alcance.

### 3.5 Texto

- Múltiples capas independientes.
- Fuente instalada en el sistema.
- Texto editable.
- Color.
- Escala.
- Posición y alineación.
- Curvatura.
- Espaciado entre letras.
- Sombra.
- Degradado.
- Difuminado.
- Opacidad.
- Giro.
- Volteo.
- Reacción básica al audio.

### 3.6 Previsualización

- Reproducción del rango seleccionado.
- Play, pausa y detener.
- Detener vuelve al inicio del rango.
- Barra de progreso arrastrable.
- Pantalla completa.
- Selector de calidad de previsualización.
- Reducción de resolución para mantener fluidez.
- FPS del proyecto conservado durante la reproducción y exportación.

### 3.7 Proyectos y plantillas

Proyecto portable en un único archivo o paquete:

- Configuración.
- Audio.
- Imagen de fondo, si existe.
- Textos y parámetros del espectro.
- Relación de aspecto.
- Preferencias de exportación.

Plantilla:

- Configuración visual reutilizable.
- Sin audio.
- Puede incluir fondo y textos de ejemplo, pero nunca audio.

La aplicación debe incluir al menos:

- Guardar proyecto.
- Abrir proyecto.
- Guardar plantilla.
- Crear proyecto desde plantilla.

### 3.8 Exportación

- MP4.
- H.264.
- AAC.
- 16:9, 4:3 y 1:1.
- 24, 30 y 60 FPS.
- Rango exacto seleccionado en el audio.
- Presets de calidad: ultrabaja, baja, media, alta y máxima calidad.
- Resoluciones: 480p, 720p y 1080p según el preset.
- Barra de progreso.
- Cancelación.
- Mensajes explícitos de error.

## 4. Fuera del MVP

- Varias pistas de audio.
- Varias imágenes de fondo.
- Publicación directa en YouTube.
- Edición destructiva de audio.
- Sincronización en la nube.
- Colaboración multiusuario.
- Soporte oficial para Windows/macOS/ARM64.
- Fuentes embebidas automáticamente.
- Códecs y contenedores de exportación adicionales.
- Biblioteca de assets en línea.
- Automatizaciones por lotes.

## 5. Recomendación de arquitectura del MVP

### Núcleo

- Tauri.
- Rust.
- TypeScript.
- Estado de aplicación con historial de acciones.

### Render

Un modelo de composición común para previsualización y exportación:

```text
Proyecto
├── AudioLayer
├── BackgroundLayer
├── VisualizerLayer[]
└── TextLayer[]
```

`VisualizerLayer[]` contiene capas independientes de tipo `spectrum`, `oscillator` o `kaleidoscope`. El análisis de audio debe producir datos reutilizables por el reproductor y el exportador: forma de onda temporal y magnitudes FFT. Ningún visualizador debe leer directamente controles de la interfaz; debe recibir un estado serializable y determinista.

El render del kaleidoscopio debe muestrear la superficie del fondo después de aplicar sus transformaciones y filtros, para que la composición radial refleje exactamente la imagen visible. La ausencia de fondo no es un error: activa el respaldo radial reactivo.

### Persistencia

El paquete portable debe usar un formato versionado y comprimido. Se recomienda una estructura interna con:

- `project.json`
- `audio/...`
- `background/...`
- `metadata.json`

La extensión externa puede ser propia, por ejemplo `.vproj`, aunque internamente sea un contenedor comprimido. La aplicación debe incluir migraciones de versión desde el inicio.

### Hilos y rendimiento

- La exportación debe ejecutarse fuera del hilo de UI.
- El análisis de audio debe cachearse.
- La previsualización debe poder bajar resolución sin cambiar parámetros.
- El render debe liberar recursos al cerrar o cambiar de proyecto.
- Los errores del proceso de exportación deben llegar a la interfaz.

## 6. Despliegue del MVP

### Principal

Paquete `.tar.gz` para Linux x86_64 con:

- Binario.
- Recursos de la aplicación.
- Script `install.sh`.
- Script `uninstall.sh` o instrucciones equivalentes.
- Documentación breve de instalación y ejecución.

La instalación de usuario debe funcionar sin privilegios de administrador. La instalación global puede documentarse como alternativa.

### Alternativo

AppImage para ejecutar sin instalación. Debe ser una distribución adicional, no un requisito para usar la aplicación.

### Dependencias

La aplicación debe empaquetar o declarar claramente cualquier dependencia necesaria para exportar, especialmente FFmpeg, evitando que el usuario tenga que resolver manualmente un entorno complejo.

## 7. Criterios de aceptación

### Flujo

- Se crea un proyecto nuevo desde la aplicación.
- Se importa un audio válido por selector y drag & drop.
- Se cambia el rango y la exportación usa ese rango.
- Se importa o deja vacío el fondo.
- Se añaden al menos dos textos independientes.
- Se cambia entre barras, puntos y líneas.
- Se añaden y editan capas independientes de espectro, oscilador y kaleidoscopio.
- El oscilador puede cambiar entre fuente de forma de onda y fuente FFT.
- El kaleidoscopio usa el fondo transformado cuando hay una imagen disponible.
- Las transformaciones X/Y, escala, rotación e inclinación se editan por capa.
- Los degradados conservan el orden de sus paradas y nunca bajan de dos.
- No se puede eliminar la última capa de visualizador.
- Se modifican parámetros del espectro y se observan en la previsualización.
- Se guarda y reabre el proyecto sin perder recursos.

### Exportación

- Se generan archivos MP4 reproducibles.
- El video contiene audio y todas las capas.
- La duración coincide con el rango elegido.
- Los tres formatos de aspecto producen composiciones válidas.
- 24, 30 y 60 FPS se respetan sin reducción silenciosa.
- La cancelación no deja un archivo presentado como terminado.

### Portabilidad

- El paquete se puede mover a otro equipo Linux x86_64.
- El proyecto abre sin depender de rutas absolutas.
- Los recursos incluidos se encuentran correctamente.
- Un proyecto corrupto produce un mensaje claro.

### Instalación

- El `.tar.gz` puede instalarse desde terminal.
- La instalación de usuario no exige root.
- La aplicación se puede iniciar desde terminal tras instalarse.
- El AppImage, si se distribuye, inicia sin instalación adicional.

## 8. Orden recomendado de implementación

1. Modelo de proyecto portable y estado global con deshacer/rehacer.
2. Importación de audio, análisis y selección de rango.
3. Motor de composición y previsualización.
4. Espectro de barras, puntos y líneas con parámetros compartidos.
5. Fondo con transformaciones y filtros.
6. Capas independientes de oscilador y kaleidoscopio, incluyendo fuentes de audio y composición sobre fondo transformado.
7. Múltiples capas de texto.
8. Guardado de proyectos y plantillas.
9. Exportación MP4 con FFmpeg.
10. Empaquetado `.tar.gz` y AppImage.
11. Optimización y pruebas con archivos grandes.

## 9. Decisiones y notas de producto

- “Sin pérdida” debe presentarse con cuidado: H.264 dentro de MP4 no es un formato sin pérdida en sentido estricto. En el MVP se mostrará “Máxima calidad” y se documentará el códec real.
- Los FPS son una opción del proyecto, no una consecuencia automática de la calidad de imagen.
- La previsualización puede reducir resolución o calidad, pero no debe alterar la salida exportada.
- Las fuentes se seleccionan de las instaladas en el sistema; no se copian automáticamente dentro del proyecto.
- Si una fuente no existe en el equipo destino, el proyecto mostrará una advertencia y usará temporalmente una fuente sans-serif disponible, sin bloquear la apertura.
- El botón de escucha del final reproduce los últimos 10 segundos del rango, o todo el rango si dura menos de 10 segundos.
- La relación de aspecto se fija al crear el proyecto, puede cambiarse después y conserva la composición mediante encajar o recortar.
- El audio nunca forma parte de una plantilla.
- El producto debe mantener una sola pista de audio y una sola imagen de fondo también en futuras iteraciones.
