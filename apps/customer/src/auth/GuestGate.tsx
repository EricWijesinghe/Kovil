import { Button, GlassCard, Screen, Txt, space } from "@kovil/ui";
import { useLoginGate } from "./LoginSheet";

/** Stands in for a member-only screen: explains why, and opens the login sheet that returns to `returnTo` (C-04). */
export function GuestGate({ text, signInLabel, returnTo }: { text: string; signInLabel: string; returnTo?: string }) {
  const requireLogin = useLoginGate();
  return (
    <Screen>
      <GlassCard style={{ padding: space.xl, gap: space.md }}>
        <Txt variant="title">{text}</Txt>
        <Button label={signInLabel} onPress={() => requireLogin(returnTo)} />
      </GlassCard>
    </Screen>
  );
}
