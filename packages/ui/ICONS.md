# Kovil icons

- `src/icons/paths.ts`: 32 original icons on a 24 grid, 2 px rounded stroke. Outline + filled (`fillable`).
- `src/icons/Icon.tsx`: static glyph renderer (react-native-svg). Label optional; omit for decorative icons.
- `src/icons/GlassIcon.tsx`: glass container, tiers `frosted | tile | jelly`, water ripple, jelly squash, sheen sweep. 44 pt minimum target.
- `src/icons/LiquidTabBar.tsx`: liquid-glass tab bar (spring capsule, velocity stretch, filled-icon lift, springing badge). Used by the customer app.
- `src/icons/LikeIcon.tsx`: liquid-fill heart with droplet burst. Used by the wishlist heart.
- `src/icons/motion-math.ts`: pure curves, reduced motion collapses to end state (`motionProgress`).
- `apps/customer/app/icons.tsx`: `/icons` showcase, demo mode only (redirects otherwise).

Not built yet: WebP pre-render pipeline (`scripts/render-icons.mjs` with @resvg/resvg-js, dependency added), blur-based frosted layers (react-native-svg has no blur), drag-to-select on the tab bar, category glyphs (tops, bottoms, etc.).
