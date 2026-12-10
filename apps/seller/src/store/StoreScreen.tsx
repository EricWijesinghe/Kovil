import { useQuery } from "@tanstack/react-query";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { Button } from "../ui/Button";
import { PageFrame } from "../ui/PageFrame";
import { getStore } from "./storeApi";
import { StoreForm } from "./StoreForm";
import { StoreTabs } from "./StoreTabs";

export function StoreScreen() {
  const { t } = useT();
  const { session } = useAuth();
  const store = useQuery({
    queryKey: ["seller", "store", session?.me.id],
    queryFn: () => getStore(session!),
    enabled: session !== null,
  });

  return (
    <PageFrame title={t("store.title")}>
      <StoreTabs active="store" />
      {store.isError && (
        <div role="alert" className="mb-3.5 flex items-center gap-3 text-sm text-red-600">
          {t("store.loadError")}
          <Button variant="outline" size="sm" onClick={() => void store.refetch()}>
            {t("store.retry")}
          </Button>
        </div>
      )}
      {store.isPending && <p className="text-sm text-dim">{t("store.loading")}</p>}
      {store.data !== undefined && <StoreForm initial={store.data} />}
    </PageFrame>
  );
}
