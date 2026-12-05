# Visualizer Layers and Styles Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add composable oscillator and kaleidoscope visualizer layers, complete transform controls, and ordered multi-stop gradient editing.

**Architecture:** Replace the single rendered spectrum call with a normalized `visualizers` collection while preserving a legacy `spectrum` migration path. Keep pure geometry, gradient, and migration helpers in focused modules; let `App.tsx` own selection and property editing, and let `renderer.ts` compose each visualizer with shared transform/style helpers.

**Tech Stack:** React 19, TypeScript, Canvas 2D, Vitest, Testing Library, existing Tauri/Vite toolchain.

**Spec:** `docs/superpowers/specs/2026-11-06-visualizer-layers-and-styles-design.md`

## Global Constraints

- Visualizers are independent layers of type `spectrum`, `oscillator`, or `kaleidoscope`.
- `useGradient=false` renders only the primary `color`.
- `useGradient=true` renders an ordered array of at least two gradient stops.
- X/Y are percentages, scale is unitless, and rotation/inclination are degrees.
- Legacy projects with `project.spectrum` must migrate into the first `visualizers` entry.
- Keep segment and path counts bounded for real-time Canvas 2D preview.

## Review Focus

- Loading a legacy project with missing new fields must preserve its spectrum settings and fill safe defaults; test in the migration task.
- Removing or reordering gradient stops must never produce fewer than two stops or silently reverse the requested order; test in the gradient task.
- A visualizer without audio or without a background image must still render a deterministic fallback; test in the renderer task.
- Transform changes must affect only the selected visualizer layer; test in the UI task.
- Adding several layers must render in stable collection order without unbounded per-frame work; test in the composition task.

---

### Task 1: Model and migration

**Files:**
- Modify: `src/types/project.ts`
- Create: `src/state/projectMigration.ts`
- Test: `src/state/projectStore.test.ts`
- Modify: `src/state/projectStore.ts` only if migration is centralized there

**Interfaces:**
- Produces `VisualizerType = "spectrum" | "oscillator" | "kaleidoscope"`.
- Produces `GradientStop = { color: string }`.
- Produces `VisualizerLayer` with `id`, `type`, `name`, transform fields, audio-response fields, style fields, and type-specific settings: oscillator `source`, `amplitude`, `lineWidth`, `samples`; kaleidoscope `segments`, `radius`, `reflectionDepth`, and `audioResponse`.
- Produces `defaultVisualizer(type: VisualizerType): VisualizerLayer`.
- Produces `migrateProject(input: unknown): ProjectState`.

- [ ] **Step 1: Write failing tests** for default visualizer creation, three independent visualizers, and legacy `spectrum` migration preserving `preset`, `count`, frequencies, and transform values.
- [ ] **Step 2: Run `npm test -- --run src/state/projectStore.test.ts`** and confirm failure because the new model and migration helper do not exist.
- [ ] **Step 3: Implement the types, defaults, and migration**; keep `project.spectrum` only as a compatibility input shape if TypeScript needs it, but make `visualizers` the render/save source of truth.
- [ ] **Step 4: Run the targeted test and then the full state test file**; expect all tests to pass.
- [ ] **Step 5: Commit** with `feat: add composable visualizer layer model`.

### Task 2: Gradient stop helpers

**Files:**
- Create: `src/render/gradient.ts`
- Create: `src/render/gradient.test.ts`
- Modify: `src/types/project.ts` if shared types need exporting

**Interfaces:**
- Produces `normalizeGradientStops(stops: GradientStop[]): GradientStop[]`.
- Produces `moveGradientStop(stops: GradientStop[], index: number, direction: -1 | 1): GradientStop[]`.
- Produces `removeGradientStop(stops: GradientStop[], index: number): GradientStop[]`.
- Produces `createGradientStyle(ctx, color, useGradient, stops, angle, bounds): CanvasGradient | string`.

- [ ] **Step 1: Write failing tests** proving solid mode uses the primary color, gradient mode preserves stop order, removal never drops below two stops, and moving a stop changes array order.
- [ ] **Step 2: Run `npm test -- --run src/render/gradient.test.ts`** and confirm the expected missing-helper failures.
- [ ] **Step 3: Implement the pure stop operations and Canvas gradient creation**; use only `color` when `useGradient` is false, and use evenly distributed stop positions from list order when it is true.
- [ ] **Step 4: Run the gradient test file**; expect all tests to pass.
- [ ] **Step 5: Commit** with `feat: add ordered gradient stop helpers`.

### Task 3: Renderer visualizer primitives

**Files:**
- Modify: `src/render/renderer.ts`
- Create: `src/render/visualizer.test.ts`

**Interfaces:**
- Produces `renderComposition(...): void` that iterates `project.visualizers` in collection order.
- Produces `renderVisualizer(ctx, visualizer, context): void`.
- Adds bounded `drawOscillator(...)` and `drawKaleidoscope(...)` helpers.

- [ ] **Step 1: Write failing tests** for oscillator geometry, kaleidoscope segment symmetry, solid-vs-gradient style selection, missing-audio fallback, and transform application.
- [ ] **Step 2: Run `npm test -- --run src/render/visualizer.test.ts`** and confirm failures before production changes.
- [ ] **Step 3: Refactor spectrum rendering behind `renderVisualizer` and implement oscillator and kaleidoscope**. Oscillator source selects time-domain samples or FFT magnitudes. Apply horizontal shear for inclination. Kaleidoscope samples the already transformed/filtered background render when available, otherwise uses audio-reactive radial geometry only. Clamp oscillator samples and kaleidoscope segments to fixed upper bounds.
- [ ] **Step 4: Run renderer tests and the existing `renderer.test.ts`**; expect all to pass.
- [ ] **Step 5: Commit** with `feat: render oscillator and kaleidoscope visualizers`.

### Task 4: App layer management and property controls

**Files:**
- Modify: `src/App.tsx`
- Modify: `src/App.test.tsx`
- Modify: `src/App.css`

**Interfaces:**
- Adds `LayerSelection` entries for `visualizer:<id>`.
- Adds `addVisualizer(type)`, `updateVisualizer(id, patch)`, and `removeVisualizer(id)` local actions; `removeVisualizer` refuses to remove the final visualizer.
- Adds `VisualizerProperties` and `GradientEditor` components.

- [ ] **Step 1: Write failing UI tests** for adding oscillator/kaleidoscope layers, selecting each independently, displaying X/Y/size/angle/inclination controls, toggling solid/gradient mode, adding a stop, moving a stop, and removing a stop down to the two-stop minimum.
- [ ] **Step 2: Run `npm test -- --run src/App.test.tsx`** and confirm the new interactions fail.
- [ ] **Step 3: Implement layer rows and property panels**. Keep the existing audio/background/text behavior; make the visualizer panel render the selected layer and update only that layer.
- [ ] **Step 4: Add transform sliders and numeric readouts** with the approved labels and units. Add oscillator source/amplitude/line-width/sample controls and kaleidoscope segment/radius/depth/response controls without exposing irrelevant controls.
- [ ] **Step 5: Implement the ordered gradient editor** with color inputs and up/down/remove/add actions; solid mode shows only the primary color.
- [ ] **Step 6: Run the UI test file and full test suite**; expect all tests to pass.
- [ ] **Step 7: Commit** with `feat: add visualizer layer editor and gradient controls`.

### Task 5: Documentation and desktop verification

**Files:**
- Modify: `MVP.md`
- Modify: `README.md`
- Modify: `src/state/projectStore.test.ts` if final migration assertions need coverage

- [ ] **Step 1: Update documentation** with the new visualizer layer types, transform controls, kaleidoscope source behavior, and ordered gradient semantics.
- [ ] **Step 2: Run `npm test -- --run`, `npm run build`, and `npm run lint`**; expect success.
- [ ] **Step 3: Run `npm run tauri build`** to regenerate `.deb`, `.rpm`, and `.AppImage`.
- [ ] **Step 4: Commit** with `docs: document visualizer layers and styles`.
