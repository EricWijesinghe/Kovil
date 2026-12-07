import { Screen } from "@kovil/ui";
import { FitProfileForm } from "../../../src/fit/FitProfileForm";
import { useSession } from "../../../src/session/SessionProvider";

/** Customer fit profile: opt-in body metrics, body shape, usual sizes. */
export default function FitProfileScreen() {
  const { token } = useSession();
  return <Screen>{token ? <FitProfileForm token={token} /> : null}</Screen>;
}
