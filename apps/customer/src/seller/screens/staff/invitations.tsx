import { Button, Empty, Failed, GlassCard, Screen, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import {
  acceptMyInvitation,
  declineMyInvitation,
  listMyInvitations,
  type StaffInvitation,
} from "../../../api/sellerStaff";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { listView } from "../../money/asyncView";
import { useAsyncData } from "../../money/useAsyncData";

/** Staff invitations addressed to the caller: accept (permissions start) or decline. */
export default function StaffInvitationsScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(listMyInvitations, token);
  const [errorKey, setErrorKey] = useState<string | null>(null);
  const view = listView(state);

  const respond = async (accept: boolean) => {
    if (!token) return;
    try {
      await (accept ? acceptMyInvitation(token) : declineMyInvitation(token));
      setErrorKey(null);
      reload();
    } catch {
      setErrorKey(accept ? "sellerStaff.invitations.acceptFailed" : "sellerStaff.invitations.declineFailed");
    }
  };

  return (
    <Screen>
      <Txt variant="title">{t("sellerStaff.invitations.title")}</Txt>
      {view === "error" ? (
        <Failed text={t("sellerStaff.loadFailed")} retryLabel={t("sellerStaff.retry")} onRetry={reload} />
      ) : null}
      {view === "empty" ? <Empty text={t("sellerStaff.invitations.empty")} icon="user" /> : null}
      {errorKey ? (
        <Txt variant="caption" tone={color.danger}>
          {t(errorKey)}
        </Txt>
      ) : null}
      {view === "ready" && state.status === "ready"
        ? state.data.map((invite) => <InvitationCard key={invite.id} invite={invite} onRespond={respond} />)
        : null}
    </Screen>
  );
}

function InvitationCard({
  invite,
  onRespond,
}: {
  invite: StaffInvitation;
  onRespond: (accept: boolean) => void;
}) {
  const { t } = useT();
  return (
    <GlassCard>
      <Txt variant="bodyLg">{invite.shopName}</Txt>
      <Txt variant="caption">{t(`sellerStaff.roles.${invite.role}`)}</Txt>
      <Txt variant="caption" dim>
        {t("sellerStaff.invitations.hint")}
      </Txt>
      <View style={styles.row}>
        <Button label={t("sellerStaff.invitations.accept")} onPress={() => onRespond(true)} />
        <Button kind="glass" label={t("sellerStaff.invitations.decline")} onPress={() => onRespond(false)} />
      </View>
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
