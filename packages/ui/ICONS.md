# Kovil icons

Status: geometry and motion math shipped. Renderer and glass tiers are blocked on dependencies (below).

- `src/icons/paths.ts`: 32 original icons on a 24 grid, 2 px rounded stroke. `fillable` = solid variant fills closed shapes; line-only icons thicken the stroke.
- `src/icons/motion-math.ts`: pure curves (liquid fill, droplet burst, ripple, bag wobble, metaball tab blob). `motionProgress(reduced, p)` collapses to an instant state change under reduced motion.
- Tests: `src/icons/icons.test.ts` (vitest).

Blocked:
- Renderer (`react-native-svg`) and the animated components (HeartButton fill, bag drop, tab blob, bell swing, search lens, check draw-on): new native dependency. A `package.json` change on main makes `pnpm install --frozen-lockfile` fail until the lockfile bot PR merges.
- Glass tiers (frosted layer, iridescent tiles, crystal jelly) need build-time WebP rendering (resvg or sharp) and a dependency decision.
