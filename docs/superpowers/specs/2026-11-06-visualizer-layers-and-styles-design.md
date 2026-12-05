# Visualizer Layers and Styles Design

## Intent

Expand the visualizer editor from one fixed spectrum layer into a composable set of visualizer layers. Users should be able to combine an audio spectrum, waveform oscillator, and audio-reactive kaleidoscope, then edit each layer's transform and style independently.

## Goals

- Add independent visualizer layers for spectrum, oscillator, and kaleidoscope.
- Preserve the existing spectrum presets and audio response behavior.
- Expose position, size, angle, and inclination controls for every visualizer layer.
- Let a visualizer use one solid color or an ordered multi-stop gradient.
- Make gradient stop order affect the rendered gradient order.
- Keep projects loadable when older files contain the previous single-spectrum shape.

## Non-goals

- Real video export.
- Arbitrary shader authoring.
- Multiple audio tracks.
- A general-purpose layer reordering/timeline system in this iteration.

## Decisions

- **Layer model:** visualizers are independent entries in a `visualizers` collection. Existing `project.spectrum` is migrated into the first visualizer entry when a project is loaded.
- **Visualizer types:** `spectrum`, `oscillator`, and `kaleidoscope`.
- **Oscillator:** renders a continuous path using either real time-domain samples or FFT magnitudes, selected per layer. It exposes maximum amplitude, line thickness, and sample count.
- **Kaleidoscope:** combines the already transformed and filtered background with audio-reactive radial geometry; it mirrors a configurable number of segments around the center and exposes segments, radius, reflection depth, and audio response.
- **Transforms:** every visualizer has `x`, `y`, `scale`, `rotation`, and horizontal `inclination` (shear). X/Y remain percentages, scale is unitless, rotation and inclination are degrees.
- **Style:** `color` remains the solid-color fallback. `useGradient=false` renders only `color`. `useGradient=true` renders an ordered array of at least two gradient stops. Stops can be added, removed (never below two), and moved up/down.
- **Compatibility:** project version remains `1` for this incremental format. Loading recursively fills missing fields from defaults and migrates legacy `spectrum` into `visualizers`; saving writes only the new collection. The last visualizer cannot be removed.
- **Performance:** oscillator and kaleidoscope use bounded path/segment counts. Background image reuse must go through the existing image cache.

## UX

The layers panel lists each visualizer independently. Selecting one opens its properties panel with:

1. Name and visualizer type.
2. Transform controls: position X/Y, size, angle, inclination.
3. Audio response controls shared with spectrum where applicable.
4. Preset-specific controls.
5. Color and style controls.

The gradient editor displays numbered stops in render order. Each stop has a color input, move up/down controls, and a remove control. The add control appends a stop after the current last stop.

## Acceptance criteria

- A new project contains one spectrum visualizer and no oscillator/kaleidoscope layers.
- A user can select oscillator source as time-domain waveform or FFT magnitude.
- A user can add oscillator and kaleidoscope visualizers as separate layers.
- Selecting a visualizer changes the property panel without affecting other layers.
- Changing X, Y, scale, rotation, or inclination visibly changes only the selected visualizer.
- Solid mode ignores gradient stops and uses only the primary color.
- Gradient mode uses every stop in list order; reordering stops changes the rendered order.
- Kaleidoscope renders without an image and renders the background texture when one exists.
- The last visualizer cannot be removed.
- Legacy projects with `project.spectrum` still open with an equivalent first spectrum visualizer.
