import { useT } from "../i18n";
import { Button } from "../ui/Button";
import { STAFF_ROLES } from "./staffRules";
import type { StaffMember, StaffRole } from "./storeApi";

/** 직원 list. Role and removal controls appear only for the representative. */
export function StaffTable({
  staff,
  canManage,
  onRoleChange,
  onRemove,
  busy,
}: {
  readonly staff: readonly StaffMember[];
  readonly canManage: boolean;
  readonly onRoleChange: (id: string, role: StaffRole) => void;
  readonly onRemove: (id: string) => void;
  readonly busy: boolean;
}) {
  const { t } = useT();
  if (staff.length === 0) return <p className="text-sm text-dim">{t("staff.empty")}</p>;

  return (
    <table className="w-full border-collapse text-left text-sm">
      <thead>
        <tr>
          <th className="font-semibold">{t("staff.colName")}</th>
          <th className="font-semibold">{t("staff.colPhone")}</th>
          <th className="font-semibold">{t("staff.colRole")}</th>
          {canManage && <th className="font-semibold">{t("staff.colActions")}</th>}
        </tr>
      </thead>
      <tbody>
        {staff.map((m) => (
          <tr key={m.id} className="border-t border-[#f4f4f5]">
            <td className="py-2.5">{m.displayName}</td>
            <td className="tabular-nums">{m.phone}</td>
            <td>
              {canManage && m.role !== "REPRESENTATIVE" ? (
                <select
                  aria-label={t("staff.colRole")}
                  value={m.role}
                  disabled={busy}
                  onChange={(e) => onRoleChange(m.id, e.target.value as StaffRole)}
                  className="h-8 rounded-lg border border-[#cccccc] bg-canvas px-2 text-sm"
                >
                  {STAFF_ROLES.filter((r) => r !== "REPRESENTATIVE").map((r) => (
                    <option key={r} value={r}>
                      {t(`staff.role.${r}`)}
                    </option>
                  ))}
                </select>
              ) : (
                t(`staff.role.${m.role}`)
              )}
            </td>
            {canManage && (
              <td>
                {m.role !== "REPRESENTATIVE" && (
                  <Button variant="outline" size="sm" disabled={busy} onClick={() => onRemove(m.id)}>
                    {t("staff.remove")}
                  </Button>
                )}
              </td>
            )}
          </tr>
        ))}
      </tbody>
    </table>
  );
}
