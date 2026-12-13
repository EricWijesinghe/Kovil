/** Banks offered for account transfer (c-checkout-bank). Labels are bank names, kept as in the prototype, not translated. */
export interface TransferBank {
  readonly code: string;
  readonly label: string;
}

export const TRANSFER_BANKS: readonly TransferBank[] = [
  { code: "KOOKMIN", label: "KB" },
  { code: "SHINHAN", label: "Shinhan" },
  { code: "WOORI", label: "Woori" },
  { code: "HANA", label: "Hana" },
  { code: "NONGHYEOP", label: "NH" },
  { code: "KAKAOBANK", label: "Kakao" },
  { code: "TOSSBANK", label: "Toss" },
  { code: "IBK", label: "IBK" },
];

export const isTransferBank = (code: string | null): boolean => code !== null && TRANSFER_BANKS.some((b) => b.code === code);
