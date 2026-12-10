import type { Block } from "./posts";

// Versioned legal text in-repo (CMS kind LEGAL does not exist yet). Bump version + effectiveDate on every edit.
// Drafts: counsel review is a legal-gate (backlog F08-06, ADR-033); do not treat as final until signed off.
export const LEGAL_KINDS = ["terms", "privacy", "refund", "youth", "seller", "business"] as const;
export type LegalKind = (typeof LEGAL_KINDS)[number];

export type LegalLang = "ko" | "en";
export type LegalDoc = {
  version: string;
  effectiveDate: string;
  title: Record<LegalLang, string>;
  blocks: Record<LegalLang, Block[]>;
};

const h = (text: string): Block => ({ type: "heading", text });
const p = (text: string): Block => ({ type: "paragraph", text });

const TERMS: LegalDoc = {
  version: "2026.12-v1",
  effectiveDate: "2026-12-08",
  title: { ko: "이용약관", en: "Terms of Service" },
  blocks: {
    ko: [
      h("제1조 (목적)"),
      p("이 약관은 KOVIL(이하 '회사')이 제공하는 온라인 마켓플레이스 서비스의 이용 조건과 절차, 회사와 이용자의 권리·의무를 정합니다."),
      h("제2조 (회사의 지위)"),
      p("회사는 통신판매중개자이며, 판매자가 등록한 상품의 판매 당사자가 아닙니다. 상품, 거래정보 및 거래에 대한 책임은 개별 판매자에게 있습니다."),
      h("제3조 (계정)"),
      p("이용자는 정확한 정보로 가입해야 하며, 계정 정보를 제3자에게 양도하거나 공유할 수 없습니다."),
      h("제4조 (주문과 결제)"),
      p("주문 시 표시되는 가격, 수수료, 배송비는 결제 전에 확인할 수 있어야 합니다. 결제는 회사가 연동한 결제대행사를 통해 처리됩니다."),
      h("제5조 (청약철회 및 환불)"),
      p("청약철회와 환불은 별도 공지된 '청약철회·환불 정책'과 '전자상거래 등에서의 소비자보호에 관한 법률'을 따릅니다."),
      h("제6조 (금지행위)"),
      p("허위 정보 등록, 타인의 권리 침해, 불법 상품 판매, 서비스 운영을 방해하는 행위는 금지되며, 위반 시 이용이 제한될 수 있습니다."),
      h("제7조 (책임 제한)"),
      p("회사는 판매자가 등록한 상품의 품질·정확성에 대해 법령이 정한 범위를 넘어 보증하지 않습니다."),
      h("제8조 (준거법 및 관할)"),
      p("이 약관은 대한민국 법률에 따르며, 분쟁은 민사소송법상 관할 법원에 제기합니다."),
    ],
    en: [
      h("1. Purpose"),
      p("These terms govern use of the KOVIL online marketplace (the 'Company') and the rights and duties of the Company and users."),
      h("2. Role of the Company"),
      p("The Company is a mail-order intermediary and is not a party to sales made by sellers. Sellers are responsible for their products and transactions."),
      h("3. Accounts"),
      p("Users must register with accurate information and may not transfer or share account credentials."),
      h("4. Orders and payment"),
      p("Price, fees and shipping shown at checkout must be visible before payment. Payments are processed by the payment provider the Company integrates."),
      h("5. Withdrawal and refunds"),
      p("Withdrawal and refunds follow the Withdrawal and Refund Policy and the Act on Consumer Protection in Electronic Commerce."),
      h("6. Prohibited conduct"),
      p("False registration, infringement of others' rights, sale of illegal goods and interference with the service are prohibited. Access may be restricted for violations."),
      h("7. Limitation of liability"),
      p("The Company does not guarantee seller products beyond the scope set by law."),
      h("8. Governing law"),
      p("These terms are governed by the laws of the Republic of Korea. Disputes go to the competent court under the Civil Procedure Act."),
    ],
  },
};

const PRIVACY: LegalDoc = {
  version: "2026.12-v1",
  effectiveDate: "2026-12-08",
  title: { ko: "개인정보 처리방침", en: "Privacy Policy" },
  blocks: {
    ko: [
      h("1. 처리 목적"),
      p("회원 관리, 주문·결제·배송, 고객 문의 응대, 서비스 개선, 법령상 의무 이행을 위해 개인정보를 처리합니다."),
      h("2. 처리 항목"),
      p("필수: 이름, 이메일, 휴대전화번호, 배송지 정보, 주문·결제 기록. 선택: 체형 정보(동의한 경우에만)."),
      h("3. 보유 기간"),
      p("계정 삭제 요청 후 30일 보관 뒤 파기합니다. 전자상거래법 등 법령이 정한 기록은 해당 기간 동안 보관합니다."),
      h("4. 제3자 제공 및 위탁"),
      p("결제 처리, 본인확인, 문자·알림톡 발송, 배송 주소 검색, 오류 모니터링 등을 외부 업체에 위탁하며 목록은 고객센터에서 확인할 수 있습니다."),
      h("5. 국외 이전"),
      p("위탁 업무 수행을 위해 개인정보가 국외 클라우드 및 서비스 사업자에게 이전될 수 있습니다. 이전 항목과 국가는 정보주체에게 별도로 고지합니다."),
      h("6. 정보주체의 권리"),
      p("열람, 정정, 삭제, 처리정지를 요구할 수 있으며, 앱의 계정 설정 또는 고객센터를 통해 행사할 수 있습니다."),
      h("7. 안전성 확보 조치"),
      p("개인정보는 암호화하여 저장하고, 접근 권한을 최소화하며, 접근 기록을 관리합니다."),
      h("8. 개인정보 보호책임자"),
      p("고객센터 문의를 통해 개인정보 관련 문의를 접수합니다."),
    ],
    en: [
      h("1. Purposes"),
      p("Personal data is processed for membership, orders, payment and delivery, customer support, service improvement and legal compliance."),
      h("2. Items"),
      p("Required: name, email, mobile number, delivery address, order and payment records. Optional: body measurements (only with consent)."),
      h("3. Retention"),
      p("Data is kept 30 days after an account deletion request, then destroyed. Records required by law are kept for the legal period."),
      h("4. Third parties and processors"),
      p("Payment, identity checks, SMS and messaging, address search and error monitoring are outsourced to vendors. The list is available from customer support."),
      h("5. Overseas transfer"),
      p("Personal data may be transferred to overseas cloud and service providers to run outsourced work. Items and countries are disclosed to data subjects separately."),
      h("6. Your rights"),
      p("You may request access, correction, deletion or suspension, via account settings or customer support."),
      h("7. Security"),
      p("Data is encrypted at rest, access is minimized and access logs are kept."),
      h("8. Privacy officer"),
      p("Send privacy questions through customer support."),
    ],
  },
};

const REFUND: LegalDoc = {
  version: "2026.12-v2",
  effectiveDate: "2026-12-09",
  title: { ko: "청약철회 · 환불 정책", en: "Withdrawal and Refund Policy" },
  blocks: {
    ko: [
      h("1. 청약철회"),
      p("상품을 받은 날부터 7일 이내에 청약철회를 신청할 수 있습니다(전자상거래법 제17조)."),
      h("2. 청약철회가 제한되는 경우"),
      p("이용자의 책임으로 상품이 훼손되거나 사용·착용하여 재판매가 어려운 경우, 시간이 지나 재판매가 곤란한 경우, 맞춤 제작 상품 등은 법령에 따라 철회가 제한될 수 있습니다."),
      h("3. 환불 절차"),
      p("철회 또는 환불은 주문 상세에서 신청합니다. 환불은 결제 수단별 결제대행사의 정책에 따라 처리됩니다."),
      p("환불 금액은 실제 결제 금액에 비례해 계산되며, 쿠폰은 환불되지 않습니다."),
      h("4. 판매자 정책"),
      p("판매자가 별도로 정한 반품·교환 조건이 있으면 상품 상세에 표시되며, 법령에 반하는 조건은 적용되지 않습니다."),
      h("5. 회사의 역할"),
      p("회사는 통신판매중개자로서 환불 접수와 결제 취소를 중개하며, 판매자 귀책 사유는 판매자와 이용자 간에 정산됩니다."),
      h("6. 환불 금액 계산"),
      p("환불액은 철회·반품된 상품이 주문에서 차지하는 비율을 실제 결제 금액에 곱하여 계산합니다. 사용한 쿠폰은 환불되지 않으며 다시 지급되지 않습니다."),
    ],
    en: [
      h("1. Withdrawal"),
      p("You may withdraw within 7 days of receiving the product (Act on Consumer Protection in Electronic Commerce, art. 17)."),
      h("2. Limits on withdrawal"),
      p("Withdrawal may be limited where the product is damaged or used by you, cannot be resold, or is custom-made, as provided by law."),
      h("3. Refund process"),
      p("Request withdrawal or refund from order details. Refunds follow the policy of the payment provider for your payment method."),
      p("Refunds are proportional to the amount you paid. Coupons are not returned."),
      h("4. Seller policy"),
      p("Seller return or exchange terms are shown on the product page. Terms that conflict with law do not apply."),
      h("5. Role of the Company"),
      p("As a mail-order intermediary, the Company handles refund requests and payment cancellation. Seller-caused issues are settled between seller and user."),
      h("6. How refunds are calculated"),
      p("The refund is the amount actually paid multiplied by the share of the order that the withdrawn or returned items represent. Coupons used on the order are not refunded and are not reissued."),
    ],
  },
};

const YOUTH: LegalDoc = {
  version: "2026.12-v1",
  effectiveDate: "2026-12-08",
  title: { ko: "청소년 보호정책", en: "Youth Protection Policy" },
  blocks: {
    ko: [
      h("1. 기본 방침"),
      p("회사는 청소년이 유해한 정보와 거래로부터 보호받도록 '청소년보호법'과 관련 지침을 준수합니다."),
      h("2. 유해 정보 차단"),
      p("청소년 유해 매체물과 청소년에게 유해한 상품·광고는 게시하지 않으며, 신고된 콘텐츠는 신속히 검토합니다."),
      h("3. 청소년 거래 제한"),
      p("청소년의 주류·담배 등 법령상 제한 상품 거래는 허용하지 않으며, 연령 제한이 필요한 상품은 법정대리인 동의 절차를 거칩니다."),
      h("4. 보호책임자"),
      p("청소년 보호책임자 문의는 고객센터를 통해 접수합니다."),
      h("5. 신고"),
      p("유해 콘텐츠나 불법 거래를 발견하면 상품 또는 콘텐츠의 신고 기능이나 고객센터로 알려 주세요."),
    ],
    en: [
      h("1. Principle"),
      p("The Company complies with the Juvenile Protection Act and related guidelines to protect minors from harmful information and transactions."),
      h("2. Blocking harmful content"),
      p("Harmful media and products or ads harmful to minors are not posted. Reported content is reviewed promptly."),
      h("3. Restricted transactions"),
      p("Transactions in age-restricted goods such as alcohol and tobacco are not allowed for minors. Age-gated goods require guardian consent."),
      h("4. Youth protection officer"),
      p("Contact the youth protection officer through customer support."),
      h("5. Reporting"),
      p("Report harmful content or illegal transactions using the report feature or through customer support."),
    ],
  },
};

const SELLER: LegalDoc = {
  version: "2026.12-v1",
  effectiveDate: "2026-12-08",
  title: { ko: "판매자 약관", en: "Seller Terms" },
  blocks: {
    ko: [
      p("[법률 검토 초안] 아래 [TBD] 항목은 금액·비율이 확정되기 전까지 비워 둔 칸입니다."),
      h("1. 결제수단별 판매 수수료"),
      p("판매 수수료는 결제수단별로 다르게 적용됩니다. 적용 수수료율은 정산 화면의 주문별 내역에 표시합니다."),
      p("신용·체크카드 [TBD]% · 간편결제 [TBD]% · 가상계좌 [TBD]% · 기타 결제수단 [TBD]%"),
      h("2. 귀책별 비용 부담표"),
      p("판매자 귀책(상품 하자·불일치, 오배송, 판매자 사유의 취소·반품 등)으로 발생한 환불액과 반품 배송비 등 비용은 판매자 정산금에서 차감합니다."),
      p("귀책이 불분명한 경우 회사가 부담하며, 회사 부담은 건당 [TBD]원을 한도로 합니다. 한도를 넘는 부분은 판매자와 협의합니다."),
      h("3. 일부 품절 시 배송비"),
      p("주문 일부가 품절되어 배송비 기준에 미달하게 된 경우, 다시 받지 않는 배송비 차액은 판매자가 부담하며 고객에게 청구하지 않습니다."),
      h("4. 실측 기준"),
      p("판매자가 입력한 실측값이 사이즈 기준입니다. 실측값을 입력하지 않은 상품은 상품 상세 이미지 속 사이즈표가 기준입니다."),
    ],
    en: [
      p("[Counsel draft] Items marked [TBD] stay blank until amounts and rates are confirmed."),
      h("1. Fees by payment method"),
      p("Sales fees differ by payment method. The rate applied to each order is shown in the order detail on the settlement screen."),
      p("Credit and debit cards [TBD]% · Easy pay [TBD]% · Virtual account [TBD]% · Other methods [TBD]%"),
      h("2. Cost allocation by fault"),
      p("Costs caused by the seller (product defects or mismatch, wrong delivery, cancellation or return for seller reasons), including refunds and return shipping, are deducted from the seller's settlement."),
      p("Where fault is unclear, the Company bears the cost up to [TBD] KRW per case. Amounts above that limit are agreed with the seller."),
      h("3. Shipping fee on partial sold-out"),
      p("If a partial sold-out drops an order below the shipping threshold, the shipping difference that is no longer covered is borne by the seller and is not charged to the customer."),
      h("4. Measurement basis"),
      p("The measurements the seller enters are the size basis. For products without entered measurements, the size chart in the product detail images is the basis."),
    ],
  },
};

export const LEGAL_DOCS: Record<Exclude<LegalKind, "business">, LegalDoc> = {
  terms: TERMS,
  privacy: PRIVACY,
  refund: REFUND,
  youth: YOUTH,
  seller: SELLER,
};

export const isLegalKind = (value: string): value is LegalKind => (LEGAL_KINDS as readonly string[]).includes(value);

/** Pure: content in the requested language, English for every other locale until translated. */
export const legalLang = (locale: string): LegalLang => (locale === "ko" ? "ko" : "en");
