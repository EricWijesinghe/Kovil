import type { LegalLang } from "@/content/legal";

// Footer and business-page labels. Kept here (not in locale JSON) so the web footer ships without a locale merge.
export const LEGAL_COPY = {
  ko: {
    footerTitle: "사업자 정보",
    name: "상호",
    representative: "대표자",
    registrationNo: "사업자등록번호",
    mailOrderNo: "통신판매업 신고번호",
    address: "주소",
    cs: "고객센터",
    hosting: "호스팅 제공자",
    intermediary: "KOVIL은 통신판매중개자이며 통신판매의 당사자가 아닙니다. 상품, 거래정보 및 거래에 대한 책임은 개별 판매자에게 있습니다.",
    draftNotice: "법률 검토 전 초안입니다.",
    navTerms: "이용약관",
    navPrivacy: "개인정보처리방침",
    navRefund: "청약철회·환불",
    navYouth: "청소년보호정책",
    navSeller: "판매자 약관",
    navBusiness: "사업자 정보",
    effective: "시행일",
    version: "버전",
  },
  en: {
    footerTitle: "Business information",
    name: "Company",
    representative: "Representative",
    registrationNo: "Business registration no.",
    mailOrderNo: "Mail-order sales registration no.",
    address: "Address",
    cs: "Customer support",
    hosting: "Hosting provider",
    intermediary:
      "KOVIL is a mail-order intermediary and is not a party to mail-order sales. Sellers are responsible for their products and transactions.",
    draftNotice: "Draft pending legal review.",
    navTerms: "Terms of Service",
    navPrivacy: "Privacy Policy",
    navRefund: "Withdrawal and refunds",
    navYouth: "Youth Protection",
    navSeller: "Seller Terms",
    navBusiness: "Business information",
    effective: "Effective",
    version: "Version",
  },
} as const satisfies Record<LegalLang, Record<string, string>>;

export type LegalCopy = Record<keyof (typeof LEGAL_COPY)["en"], string>;
export const legalCopy = (lang: LegalLang): LegalCopy => LEGAL_COPY[lang];
