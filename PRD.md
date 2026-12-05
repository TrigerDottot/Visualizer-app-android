# PRD — Visualizer App

## 1. Resumen

Visualizer App será una aplicación de escritorio para Linux x86_64 que permite convertir una canción en un video visualizer listo para publicar en YouTube. El usuario cargará un único audio, una única imagen de fondo y una o varias capas de texto; después configurará un visualizador reactivo al audio, previsualizará el resultado y exportará un video final.

El espectro será el elemento principal del producto y la parte más refinada y personalizable del MVP. La aplicación debe ser ligera, funcionar sin conexión durante la edición y la exportación, y permitir transportar un proyecto completo a otro equipo mediante un único paquete.

## 2. Objetivo y problema

El usuario necesita crear videos visuales para acompañar su música sin tener que montar manualmente una composición en un editor de video generalista. El producto debe reducir el trabajo repetitivo y ofrecer control suficiente sobre la apariencia del espectro, la imagen y la tipografía.

### Resultado esperado

Un usuario debe poder:

1. Crear un proyecto.
2. Cargar un audio `.wav` o `.mp3`.
3. Seleccionar el rango de reproducción y exportación.
4. Cargar opcionalmente una imagen de fondo.
5. Configurar un espectro visual reactivo.
6. Añadir y configurar capas de texto independientes.
7. Previsualizar el resultado.
8. Guardar y reabrir el proyecto en otro equipo.
9. Exportar un MP4 compatible con YouTube.

## 3. Usuarios y escenario principal

### Usuario principal

Artistas, productores o creadores independientes que necesitan generar videos visualizer para publicar su música, principalmente en YouTube.

### Escenario principal

El usuario tiene una canción terminada y quiere acompañarla con una composición visual configurable sin aprender un editor de video complejo. Ajusta el espectro y la composición, comprueba el resultado en tiempo real y exporta el rango seleccionado de la canción.

## 4. Objetivos

- Crear videos visualizer de forma local y autónoma.
- Dar prioridad de calidad y personalización al espectro.
- Mantener una previsualización fluida mediante calidad configurable.
- Exportar un único video con audio y todas las capas compuestas.
- Soportar composiciones 16:9, 4:3 y 1:1.
- Mantener proyectos portables en un único archivo o paquete.
- Permitir guardar plantillas reutilizables sin audio.
- Ofrecer una distribución sencilla para Linux x86_64.

## 5. No objetivos

- Mezclar varias pistas de audio.
- Usar varias imágenes de fondo.
- Crear una línea de tiempo de edición de video generalista.
- Publicar directamente en YouTube desde la aplicación.
- Editar audio de forma destructiva.
- Soportar Windows o macOS en el MVP.
- Redistribuir automáticamente fuentes con licencia.
- Incluir audio en las plantillas.

## 6. Recomendación tecnológica

### Plataforma y lenguaje

Se recomienda una aplicación de escritorio con **Tauri**, usando:

- **Rust** para el núcleo nativo, gestión de proyectos, render/exportación y acceso al sistema.
- **TypeScript** para la interfaz.
- **HTML/CSS** para la UI.

Esta elección mantiene el binario y el consumo de recursos contenidos, permite una interfaz moderna y facilita el empaquetado para Linux.

### Motor visual

El motor debe separar:

1. Análisis de audio.
2. Estado de composición.
3. Render de previsualización.
4. Render de exportación.

La previsualización puede usar GPU y resolución reducida, pero debe compartir la misma lógica visual que la exportación para evitar diferencias inesperadas.

### Exportación

La salida principal recomendada es:

- Contenedor: MP4.
- Video: H.264.
- Audio: AAC.
- FPS: 24, 30 o 60.
- Relación de aspecto: 16:9, 4:3 o 1:1.

FFmpeg es una opción práctica para codificación y muxing, siempre que se revise su distribución y licencia en el paquete final. El render debe generar frames con la composición completa y entregar el audio seleccionado al codificador.

## 7. Modelo de capas

El proyecto contiene exactamente estas categorías:

### 7.1 Audio

Una única pista principal. La capa siempre existe.

- Entrada por drag & drop o selector de archivo.
- Formatos `.wav` y `.mp3`.
- Rango de inicio y fin.
- Valor predeterminado: desde `00:00:00` hasta el final.
- Preescucha desde el inicio del rango.
- Preescucha desde el final del rango: reproduce los últimos 10 segundos del rango, o todo el rango si dura menos de 10 segundos.
- Volumen general independiente del análisis del espectro.
- Fundido de entrada.
- Fundido de salida.

El cambio de volumen y los fundidos afectan al audio renderizado, pero no deben alterar el nivel usado para calcular la reacción del espectro, salvo que el usuario elija explícitamente ese comportamiento en una futura versión.

### 7.2 Espectro

Una capa de espectro siempre presente. Será la prioridad de diseño, rendimiento y refinamiento.

Presets iniciales:

- Barras.
- Puntos.
- Líneas.

Controles previstos:

- Posición.
- Escala.
- Rotación e inclinación.
- Número de barras, puntos o tramas.
- Tamaño de elementos.
- Sombra.
- Rango de frecuencias.
- Suavizado y rapidez de respuesta.
- Difuminado.
- Color sólido.
- Gradientes.
- Opacidad.
- Personalización del gradiente.
- Orientación y distribución.
- Reacción de intensidad al audio.

La arquitectura debe permitir ampliar los presets sin duplicar la lógica de análisis de audio ni la gestión de propiedades comunes.

### 7.3 Fondo

Una única capa de imagen. La capa siempre está presente, pero puede quedar vacía.

- Entrada por drag & drop o selector.
- Posición.
- Escala.
- Rotación.
- Volteo horizontal, vertical o ambos.
- Opacidad.
- Brillo.
- Contraste.
- Saturación.
- Balance de blancos.
- Filtros de imagen.
- Tramas derivadas de la imagen, con tipo de patrón, tamaño, separación, opacidad, color y ángulo configurables.
- Soporte de transparencia cuando el archivo lo permita.

### 7.4 Texto

Una o varias capas de texto independientes.

- Selector de fuentes instaladas en el sistema.
- Color.
- Escala.
- Curvatura.
- Sombra.
- Gradiente.
- Difuminado.
- Espaciado entre letras.
- Rotación.
- Volteo.
- Opacidad.
- Posición y alineación.
- Reacción al audio.

Cada capa debe poder activarse, desactivarse, seleccionarse y configurarse sin modificar las demás.

## 8. Edición y proyectos

### Acciones globales

- Nuevo proyecto.
- Abrir/cargar proyecto.
- Examinar proyectos.
- Guardar.
- Guardar como.
- Deshacer global.
- Rehacer global.

El historial debe abarcar cambios de todas las capas y parámetros, no únicamente la capa seleccionada.

### Proyecto portable

El proyecto se guardará como un único paquete portable que contenga:

- Configuración de composición.
- Configuración de exportación.
- Audio.
- Imagen de fondo, si existe.
- Metadatos de versión del formato.

El paquete no debe depender de rutas absolutas del equipo original. Al abrirlo, la aplicación debe validar los recursos y mostrar errores claros si el archivo está corrupto o incompleto.

### Plantillas

Una plantilla guarda:

- Configuración del espectro.
- Configuración del fondo.
- Configuración de textos.
- Composición y relación de aspecto.
- Preferencias visuales reutilizables.

Las plantillas no incluyen audio. Al usarlas, el usuario debe cargar una canción en el nuevo proyecto.

## 9. Previsualización

La aplicación tendrá un reproductor con:

- Play.
- Pausa.
- Stop, que vuelve al inicio del rango.
- Barra de progreso.
- Pantalla completa.
- Indicador de tiempo actual y duración del rango.
- Previsualización de todas las capas.

La calidad de previsualización debe poder cambiarse de forma independiente de la calidad final de exportación. La reducción de resolución o calidad no debe cambiar la composición, el análisis de audio ni el FPS seleccionado.

## 10. Exportación

### Opciones

- Calidad: ultrabaja, baja, media, alta y máxima calidad.
- FPS: 24, 30 o 60.
- Relación de aspecto: 16:9, 4:3 o 1:1.
- Rango: siempre el rango seleccionado en la capa de audio.

La aplicación no debe reducir silenciosamente los FPS elegidos. Si el equipo no puede sostener el rendimiento de previsualización, debe reducir la calidad de previsualización o avisar; la exportación debe mantener el FPS configurado.

La relación de aspecto pertenece al proyecto y puede cambiarse después de crearlo. Al cambiarla, la aplicación debe conservar los parámetros de las capas y aplicar una estrategia explícita de encajar o recortar.

Presets iniciales de resolución:

- Ultrabaja: 480p.
- Baja: 720p.
- Media: 1080p con bitrate moderado.
- Alta: 1080p con bitrate alto.
- Máxima calidad: 1080p con el mayor bitrate H.264 razonable para el MVP.

En 4:3 y 1:1, las dimensiones se calcularán conservando una escala equivalente y respetando la relación seleccionada.

### Validaciones

Antes de comenzar:

- Debe existir un audio válido.
- El rango final debe ser posterior al inicio.
- El archivo de salida debe ser escribible.
- Debe haber espacio suficiente, cuando sea posible detectarlo.
- Los recursos del proyecto deben estar disponibles.

Durante la exportación:

- Mostrar progreso.
- Mostrar tiempo transcurrido o estimado cuando sea posible.
- Permitir cancelar de forma segura.
- Informar explícitamente de errores.

## 11. Lenguaje sugerido de la interfaz

Se recomienda usar español claro, consistente y orientado a acciones:

| Evitar | Usar |
|---|---|
| Cargar | Abrir proyecto / Importar archivo, según el contexto |
| Examinar | Explorar |
| Hacer y desahacer | Deshacer y Rehacer |
| Iniciar nuevo proyecto | Nuevo proyecto |
| Player | Reproductor |
| Background image | Imagen de fondo |
| Sin pérdidas | Máxima calidad |
| Rango de reproducción | Rango de audio |
| Espectro | Espectro de audio |

Etiquetas recomendadas: **Nuevo proyecto**, **Abrir proyecto**, **Guardar**, **Guardar como**, **Guardar plantilla**, **Importar audio**, **Importar imagen**, **Exportar video**, **Reproducir**, **Pausar**, **Detener**, **Pantalla completa**, **Calidad**, **FPS**, **Relación de aspecto** y **Cancelar exportación**.

## 12. Despliegue

### Objetivo del MVP

- Linux x86_64.
- Instalación principal desde `.tar.gz`.
- Instalación mediante terminal.
- AppImage opcional para ejecución portable.
- Funcionamiento offline después de instalar.

El `.tar.gz` debería incluir un instalador o script documentado que:

1. Instale el binario en una ubicación elegida o estándar.
2. Instale el archivo `.desktop` si el usuario lo solicita.
3. Registre iconos y desinstalación de forma clara.
4. No requiera permisos de administrador si se instala en el directorio del usuario.

El AppImage será una alternativa útil para probar o ejecutar sin instalación, pero no debe ser la única distribución.

## 13. Requisitos no funcionales

- Interfaz oscura por defecto.
- Edición local sin conexión.
- No perder cambios silenciosamente.
- Errores accionables y comprensibles.
- Proyectos versionados para permitir migraciones futuras.
- Previsualización razonablemente fluida en equipos Linux x86_64 comunes.
- Uso eficiente de memoria, especialmente con audio e imágenes grandes.
- No bloquear la interfaz mientras se exporta.

## 14. Criterios de éxito

- Un usuario puede crear y exportar un visualizer sin usar otra aplicación de edición de video.
- Un proyecto portable puede abrirse en otro equipo Linux x86_64 con sus recursos incluidos.
- El rango de audio seleccionado coincide con la duración exportada.
- El video exportado contiene audio, fondo, espectro y textos en un único MP4.
- Los cambios de FPS y relación de aspecto producen archivos válidos.
- El espectro ofrece más control y profundidad que las otras capas del MVP.
- La aplicación puede instalarse desde un `.tar.gz` mediante terminal.

## 15. Riesgos y decisiones pendientes

### Riesgos

- Renderizar espectros complejos en tiempo real puede exigir GPU y optimización cuidadosa.
- “Sin pérdida” no es una propiedad universal de un MP4 H.264; por eso el MVP usará el nombre “Máxima calidad” y documentará los parámetros reales.
- La compatibilidad de fuentes depende de las fuentes instaladas en cada sistema.
- La distribución de FFmpeg debe revisarse legal y técnicamente.
- Proyectos con audio o imágenes muy grandes pueden producir paquetes pesados.

### Decisiones tomadas

- El producto será de escritorio, no una aplicación web.
- El objetivo inicial es Linux x86_64.
- El audio y el fondo son únicos y no se combinan.
- Las plantillas no contienen audio.
- El espectro será el área más completa y personalizable.
- Los formatos iniciales son 16:9, 4:3 y 1:1.
- Los FPS iniciales son 24, 30 y 60.
- La salida principal será MP4 con H.264/AAC.

### Decisiones que el implementador debe concretar

- Parámetros exactos de bitrate dentro de cada preset de calidad.
- Tecnología concreta de render GPU y fallback por CPU.
- Esquema binario o comprimido del paquete portable.
- Backend gráfico concreto y comportamiento en hardware sin aceleración.
- Límites de tamaño de archivos y memoria.
