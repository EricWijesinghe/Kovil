import { Button, Chip, Field, Glass, Loading, Press, Txt, color, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { useT } from "../i18n";
import { deleteFitProfile, getFitProfile, saveFitProfile, type BodyShape } from "./fitApi";
import { BODY_SHAPES, fromFitProfile, toFitRequest, validateFitForm, type FitFormErrors, type FitFormInput } from "./fitProfile";
import { FitUsualSizes } from "./FitUsualSizes";

const EMPTY: FitFormInput = { bodyOptIn: false, height: "", weight: "", bodyShape: null, usualSizes: [] };

/** Opt-in fit profile: metrics only when the switch is on, plus usual sizes per category. */
export function FitProfileForm({ token }: { token: string }) {
  const { t } = useT();
  const [form, setForm] = useState<FitFormInput>(EMPTY);
  const [errors, setErrors] = useState<FitFormErrors>({});
  const [loading, setLoading] = useState(true);
  const [status, setStatus] = useState<"idle" | "saved" | "failed">("idle");

  useEffect(() => {
    let live = true;
    getFitProfile(token)
      .then((p) => { if (live) setForm(fromFitProfile(p)); })
      .catch(() => { if (live) setStatus("failed"); })
      .finally(() => { if (live) setLoading(false); });
    return () => { live = false; };
  }, [token]);

  const patch = (p: Partial<FitFormInput>) => setForm((f) => ({ ...f, ...p }));

  const save = async () => {
    const next = validateFitForm(form);
    setErrors(next);
    if (Object.keys(next).length > 0) return;
    try {
      setForm(fromFitProfile(await saveFitProfile(token, toFitRequest(form))));
      setStatus("saved");
    } catch {
      setStatus("failed");
    }
  };

  const remove = async () => {
    try {
      await deleteFitProfile(token);
      setForm(EMPTY);
      setStatus("saved");
    } catch {
      setStatus("failed");
    }
  };

  if (loading) return <Loading />;
  return (
    <View style={{ gap: space.lg }}>
      <Glass style={{ padding: space.lg, gap: space.md }}>
        <Press
          accessibilityRole="switch"
          accessibilityState={{ checked: form.bodyOptIn }}
          accessibilityLabel={t("fit.optIn.label")}
          onPress={() => patch({ bodyOptIn: !form.bodyOptIn })}
          highlight={false}
          style={{ flexDirection: "row", justifyContent: "space-between", alignItems: "center" }}
        >
          <Txt variant="body">{t("fit.optIn.label")}</Txt>
          <Txt variant="body" dim>{form.bodyOptIn ? t("fit.optIn.on") : t("fit.optIn.off")}</Txt>
        </Press>
        <Txt variant="caption" dim>{t("fit.optIn.help")}</Txt>
        {form.bodyOptIn ? (
          <View style={{ gap: space.md }}>
            <Field label={t("fit.height")} value={form.height} keyboardType="number-pad" accessibilityLabel={t("fit.height")}
              onChangeText={(v) => patch({ height: v })} error={errors.height ? t("fit.error.height") : undefined} />
            <Field label={t("fit.weight")} value={form.weight} keyboardType="number-pad" accessibilityLabel={t("fit.weight")}
              onChangeText={(v) => patch({ weight: v })} error={errors.weight ? t("fit.error.weight") : undefined} />
          </View>
        ) : null}
      </Glass>
      <Glass style={{ padding: space.lg, gap: space.md }}>
        <Txt variant="body">{t("fit.bodyShape")}</Txt>
        <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
          {BODY_SHAPES.map((shape: BodyShape) => (
            <Chip key={shape} label={t(`fit.shape.${shape}`)} selected={form.bodyShape === shape}
              onPress={() => patch({ bodyShape: form.bodyShape === shape ? null : shape })} />
          ))}
        </View>
      </Glass>
      <Glass style={{ padding: space.lg, gap: space.md }}>
        <Txt variant="body">{t("fit.usualSizes")}</Txt>
        <FitUsualSizes rows={form.usualSizes} onChange={(rows) => patch({ usualSizes: rows })}
          labels={{ category: t("fit.category"), size: t("fit.size"), add: t("fit.addSize"), remove: t("fit.removeSize") }} />
        {errors.usualSizes ? <Txt variant="caption" tone={color.danger}>{t("fit.error.usualSizes")}</Txt> : null}
      </Glass>
      {status === "saved" ? <Txt variant="caption" dim accessibilityLiveRegion="polite">{t("fit.saved")}</Txt> : null}
      {status === "failed" ? <Txt variant="caption" tone={color.danger} accessibilityLiveRegion="polite">{t("fit.failed")}</Txt> : null}
      <Button label={t("fit.save")} onPress={save} />
      <Button kind="glass" label={t("fit.delete")} onPress={remove} />
    </View>
  );
}
