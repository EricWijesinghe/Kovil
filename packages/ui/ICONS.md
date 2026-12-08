# Kovil icons

- `src/icons/paths.ts`: 32 original icons on a 24 grid, 1.8 px rounded stroke (`ICON_STROKE`). Outline + filled (`fillable`).
- `src/icons/Icon.tsx`: static glyph renderer (react-native-svg). Label optional; omit for decorative icons.
- `src/icons/GlassIcon.tsx`: glass container, tiers `frosted | tile | jelly` (jelly: iridescence drift, chromatic rim, specular dot), water ripple, jelly squash, sheen sweep. 44 pt minimum target.
- `src/icons/LiquidTabBar.tsx`: liquid-glass tab bar (spring capsule, velocity stretch, drag with fling projection and rubber-band via `tab-drag.ts`, filled-icon lift, springing badge). Used by the customer app.
- `apps/web/components/LiquidSegmented.tsx`: web segmented control, same capsule (pointer drag, arrow keys, ResizeObserver).
- Category glyphs: tops, bottoms, outer, dress, shoes, accessories, food, daily-goods, points, support, orders, seller. Used by customer home category tiles.
- `src/icons/LikeIcon.tsx`: liquid-fill heart with droplet burst. Used by the wishlist heart.
- `src/icons/motion-math.ts`: pure curves, reduced motion collapses to end state (`motionProgress`).
- `apps/customer/app/icons.tsx`: `/icons` showcase, demo mode only (redirects otherwise).

Not built yet: WebP pre-render pipeline (@resvg/resvg-js is a devDependency but renders PNG only; WebP needs another encoder and committed outputs), blur-based frosted layers (react-native-svg has no blur), the 'jelly' specular is a static dot, not a sweep.
