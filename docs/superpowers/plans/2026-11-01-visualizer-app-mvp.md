# Visualizer App MVP Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** Build a Linux x86_64 desktop MVP that creates portable music visualizer projects and exports MP4 H.264/AAC videos.

**Architecture:** Use Tauri 2 with a React/TypeScript frontend and Rust backend. Keep a serializable project model as the single source of truth, render preview frames in the browser canvas, analyze audio with Web Audio APIs, and delegate final encoding to the system FFmpeg binary through Rust. Package project resources into a ZIP-based `.vproj` archive.

**Tech Stack:** Tauri 2, Rust, React, TypeScript, Vite, Web Audio API, Canvas 2D, FFmpeg, ZIP archive support, Vitest, Rust unit tests.

**Spec:** `MVP.md`

## Global Constraints

- Linux x86_64 is the supported MVP target.
- The project has exactly one audio track and one background image layer.
- Spectrum presets are bars, points, and lines.
- Export formats are 16:9, 4:3, and 1:1 at 24, 30, or 60 FPS.
- Export output is MP4 using H.264 video and AAC audio.
- Audio export uses exactly the selected start/end range, defaulting to 0 through the end.
- Templates never contain audio.
- Preview quality may reduce resolution, but must not silently reduce the selected FPS.
- Projects are portable single-file `.vproj` archives with embedded resources.
- The interface uses a dark theme and Spanish user-facing labels.

## Review Focus

- Corrupt or incomplete `.vproj` archives must fail with an actionable error instead of silently opening an empty project.
- Missing fonts must warn and fall back to an available sans-serif font without blocking project opening.
- Invalid audio ranges must be rejected before preview or export.
- Export cancellation must not leave a completed-looking output file.
- Preview and export must apply the same layer state and selected aspect ratio.

---

### Task 1: Scaffold the Tauri application

**Files:**
- Create: `package.json`, `vite.config.ts`, `index.html`, `src/`
- Create: `src-tauri/`
- Create: `README.md`
- Test: frontend and Rust smoke tests

**Interfaces:**
- Produces a runnable Tauri development app with `npm run dev`.

- [ ] **Step 1: Verify the local toolchain**

Run `node --version`, `npm --version`, `cargo --version`, `rustc --version`, and `ffmpeg -version`.

- [ ] **Step 2: Scaffold Tauri with React and TypeScript**

Use the official Tauri/Vite scaffold, choosing React + TypeScript and the existing `VISUALIZER APP` directory as the project root without overwriting `MVP.md`, `PRD.md`, or `VISUALIZER APP.txt`.

- [ ] **Step 3: Add the minimal application shell**

Create a dark Spanish UI shell with header, layer panel, preview area, property panel, transport controls, and status area.

- [ ] **Step 4: Run the development build**

Run `npm install` and `npm run build`. Expected: the frontend compiles successfully.

### Task 2: Define project state and global history

**Files:**
- Create: `src/types/project.ts`
- Create: `src/state/projectStore.ts`
- Create: `src/state/history.ts`
- Test: `src/state/*.test.ts`

**Interfaces:**
- `ProjectState`
- `AudioLayer`
- `BackgroundLayer`
- `SpectrumLayer`
- `TextLayer`
- `AspectRatio = "16:9" | "4:3" | "1:1"`
- `Fps = 24 | 30 | 60`
- `QualityPreset = "ultrabaja" | "baja" | "media" | "alta" | "maxima"`
- `createDefaultProject(): ProjectState`
- `undo(): void`
- `redo(): void`

- [ ] **Step 1: Write failing tests for defaults and history**

Assert one audio layer, one empty background layer, one spectrum layer, no text layers, aspect ratio `16:9`, audio range `0` to duration, and reversible global changes.

- [ ] **Step 2: Implement typed serializable state**

Keep all layer properties JSON-compatible and include a schema version.

- [ ] **Step 3: Implement bounded undo/redo history**

Record project snapshots for user edits, clear redo history after a new edit, and expose canUndo/canRedo state.

- [ ] **Step 4: Run targeted tests**

Run `npm run test -- src/state`. Expected: PASS.

### Task 3: Implement audio import, analysis, and range controls

**Files:**
- Create: `src/audio/audioService.ts`
- Create: `src/components/AudioPanel.tsx`
- Modify: `src/state/projectStore.ts`
- Test: `src/audio/audioService.test.ts`

**Interfaces:**
- `loadAudio(file: File): Promise<AudioAsset>`
- `analyzeAudio(asset: AudioAsset): Promise<AudioAnalysis>`
- `validateAudioRange(start: number, end: number, duration: number): Result`
- `getPreviewSegment(range, position): AudioPreviewSegment`

- [ ] **Step 1: Test supported extensions and range validation**

Cover WAV/MP3 acceptance, unsupported files, zero start default, end-at-duration default, end-before-start, and final preview segment capped at 10 seconds.

- [ ] **Step 2: Implement Web Audio decoding and FFT analysis**

Cache normalized analysis data for reuse by preview and export. Keep output volume/fades separate from analysis input.

- [ ] **Step 3: Build the audio panel**

Support file picker, drag and drop, start/end controls, volume, fade-in, fade-out, preview-from-start, and preview-last-10-seconds.

- [ ] **Step 4: Run targeted tests and type-check**

Run `npm run test -- src/audio` and `npm run build`. Expected: PASS.

### Task 4: Build the shared canvas renderer and spectrum presets

**Files:**
- Create: `src/render/renderer.ts`
- Create: `src/render/audioReactive.ts`
- Create: `src/render/spectrum.ts`
- Create: `src/components/SpectrumPanel.tsx`
- Test: `src/render/*.test.ts`

**Interfaces:**
- `renderComposition(ctx, project, time, analysis, options): void`
- `renderSpectrum(ctx, spectrum, reactiveFrame): void`
- `getReactiveFrame(analysis, time, settings): ReactiveFrame`
- `SpectrumPreset = "bars" | "points" | "lines"`

- [ ] **Step 1: Test deterministic reactive values and preset dispatch**

Assert identical inputs produce identical frames and each preset produces draw operations without changing shared state.

- [ ] **Step 2: Implement frequency mapping, smoothing, sensitivity, range, and response speed**

Use normalized FFT bands and a deterministic smoothing function.

- [ ] **Step 3: Implement bars, points, and lines**

Support position, scale, rotation/inclination, element count/size, orientation, opacity, solid color, editable gradient, shadow, and blur.

- [ ] **Step 4: Implement the spectrum controls**

Expose Spanish controls and preserve per-preset settings when switching presets.

- [ ] **Step 5: Run rendering tests**

Run `npm run test -- src/render`. Expected: PASS.

### Task 5: Implement background, texture, and text layers

**Files:**
- Create: `src/render/background.ts`
- Create: `src/render/text.ts`
- Create: `src/components/BackgroundPanel.tsx`
- Create: `src/components/TextPanel.tsx`
- Modify: `src/render/renderer.ts`
- Test: `src/render/background.test.ts`, `src/render/text.test.ts`

**Interfaces:**
- `renderBackground(ctx, layer, dimensions): void`
- `renderTextLayer(ctx, layer, reactiveFrame): void`
- `renderTexture(ctx, textureSettings): void`

- [ ] **Step 1: Test transforms, image adjustments, and text fallback**

Cover position, scale, rotation, flips, opacity, basic image adjustments, texture angle, multiple text layers, and missing-font fallback.

- [ ] **Step 2: Implement background loading and transforms**

Support an empty background, image drag and drop, filters, transparency, and configurable texture type/size/spacing/opacity/color/angle.

- [ ] **Step 3: Implement independent text layers**

Support installed font selection, text content, color, scale, position, alignment, curvature, letter spacing, shadow, gradient, blur, opacity, rotation, flip, and basic audio reaction.

- [ ] **Step 4: Run targeted tests**

Run `npm run test -- src/render/background.test.ts src/render/text.test.ts`. Expected: PASS.

### Task 6: Build preview player and editing shell

**Files:**
- Create: `src/components/PreviewCanvas.tsx`
- Create: `src/components/TransportControls.tsx`
- Create: `src/components/LayerPanel.tsx`
- Modify: `src/App.tsx`
- Test: component tests for playback, stop, seek, fullscreen, and quality.

**Interfaces:**
- `PreviewCanvas` renders the current project at a selected preview quality.
- `TransportControls` manages play/pause/stop/seek without changing project FPS.

- [ ] **Step 1: Write failing component tests**

Assert stop returns to range start, seeking clamps to the selected range, fullscreen calls the browser API, and preview quality changes resolution only.

- [ ] **Step 2: Implement animation loop**

Use `requestAnimationFrame`, audio clock synchronization, and the shared renderer. Prevent UI blocking.

- [ ] **Step 3: Implement layer selection and property routing**

Ensure edits update the global history and only the selected layer.

- [ ] **Step 4: Run component tests and build**

Run `npm run test -- src/components` and `npm run build`. Expected: PASS.

### Task 7: Implement portable projects and templates

**Files:**
- Create: `src-tauri/src/project_archive.rs`
- Create: `src-tauri/src/commands.rs`
- Create: `src/services/projectService.ts`
- Create: `src/components/ProjectMenu.tsx`
- Test: Rust archive tests and frontend service tests

**Interfaces:**
- Rust command `save_project(path, project_json, resources): Result`
- Rust command `open_project(path): Result<ProjectArchive>`
- Rust command `save_template(path, template_json, resources): Result`
- `createProjectFromTemplate(template): ProjectState`

- [ ] **Step 1: Test archive round trips and invalid archives**

Assert resources survive a save/open round trip, templates contain no audio, paths are relative, and corrupt archives return errors.

- [ ] **Step 2: Implement versioned ZIP `.vproj` archives**

Store `project.json`, `metadata.json`, and relative resource entries. Reject absolute paths and incompatible schema versions with actionable errors.

- [ ] **Step 3: Implement project and template UI actions**

Add Nuevo proyecto, Abrir proyecto, Guardar, Guardar como, Guardar plantilla, and Crear desde plantilla.

- [ ] **Step 4: Handle missing fonts**

Warn and use a local sans-serif fallback without blocking project opening.

- [ ] **Step 5: Run archive tests**

Run `cargo test` in `src-tauri` and frontend service tests. Expected: PASS.

### Task 8: Implement FFmpeg export

**Files:**
- Create: `src-tauri/src/export.rs`
- Create: `src/components/ExportDialog.tsx`
- Modify: `src-tauri/src/commands.rs`
- Test: Rust export command tests and frontend validation tests

**Interfaces:**
- `export_video(request: ExportRequest) -> Result<ExportResult>`
- `ExportRequest { project, output_path, aspect_ratio, fps, quality, range }`
- `QualityPreset` maps to 480p/720p/1080p and documented H.264 bitrate presets.

- [ ] **Step 1: Test export validation**

Cover missing audio, invalid range, unsupported FPS/aspect ratio, unwritable output, and cancellation cleanup.

- [ ] **Step 2: Implement frame generation**

Render the selected range at exactly the selected FPS using the shared composition state and chosen aspect ratio.

- [ ] **Step 3: Implement FFmpeg process invocation**

Encode MP4 H.264/AAC, map the selected audio range, report progress, surface stderr errors, and remove incomplete output on cancellation/failure.

- [ ] **Step 4: Build the export dialog**

Expose quality, FPS, aspect ratio, output path, progress, cancel, and explicit error states in Spanish.

- [ ] **Step 5: Run export tests and a short real render**

Run `cargo test`, then export a short generated fixture and verify it with `ffprobe`. Expected: valid MP4 with expected duration, video FPS, and audio stream.

### Task 9: Package Linux x86_64 distributions

**Files:**
- Create: `scripts/install.sh`, `scripts/uninstall.sh`
- Create: `packaging/`
- Modify: `README.md`
- Test: packaging smoke script

**Interfaces:**
- `.tar.gz` contains the executable, resources, installer, uninstaller/instructions, and README.
- Optional AppImage target is documented and produced when the local Tauri toolchain supports it.

- [ ] **Step 1: Test installer paths**

Use a temporary home directory and assert user-local installation does not require root and launches the binary.

- [ ] **Step 2: Configure Tauri Linux bundle**

Target x86_64 and include FFmpeg or provide a deterministic dependency check with an actionable error.

- [ ] **Step 3: Add tarball packaging**

Create a reproducible archive with version metadata.

- [ ] **Step 4: Build and verify packages**

Run the packaging command, inspect archive contents, run installer smoke tests, and launch the installed application.

### Task 10: End-to-end verification and documentation

**Files:**
- Modify: `README.md`
- Create: `docs/testing/mvp-checklist.md`
- Test: end-to-end fixture script

- [ ] **Step 1: Create deterministic test fixtures**

Generate a short WAV, PNG background, and project fixture without adding binary assets to the repository.

- [ ] **Step 2: Run the full validation set**

Run frontend tests, Rust tests, type-check/build, a short export for all aspect ratios, and package smoke tests.

- [ ] **Step 3: Verify acceptance criteria**

Check portable reopen, one audio/one background constraints, three spectrum presets, independent text layers, 24/30/60 FPS, exact selected range, cancellation cleanup, and install from `.tar.gz`.

- [ ] **Step 4: Document setup and known limitations**

Document FFmpeg requirements, Linux x86_64 support, export presets, missing-font fallback, and the technical meaning of “Máxima calidad”.
