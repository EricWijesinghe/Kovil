import { Button } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { getMyReviewEligibility } from "../api/reviews";
import { useT } from "../i18n";

/** Order-detail entry point to the review screen. Shown only when the server says the caller is a verified buyer. */
export function ReviewEntryButton({ token, productId }: { token: string | undefined; productId: string }) {
  const { t } = useT();
  const [eligible, setEligible] = useState(false);
  useEffect(() => {
    if (!token) return;
    let live = true;
    getMyReviewEligibility(token, productId)
      .then((r) => { if (live) setEligible(r.eligible); })
      .catch(() => { if (live) setEligible(false); }); // shortcut: a failed check hides the entry point; the review screen still gates on the server
    return () => { live = false; };
  }, [token, productId]);
  if (!eligible) return null;
  return (
    <Button
      label={t("reviews.write")}
      kind="glass"
      onPress={() => router.push({ pathname: "/(shop)/review/[productId]", params: { productId } })}
    />
  );
}
