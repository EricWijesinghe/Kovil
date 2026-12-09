import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { Button } from "../ui/Button";
import { PageFrame } from "../ui/PageFrame";
import { Panel } from "../ui/Panel";
import { canManageStaff } from "./staffRules";
import { StaffTable } from "./StaffTable";
import { StoreTabs } from "./StoreTabs";
import { InviteForm } from "./InviteForm";
import { changeStaffRole, getMyAccess, listStaff, removeStaff, type StaffRole } from "./storeApi";

export function StaffScreen() {
  const { t } = useT();
  const { session } = useAuth();
  const queryClient = useQueryClient();
  const scope = session?.me.id;
  const access = useQuery({ queryKey: ["seller", "staff", "me", scope], queryFn: () => getMyAccess(session!), enabled: session !== null });
  const staff = useQuery({ queryKey: ["seller", "staff", scope], queryFn: () => listStaff(session!), enabled: session !== null });
  const refresh = () => void queryClient.invalidateQueries({ queryKey: ["seller", "staff", scope] });

  const changeRole = useMutation({
    mutationFn: ({ id, role }: { readonly id: string; readonly role: StaffRole }) => changeStaffRole(session!, id, role),
    onSuccess: refresh,
  });
  const remove = useMutation({ mutationFn: (id: string) => removeStaff(session!, id), onSuccess: refresh });

  const manage = access.data !== undefined && canManageStaff(access.data);
  const failed = staff.isError || access.isError;

  return (
    <PageFrame title={t("staff.title")}>
      <StoreTabs active="staff" />
      {failed && (
        <div role="alert" className="mb-3.5 flex items-center gap-3 text-sm text-red-600">
          {t("staff.loadError")}
          <Button variant="outline" size="sm" onClick={refresh}>
            {t("staff.retry")}
          </Button>
        </div>
      )}
      {manage && <InviteForm onInvited={refresh} />}
      <Panel title={t("staff.listTitle")}>
        {staff.isPending && <p className="text-sm text-dim">{t("staff.loading")}</p>}
        {staff.data !== undefined && (
          <StaffTable
            staff={staff.data}
            canManage={manage}
            onRoleChange={(id, role) => changeRole.mutate({ id, role })}
            onRemove={(id) => remove.mutate(id)}
            busy={changeRole.isPending || remove.isPending}
          />
        )}
        {(changeRole.isError || remove.isError) && (
          <p role="alert" className="mt-3 text-sm text-red-600">
            {t("staff.actionError")}
          </p>
        )}
        <p className="mt-3 text-xs text-dim">{t("staff.note")}</p>
      </Panel>
    </PageFrame>
  );
}
