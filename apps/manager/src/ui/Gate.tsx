import type { ReactNode } from "react";
import { sectionAllowed, type SectionKey } from "../auth/policy";
import { useMe } from "../auth/SessionProvider";
import { useT } from "../i18n";
import { Screen } from "./Screen";
import { Empty } from "./States";

/** Section screen with the console's role floor (UX only; the server checks every call). */
export function SectionScreen({
  section,
  title,
  children,
  onRefresh,
  refreshing,
  header,
  padded,
}: {
  section: SectionKey;
  title: string;
  children: ReactNode;
  onRefresh?: () => void;
  refreshing?: boolean;
  header?: ReactNode;
  padded?: boolean;
}) {
  const { t } = useT();
  const me = useMe();
  if (!sectionAllowed(me.role, section)) {
    return (
      <Screen back title={title}>
        <Empty text={t("err.forbidden")} />
      </Screen>
    );
  }
  return (
    <Screen
      back
      title={title}
      header={header}
      padded={padded ?? true}
      {...(onRefresh ? { onRefresh, refreshing: !!refreshing } : {})}
    >
      {children}
    </Screen>
  );
}
