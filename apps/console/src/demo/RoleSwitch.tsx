import type { Role } from "../auth/policy";
import { setDemoRole } from "./session";

// Demo-only role switcher (rendered under `__DEMO__` in Shell). Reload re-runs the session query with the new role.
const DEMO_ROLES: Role[] = ["STAFF", "ADMIN", "DEVELOPER"];

export function DemoRoleSwitch({ current }: { current: Role }) {
  return (
    <label className="flex items-center justify-between gap-2 px-2 text-xs text-white/[0.74]">
      <span>Demo role</span>
      <select
        className="min-h-9 rounded-lg border border-white/20 bg-night px-2 text-sm text-white"
        value={current}
        onChange={(e) => {
          setDemoRole(e.target.value as Role);
          window.location.reload();
        }}
      >
        {DEMO_ROLES.map((role) => (
          <option key={role} value={role}>{role}</option>
        ))}
      </select>
    </label>
  );
}
