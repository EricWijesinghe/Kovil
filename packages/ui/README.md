# @kovil/ui

Kovil Glass primitives for React Native and react-native-web (ADR-030). Tokens live in `tokens.json`.

## Motion

Motion is informational, never decorative. Every transition below collapses to a short fade when the user
has Reduce Motion on, and press feedback keeps its colour highlight (no movement).

```ts
import { SPRING_PRESETS, transitionFor, Press, tap, useHaptics } from "@kovil/ui";
```

- **Spring presets** (`SPRING_PRESETS`): `snappy` (press, toggles), `smooth` (sheets, cards, default),
  `bouncy` (celebrations only, e.g. add to bag). `SPRING` is kept as the `smooth` preset.
- **`transitionFor(preset, reduced)`**: returns `{ kind: "spring", preset }` or `{ kind: "fade", ms }`.
  Use it when you write your own Reanimated animation.
- **Press** (`Press`): scale to 0.96 on a snappy spring, a 12% white highlight, and a haptic tick.
  Props: `haptic="light" | "medium" | "success" | false`, `highlight={false}` for text links.
- **Haptics**: `tap(kind)` or `useHaptics().tap(kind)`. expo-haptics on native, no-op on web.
- **Card -> detail**: `cardToDetail(reduced)` returns `{ sharedTransitionStyle, entering, exiting }`.
  Put `sharedTransitionTag="card-<id>"` on the card and the detail hero, then spread the returned
  props. Reduced motion snaps geometry and fades the screen.
- **Sheets**: `GlassSheet` enters on a smooth spring (`sheetEntering`) and exits on a fast slide
  (`sheetExiting`). Reduced motion fades both.

## Glass materials

```tsx
<Glass material="thin">...</Glass>            // lightest veil, weakest blur
<Glass>...</Glass>                             // regular (default)
<Glass material="thick">...</Glass>            // most opaque; same as legacy strong
<Glass material="thick" tint="#FFB547">...</Glass>  // #RRGGBB hue under the material
```

- `strong` still works and means `material="thick"`.
- Reduce Transparency gives a solid fallback. A `tint` stays opaque in that case.
- Tints are validated: anything other than `#RRGGBB` throws a `TypeError`.
- Text on glass or on a tint must reach 4.5:1 contrast (WCAG 2.2 AA). Test the tint before shipping.

## Pure helpers and tests

`motion.ts` and `glassMaterial.ts` are pure TypeScript with no React Native imports, so they are unit
tested under vitest (`pnpm --filter @kovil/ui test`).

## Not checked here

- No device or simulator run: Reanimated layout-builder chains and `GlassView tintColor` were written
  against the pinned versions but not type-checked locally (no local install).
