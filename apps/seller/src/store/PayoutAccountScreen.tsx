import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState, type FormEvent } from "react";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { Button } from "../ui/Button";
import { Field, TextInput } from "../ui/Field";
import { PageFrame } from "../ui/PageFrame";
import { Panel } from "../ui/Panel";
import { getPayoutAccount, putPayoutAccount } from "./storeApi";
import { BANKS, bankName, holdActive, normalizeAccountNo, payoutAccountError } from "./storeRules";
import { StoreTabs } from "./StoreTabs";

/** 스토어 설정 > 정산 계좌: owner registers or changes the payout account; payouts wait 24 h after a change. */
export function PayoutAccountScreen() {
  const { t, locale } = useT();
  const { session } = useAuth();
  const queryClient = useQueryClient();
  const key = ["seller", "payout-account", session?.me.id];
  const account = useQuery({ queryKey: key, queryFn: () => getPayoutAccount(session!), enabled: session !== null });
  const [bankCode, setBankCode] = useState("");
  const [accountNo, setAccountNo] = useState("");
  const [touched, setTouched] = useState(false);
  const error = payoutAccountError(bankCode, accountNo);

  const save = useMutation({
    mutationFn: () => putPayoutAccount(session!, bankCode, normalizeAccountNo(accountNo)),
    onSuccess: (next) => {
      queryClient.setQueryData(key, next);
      setAccountNo("");
      setTouched(false);
    },
  });

  const onSubmit = (event: FormEvent) => {
    event.preventDefault();
    setTouched(true);
    if (error === null) save.mutate();
  };

  const fmt = (iso: string) => new Date(iso).toLocaleString(locale === "ko" ? "ko-KR" : "en-US");
  const current = account.data ?? null;

  return (
    <PageFrame title={t("store.title")}>
      <StoreTabs active="payout" />
      {account.isError && (
        <div role="alert" className="mb-3.5 flex items-center gap-3 text-sm text-red-600">
          {t("payoutAccount.loadError")}
          <Button variant="outline" size="sm" onClick={() => void account.refetch()}>
            {t("store.retry")}
          </Button>
        </div>
      )}

      <Panel title={t("payoutAccount.currentTitle")}>
        {account.isPending && <p className="text-sm text-dim">{t("store.loading")}</p>}
        {!account.isPending && current === null && <p className="text-sm text-dim">{t("payoutAccount.none")}</p>}
        {current !== null && (
          <div className="text-sm">
            <p className="font-semibold">
              {bankName(current.bankCode)} {current.maskedAccount}
            </p>
            <p className="mt-1 text-xs text-dim">{t("payoutAccount.setAt", { at: fmt(current.setAt) })}</p>
            {holdActive(current.holdEndsAt, new Date()) && (
              <p className="mt-2 rounded-[10px] bg-[#FFF6E6] px-3 py-2 text-xs text-[#7A4A00]">
                {t("payoutAccount.holdUntil", { at: fmt(current.holdEndsAt) })}
              </p>
            )}
          </div>
        )}
      </Panel>

      <form onSubmit={onSubmit} noValidate>
        <Panel title={t(current === null ? "payoutAccount.registerTitle" : "payoutAccount.changeTitle")}>
          <div className="grid grid-cols-[repeat(auto-fit,minmax(220px,1fr))] gap-x-4">
            <Field label={t("payoutAccount.bank")} error={touched && error === "bank" ? t("payoutAccount.errBank") : undefined}>
              <select
                value={bankCode}
                onChange={(event) => setBankCode(event.target.value)}
                className="h-10 w-full rounded-[10px] border border-[#dddddd] bg-canvas px-3 text-sm"
              >
                <option value="">{t("payoutAccount.bankPlaceholder")}</option>
                {BANKS.map((bank) => (
                  <option key={bank.code} value={bank.code}>
                    {bank.name}
                  </option>
                ))}
              </select>
            </Field>
            <Field
              label={t("payoutAccount.accountNo")}
              error={touched && error === "account" ? t("payoutAccount.errAccount") : undefined}
              hint={t("payoutAccount.accountHint")}
            >
              <TextInput
                inputMode="numeric"
                autoComplete="off"
                value={accountNo}
                onChange={(event) => setAccountNo(event.target.value)}
                invalid={touched && error === "account"}
              />
            </Field>
          </div>
          <p className="mb-3 text-xs text-dim">{t("payoutAccount.holdNotice")}</p>
          {save.isError && (
            <p role="alert" className="mb-3 text-sm text-red-600">
              {t("payoutAccount.saveError")}
            </p>
          )}
          <Button type="submit" disabled={save.isPending}>
            {t("payoutAccount.save")}
          </Button>
        </Panel>
      </form>
    </PageFrame>
  );
}
