import { Button, GlassCard, Screen, Txt } from "@kovil/ui";
import { useState } from "react";
import { Platform } from "react-native";
import { downloadBulkTemplate, uploadBulkFile, type BulkUploadResult } from "../../../api/sellerBulk";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";

const TEMPLATE_NAME = "kovil-products.xlsx";

/** Web only: the browser saves the blob and opens the file picker; native shows a notice. */
function saveBlob(blob: Blob, name: string): void {
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = name;
  link.click();
  URL.revokeObjectURL(url);
}

function pickFile(): Promise<File | null> {
  return new Promise((resolve) => {
    const input = document.createElement("input");
    input.type = "file";
    input.accept = ".xlsx";
    input.onchange = () => resolve(input.files?.[0] ?? null);
    input.click();
  });
}

/** Seller bulk registration: template download and filled-sheet upload with row errors. */
export default function SellerBulkScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [busy, setBusy] = useState<"download" | "upload" | null>(null);
  const [result, setResult] = useState<BulkUploadResult | null>(null);
  const [error, setError] = useState<string | null>(null);

  if (Platform.OS !== "web") {
    return (
      <Screen>
        <GlassCard>
          <Txt variant="body">{t("seller.bulk.webOnly")}</Txt>
        </GlassCard>
      </Screen>
    );
  }

  const run = async (kind: "download" | "upload") => {
    setBusy(kind);
    setError(null);
    setResult(null);
    try {
      if (kind === "download") {
        saveBlob(await downloadBulkTemplate(token ?? ""), TEMPLATE_NAME);
      } else {
        const file = await pickFile();
        if (file) setResult(await uploadBulkFile(file, token ?? ""));
      }
    } catch {
      setError(t("seller.bulk.error"));
    } finally {
      setBusy(null);
    }
  };

  const failed = result !== null && result.errors.length > 0;
  return (
    <Screen>
      <GlassCard strong>
        <Txt variant="bodyLg">{t("seller.bulk.title")}</Txt>
        <Txt variant="caption" dim>
          {t("seller.bulk.intro")}
        </Txt>
        <Txt variant="caption" dim>
          {t("seller.bulk.rules")}
        </Txt>
        <Txt variant="caption" dim>
          {t("seller.reg.basics.titleRule")}
        </Txt>
        <Txt variant="caption" dim>
          {t("seller.reg.basics.titleExample")}
        </Txt>
      </GlassCard>
      <Button
        label={t("seller.bulk.download")}
        kind="glass"
        busy={busy === "download"}
        disabled={busy !== null}
        onPress={() => run("download")}
      />
      <Button
        label={t("seller.bulk.upload")}
        busy={busy === "upload"}
        disabled={busy !== null}
        onPress={() => run("upload")}
      />
      {error !== null ? <Txt variant="caption">{error}</Txt> : null}
      {result !== null && !failed ? (
        <Txt variant="body">{t("seller.bulk.created", { count: result.created.length })}</Txt>
      ) : null}
      {failed ? (
        <GlassCard>
          <Txt variant="body">{t("seller.bulk.failed", { count: result.errors.length })}</Txt>
          {result.errors.map((e, i) => (
            <Txt key={`${e.row}-${e.field}-${i}`} variant="caption" dim>
              {t("seller.bulk.rowError", { row: e.row, field: e.field, message: e.message })}
            </Txt>
          ))}
        </GlassCard>
      ) : null}
    </Screen>
  );
}
