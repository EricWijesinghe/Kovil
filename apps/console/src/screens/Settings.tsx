import { useQuery } from "@tanstack/react-query";
import { useNavigate, useParams, useSearch } from "@tanstack/react-router";
import { useEffect, useState } from "react";
import { Gate } from "../ui/Gate";
import { Failed, Loading, Muted, PageTitle } from "../ui/primitives";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { settingsApi } from "../settings/api/instance";
import { CategoryScreen } from "../settings/screens/CategoryScreen";
import { SettingsPalette, useCtrlK } from "../settings/framework";
import { helpKey, labelKey } from "../settings/schema/types";
import { categoriesOf } from "../settings/schema/categories";
import { useSession } from "../auth/useSession";

const registryKey = ["settings", "registry"] as const;
const capsKey = ["settings", "caps"] as const;

/** Entry for `/settings`: category index, Ctrl+K search, and `?key=` deep links. */
export function SettingsScreen() {
  return <Gate min="ADMIN">{() => <SettingsIndex />}</Gate>;
}

/** Entry for `/settings/:group`. */
export function SettingsCategoryScreen() {
  const { group = "" } = useParams({ strict: false });
  return <Gate min="ADMIN">{() => <CategoryScreen group={group} />}</Gate>;
}

function SettingsIndex() {
  const navigate = useNavigate();
  const me = useSession();
  const focusKey = (useSearch({ strict: false }) as { key?: string }).key;
  const registry = useQuery({ queryKey: registryKey, queryFn: () => settingsApi.registry() });
  const caps = useQuery({ queryKey: capsKey, queryFn: () => settingsApi.capabilities() });
  const [paletteOpen, setPaletteOpen] = useState(false);
  useCtrlK(() => setPaletteOpen((open) => !open));

  const specs = registry.data?.specs;
  useEffect(() => {
    if (!focusKey || !specs) return;
    const group = specs.find((s) => s.key === focusKey)?.group;
    if (group) void navigate({ to: "/settings/$group", params: { group }, search: { key: focusKey } });
  }, [focusKey, specs, navigate]);

  if (registry.isPending || caps.isPending) return <Loading label={t("c.loading")} />;
  if (registry.isError || caps.isError) {
    return <Failed message={errorMessage(registry.error ?? caps.error)} retryLabel={t("c.retry")} onRetry={() => void registry.refetch()} />;
  }
  // Integrations has its own screen (vendor cards, write-only secrets), so it is linked once below.
  const groups = categoriesOf(registry.data.specs, caps.data ?? {}).filter((g) => g.group !== "integrations");
  return (
    <>
      <PageTitle>{t("o.settings")}</PageTitle>
      <Muted>{t("cn.settingsHint")}</Muted>
      <nav aria-label={t("cc.index.nav")} className="mt-4 grid gap-3 md:grid-cols-2 xl:grid-cols-3">
        {groups.map((g) => (
          <button
            key={g.group}
            type="button"
            onClick={() => void navigate({ to: "/settings/$group", params: { group: g.group } })}
            className="flex items-center justify-between rounded-2xl bg-white p-5 text-start  hover:brightness-[.99]"
          >
            <span className="text-[15px] font-semibold text-ink">{t(`cc.group.${g.group}`)}</span>
            <span className="text-sm tabular-nums text-dim">{g.count}</span>
          </button>
        ))}
        {me?.role === "DEVELOPER" ? (
          <button
            type="button"
            onClick={() => void navigate({ to: "/settings/integrations" })}
            className="flex items-center justify-between rounded-2xl bg-white p-5 text-start  hover:brightness-[.99]"
          >
            <span className="text-[15px] font-semibold text-ink">{t("cc.group.integrations")}</span>
          </button>
        ) : null}
      </nav>
      <SettingsPalette
        open={paletteOpen}
        specs={registry.data.specs}
        caps={caps.data ?? {}}
        copyOf={(key) => ({ label: t(labelKey(key)), help: t(helpKey(key)) })}
        onOpenKey={(key) => {
          setPaletteOpen(false);
          const group = registry.data.specs.find((s) => s.key === key)?.group;
          if (group) void navigate({ to: "/settings/$group", params: { group }, search: { key } });
        }}
        onClose={() => setPaletteOpen(false)}
      />
    </>
  );
}
