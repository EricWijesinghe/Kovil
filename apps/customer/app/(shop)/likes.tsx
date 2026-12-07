import { Screen } from "@kovil/ui";
import { LikesList } from "../../src/likes/LikesList";
import { useSession } from "../../src/session/SessionProvider";

/** Likes tab: the buyer's wishlist. */
export default function LikesScreen() {
  const { token } = useSession();
  return <Screen>{token ? <LikesList token={token} /> : null}</Screen>;
}
