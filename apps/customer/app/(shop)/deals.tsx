import { Screen } from "@kovil/ui";
import { DealsTab } from "../../src/deals/DealsTab";
import { useSession } from "../../src/session/SessionProvider";

/** Time deals: live and upcoming flash sales with countdowns. */
export default function DealsScreen() {
  const { token } = useSession();
  return <Screen>{token ? <DealsTab token={token} /> : null}</Screen>;
}
