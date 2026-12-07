import { Txt, color } from "@kovil/ui";
import { useEffect, useState } from "react";
import { useT } from "../i18n";
import { remaining } from "./countdown";

const TICK_MS = 1000;

const pad = (n: number) => String(n).padStart(2, "0");

/** Live countdown to a deal's end, corrected by the server clock offset. */
export function Countdown({ endsAt, serverOffsetMs = 0 }: { endsAt: string; serverOffsetMs?: number }) {
  const { t } = useT();
  const [now, setNow] = useState(() => Date.now() + serverOffsetMs);
  useEffect(() => {
    const id = setInterval(() => setNow(Date.now() + serverOffsetMs), TICK_MS);
    return () => clearInterval(id);
  }, [serverOffsetMs]);

  const left = remaining(endsAt, now);
  if (left.ended) {
    return <Txt variant="caption" dim>{t("timeDeal.ended")}</Txt>;
  }
  const spoken = t("timeDeal.timeLeft", { hours: left.hours, minutes: left.minutes, seconds: left.seconds });
  return (
    <Txt variant="bodyLg" tone={color.urgency.text} accessibilityRole="timer" accessibilityLabel={spoken}>
      {`${pad(left.hours)}:${pad(left.minutes)}:${pad(left.seconds)}`}
    </Txt>
  );
}
