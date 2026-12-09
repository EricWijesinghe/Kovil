import { Button, Empty, Failed, Field, GlassCard, ListSkeleton, Screen, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { changeStaffRole, inviteStaff, listStaff, removeStaff, type StaffMember, type StaffRole } from "../../../api/sellerStaff";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { listView } from "../../money/asyncView";
import { SellerFadeIn } from "../../money/SellerFadeIn";
import { useAsyncData } from "../../money/useAsyncData";
import { ROLE_PERMISSION_KEYS, STAFF_ROLES, runInvite, runRoleChange, type StaffApi } from "../../staff/logic";

/** Seller staff: invite by phone, change role, remove. Settlement and sales stay with the representative. */
export default function StaffScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(listStaff, token);
  const view = listView(state);
  const staff = state.status === "ready" ? state.data : [];
  const [phone, setPhone] = useState("");
  const [inviteRole, setInviteRole] = useState<StaffRole>("PRODUCTS");
  const [errorKey, setErrorKey] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const api = (): StaffApi => ({
    invite: (p, r) => inviteStaff(token ?? "", p, r),
    changeRole: (id, r) => changeStaffRole(token ?? "", id, r),
  });

  const invite = async () => {
    if (!token) return;
    setBusy(true);
    const result = await runInvite(api(), phone, inviteRole);
    setBusy(false);
    if (result.ok) {
      setPhone("");
      setErrorKey(null);
      reload();
    } else setErrorKey(result.errorKey);
  };

  const changeRole = async (member: StaffMember, next: StaffRole) => {
    const result = await runRoleChange(api(), member.role, member.id, next);
    if (result.ok) reload();
    else setErrorKey(result.errorKey);
  };

  const remove = async (member: StaffMember) => {
    if (!token) return;
    try {
      await removeStaff(token, member.id);
      reload();
    } catch {
      setErrorKey("sellerStaff.errors.removeFailed");
    }
  };

  return (
    <Screen>
      <Txt variant="title">{t("sellerStaff.title")}</Txt>
      <GlassCard strong>
        <Field label={t("sellerStaff.invite.phone")} value={phone} keyboardType="phone-pad" onChangeText={setPhone} />
        <View style={styles.row}>
          {STAFF_ROLES.map((role) => (
            <Button
              key={role}
              label={t(`sellerStaff.roles.${role}`)}
              kind={role === inviteRole ? "primary" : "glass"}
              onPress={() => setInviteRole(role)}
            />
          ))}
        </View>
        <Txt variant="caption" dim>{t("sellerStaff.invite.hint")}</Txt>
        <Button label={t("sellerStaff.invite.submit")} onPress={invite} busy={busy} />
      </GlassCard>
      {errorKey ? <Txt variant="caption" tone={color.danger}>{t(errorKey)}</Txt> : null}
      {view === "loading" ? <ListSkeleton rows={3} /> : null}
      {view === "error" ? <Failed text={t("sellerStaff.loadFailed")} retryLabel={t("sellerStaff.retry")} onRetry={reload} /> : null}
      {view === "empty" ? <Empty text={t("sellerStaff.empty")} icon="user" /> : null}
      {view === "ready" ? (
        <SellerFadeIn>
          {staff.map((member) => (
            <GlassCard key={member.id}>
              <Txt variant="bodyLg">{member.displayName ?? member.phone}</Txt>
              <Txt variant="caption" dim>{member.phone}</Txt>
              <Txt variant="caption">{t(`sellerStaff.roles.${member.role}`)}</Txt>
              <Txt variant="caption" dim>
                {ROLE_PERMISSION_KEYS[member.role].map((p) => t(`sellerStaff.permissions.${p}`)).join(" · ")}
              </Txt>
              <Txt variant="caption" dim>
                {t("sellerStaff.access.settlement")}: {member.role === "REPRESENTATIVE" ? t("sellerStaff.access.settlementEdit") : "—"}
              </Txt>
              <View style={styles.row}>
                {STAFF_ROLES.filter((r) => r !== member.role).map((r) => (
                  <Button key={r} kind="glass" label={t("sellerStaff.changeTo", { role: t(`sellerStaff.roles.${r}`) })} onPress={() => changeRole(member, r)} />
                ))}
                <Button kind="glass" label={t("sellerStaff.remove")} onPress={() => remove(member)} />
              </View>
            </GlassCard>
          ))}
        </SellerFadeIn>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
