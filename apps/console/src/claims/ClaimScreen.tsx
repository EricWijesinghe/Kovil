import { useQuery } from "@tanstack/react-query";
import { useParams } from "@tanstack/react-router";
import { createApiClient } from "../api/client";
import { env } from "../api/instance";
import { createChatEscalationApi } from "../chat/chatEscalationApi";
import { LOCALE, t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { PageTitle } from "../ui/primitives";
import { ClaimConversation } from "./ClaimConversation";
import { createClaimApi } from "./claimApi";
import { ClaimQueue } from "./ClaimQueue";
import { ClaimSidePanel } from "./ClaimSidePanel";

const client = createApiClient(env, navigator.language);
const claimApi = createClaimApi(client);
const chatApi = createChatEscalationApi(client);

/** A-16 claim mediation: claim queue, translated conversation, questionnaire and judgment. */
export function ClaimScreen() {
  return <Gate min="STAFF" perm="admin:return:read">{() => <ClaimView />}</Gate>;
}

function ClaimView() {
  const { id = "" } = useParams({ strict: false });
  const queue = useQuery({ queryKey: ["claims", "help"], queryFn: () => claimApi.helpClaims() });
  const claim = useQuery({ queryKey: ["claims", "one", id], queryFn: () => claimApi.claim(id), enabled: id !== "" });
  const history = useQuery({
    queryKey: ["claims", "history", claim.data?.orderId, LOCALE],
    queryFn: () => chatApi.orderMessages(claim.data?.orderId ?? "", LOCALE),
    enabled: claim.data !== undefined,
  });
  return (
    <>
      <PageTitle>{t("claim.title")}</PageTitle>
      <div className="grid gap-4 lg:grid-cols-[260px_minmax(0,1fr)_300px]">
        <ClaimQueue query={queue} selectedId={id} />
        <ClaimConversation claim={claim} history={history} chatApi={chatApi} />
        {claim.data ? <ClaimSidePanel key={claim.data.id} api={claimApi} claim={claim.data} /> : null}
      </div>
    </>
  );
}
