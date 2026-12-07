import { Screen } from "@kovil/ui";
import { FollowFeed } from "../../src/likes/FollowFeed";
import { FollowingList } from "../../src/likes/FollowingList";
import { useSession } from "../../src/session/SessionProvider";

/** Following shops: followed shops and their newest products. */
export default function FollowingScreen() {
  const { token } = useSession();
  return (
    <Screen>{token ? <><FollowingList token={token} /><FollowFeed token={token} /></> : null}</Screen>
  );
}
