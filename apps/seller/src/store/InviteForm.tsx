import { useState, type FormEvent } from "react";
import { useMutation } from "@tanstack/react-query";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { Button } from "../ui/Button";
import { Field, TextInput } from "../ui/Field";
import { Panel } from "../ui/Panel";
import { inviteStaff, type StaffRole } from "./storeApi";
import { STAFF_ROLES, validateInvite } from "./staffRules";

/** 직원 초대: phone and role are validated here and again by the server. */
export function InviteForm({ onInvited }: { readonly onInvited: () => void }) {
  const { t } = useT();
  const { session } = useAuth();
  const [phone, setPhone] = useState("");
  const [role, setRole] = useState<StaffRole>("PRODUCTS");
  const [touched, setTouched] = useState(false);
  const errors = validateInvite(phone, role);
  const hasErrors = errors.phone !== undefined || errors.role !== undefined;

  const invite = useMutation({
    mutationFn: () => inviteStaff(session!, phone, role),
    onSuccess: () => {
      setPhone("");
      setTouched(false);
      onInvited();
    },
  });

  const onSubmit = (event: FormEvent) => {
    event.preventDefault();
    setTouched(true);
    if (!hasErrors) invite.mutate();
  };

  return (
    <Panel title={t("staff.inviteTitle")}>
      <form onSubmit={onSubmit} noValidate className="grid grid-cols-[repeat(auto-fit,minmax(200px,1fr))] items-end gap-x-4">
        <Field label={t("staff.invitePhone")} error={touched && errors.phone !== undefined ? t("staff.err.phone") : undefined} hint={t("staff.inviteHint")}>
          <TextInput inputMode="tel" value={phone} onChange={(e) => setPhone(e.target.value)} invalid={touched && errors.phone !== undefined} />
        </Field>
        <Field label={t("staff.inviteRole")}>
          <select
            value={role}
            onChange={(e) => setRole(e.target.value as StaffRole)}
            className="h-10 w-full rounded-[10px] border border-[#dddddd] bg-canvas px-3 text-sm"
          >
            {STAFF_ROLES.filter((r) => r !== "REPRESENTATIVE").map((r) => (
              <option key={r} value={r}>
                {t(`staff.role.${r}`)}
              </option>
            ))}
          </select>
        </Field>
        <div className="mb-3">
          <Button type="submit" disabled={invite.isPending}>
            {t("staff.invite")}
          </Button>
        </div>
      </form>
      {invite.isError && (
        <p role="alert" className="text-sm text-red-600">
          {t("staff.inviteError")}
        </p>
      )}
    </Panel>
  );
}
