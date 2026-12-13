import { space, Txt } from "@kovil/ui";
import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { Switch, View } from "react-native";
import type { NoticeAudience } from "../../src/api/content";
import { useAction } from "../../src/hooks";
import { useT } from "../../src/i18n";
import { qk } from "../../src/queryKeys";
import { NOTICE_BODY_MAX, NOTICE_TITLE_MAX, validNotice } from "../../src/rules/forms";
import { kstStamp } from "../../src/rules/time";
import { contentApi } from "../../src/services";
import { SectionScreen } from "../../src/ui/Gate";
import { Input } from "../../src/ui/Input";
import { ConfirmSheet } from "../../src/ui/ConfirmSheet";
import { AButton, Panel, Row, SectionTitle, Tabs, Warn } from "../../src/ui/Kit";
import { Empty, ErrorBox, QueryView } from "../../src/ui/States";

/** a-notices (A-23): consumer notices are machine-translated per customer; seller notices go out in Korean with AlimTalk. */
export default function Notices() {
  const { t } = useT();
  const [audience, setAudience] = useState<NoticeAudience>("CONSUMER");
  const [title, setTitle] = useState("");
  const [body, setBody] = useState("");
  const [inbox, setInbox] = useState(true);
  const [done, setDone] = useState(false);
  const [confirming, setConfirming] = useState(false);
  const q = useQuery({ queryKey: qk.notices(audience), queryFn: () => contentApi.notices(audience) });
  const publish = useAction(contentApi.publishNotice, [qk.notices(audience)]);
  const tabs = [
    { key: "CONSUMER" as const, label: t("notice.consumer") },
    { key: "SELLER" as const, label: t("notice.seller") },
  ];
  // Publishing reaches every consumer or seller at once, so it always goes through a confirm step.
  const submit = async () => {
    await publish.mutateAsync([{ audience, title: title.trim(), body: body.trim(), inboxCopy: inbox }]);
    setTitle("");
    setBody("");
    setDone(true);
  };
  return (
    <SectionScreen
      section="notices"
      title={t("sec.notices")}
      header={
        <Tabs
          tabs={tabs}
          value={audience}
          onChange={(a) => {
            setAudience(a);
            setDone(false);
          }}
        />
      }
    >
      <Panel>
        <Txt variant="caption" dim>
          {t(audience === "CONSUMER" ? "notice.consumerHint" : "notice.sellerHint")}
        </Txt>
        <Input
          label={t("notice.title")}
          value={title}
          onChangeText={(v) => {
            setTitle(v);
            setDone(false);
          }}
          maxLength={NOTICE_TITLE_MAX}
        />
        <Input
          label={t("notice.body")}
          value={body}
          onChangeText={setBody}
          multiline
          maxLength={NOTICE_BODY_MAX}
        />
        {audience === "CONSUMER" ? (
          <View style={{ flexDirection: "row", alignItems: "center", justifyContent: "space-between" }}>
            <Txt>{t("notice.inbox")}</Txt>
            <Switch accessibilityLabel={t("notice.inbox")} value={inbox} onValueChange={setInbox} />
          </View>
        ) : null}
        {publish.isError ? <ErrorBox error={publish.error} /> : null}
        {done ? <Warn text={t("notice.published")} /> : null}
        <AButton
          label={t("notice.publish")}
          busy={publish.isPending}
          disabled={!validNotice(title, body)}
          onPress={() => setConfirming(true)}
        />
      </Panel>
      <ConfirmSheet
        visible={confirming}
        title={t("notice.confirmTitle")}
        confirmLabel={t("notice.publish")}
        textOptional
        warn={t(audience === "CONSUMER" ? "notice.confirmConsumer" : "notice.confirmSeller")}
        onClose={() => setConfirming(false)}
        onConfirm={submit}
      />
      <SectionTitle>{t("notice.recent")}</SectionTitle>
      <View style={{ marginHorizontal: -space.lg }}>
        <QueryView q={q}>
          {(rows) =>
            rows.length === 0 ? (
              <Empty />
            ) : (
              <>
                {rows.map((n) => (
                  <Row key={n.id} title={n.title} sub={[kstStamp(n.createdAt)]} />
                ))}
              </>
            )
          }
        </QueryView>
      </View>
    </SectionScreen>
  );
}
