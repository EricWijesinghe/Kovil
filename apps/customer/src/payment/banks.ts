/** Banks offered for account transfer (ADR-051). Names are proper nouns, so they are not translated. */
export interface BankOption {
  readonly code: string;
  readonly name: string;
}

export const TRANSFER_BANKS: readonly BankOption[] = [
  { code: "004", name: "KB Kookmin" },
  { code: "088", name: "Shinhan" },
  { code: "020", name: "Woori" },
  { code: "081", name: "Hana" },
  { code: "011", name: "NH Nonghyup" },
  { code: "003", name: "IBK" },
  { code: "090", name: "KakaoBank" },
  { code: "089", name: "K bank" },
  { code: "092", name: "Toss Bank" },
];
