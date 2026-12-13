import { space } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { sectionAllowed } from "../../../src/auth/policy";
import { useMe } from "../../../src/auth/SessionProvider";
import { useT } from "../../../src/i18n";
import { groupDigits } from "../../../src/i18n/translate";
import { qk } from "../../../src/queryKeys";
import { orderSearchParams, validOrderSearch, validSearch } from "../../../src/rules/forms";
import { kstStamp } from "../../../src/rules/time";
import { contentApi, opsApi } from "../../../src/services";
import { Input } from "../../../src/ui/Input";
import { AButton, Row, Tabs } from "../../../src/ui/Kit";
import { Screen } from "../../../src/ui/Screen";
import { Paged, usePaged } from "../../../src/ui/Paged";

type Mode = "members" | "orders";

/** A-22 member search (PII masked) and A-17 order search by order or tracking number. */
export default function Search() {
  const { t } = useT();
  const me = useMe();
  const modes = [
    { key: "members" as const, label: t("sec.userLookup") },
    { key: "orders" as const, label: t("sec.orders") },
  ].filter((m) => sectionAllowed(me.role, m.key === "members" ? "userLookup" : "orders"));
  const [mode, setMode] = useState<Mode>(modes[0]?.key ?? "members");
  const [draft, setDraft] = useState("");
  const [query, setQuery] = useState("");
  const valid = mode === "members" ? validSearch : validOrderSearch;
  return (
    <Screen
      title={t("tab.search")}
      padded={false}
      header={
        modes.length > 1 ? (
          <Tabs
            tabs={modes}
            value={mode}
            onChange={(m) => {
              setMode(m);
              setQuery("");
            }}
          />
        ) : null
      }
    >
      <View style={{ flexDirection: "row", gap: space.sm, padding: space.lg, alignItems: "flex-end" }}>
        <View style={{ flex: 1 }}>
          <Input
            testID="search-input"
            placeholder={t(mode === "members" ? "member.searchPlaceholder" : "order.searchPlaceholder")}
            value={draft}
            onChangeText={setDraft}
            autoCapitalize="none"
            autoCorrect={false}
            returnKeyType="search"
            onSubmitEditing={() => setQuery(draft.trim())}
          />
        </View>
        <AButton
          kind="o"
          label={t("order.search")}
          disabled={!valid(draft)}
          onPress={() => setQuery(draft.trim())}
        />
      </View>
      {valid(query) ? mode === "members" ? <Members q={query} /> : <Orders q={query} /> : null}
    </Screen>
  );
}

function Members({ q }: { q: string }) {
  const { t } = useT();
  const r = usePaged(qk.members(q), (cursor) => contentApi.searchUsers(q, cursor));
  return (
    <Paged
      q={r}
      render={(u) => (
        <Row
          key={u.id}
          title={`${u.displayName} · ${u.id}`}
          onPress={() => router.push(`/members/${encodeURIComponent(u.id)}` as never)}
          sub={[
            [u.emailMasked, u.phoneMasked, u.nationalityCode].filter(Boolean).join(" · "),
            [
              u.joinedAt ? t("member.joined", { date: kstStamp(u.joinedAt) }) : null,
              t("member.orders", { n: u.orderCount }),
            ]
              .filter(Boolean)
              .join(" · "),
          ]}
        />
      )}
    />
  );
}

function Orders({ q }: { q: string }) {
  const { t, code } = useT();
  const r = usePaged(qk.orders(q), (cursor) => opsApi.orders(orderSearchParams(q), cursor));
  return (
    <Paged
      q={r}
      render={(o) => (
        <Row
          key={o.id}
          title={o.orderNo}
          onPress={() => router.push(`/orders/${encodeURIComponent(o.id)}` as never)}
          sub={[
            `${code("order.status.", o.status)} · ${t("c.krw", { amount: groupDigits(o.totalKrw) })}`,
            kstStamp(o.createdAt),
          ]}
        />
      )}
    />
  );
}
