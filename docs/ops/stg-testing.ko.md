# 스테이징(stg) 테스트 안내

상태: 인프라와 웹 배포 워크플로는 PR #707 과 web-deploy-stg 브랜치에 있습니다. PR 머지 후 `stg` 대상 `infra-apply` 가 실행되기 전까지 아직 열리지 않습니다. 열리면 이 줄을 수정하세요.

## 접속 주소

| 앱 | 주소 | 비고 |
|---|---|---|
| API | https://stg-api.kovilstyle.com | 상태 확인: `/actuator/health` (200 이어야 함) |
| 고객 앱 (PWA) | https://stg-app.kovilstyle.com | 고객용 빌드 |
| 판매자 | https://stg-seller.kovilstyle.com | 고객 앱과 같은 빌드. 판매자 화면은 그 안의 `(seller)` 라우트에 있음. `apps/seller` 는 아직 main 에 없음 |
| 관리자 콘솔 | https://stg-console.kovilstyle.com | `apps/console` |

## 로그인 방법

- 이메일 OTP 로그인입니다. 인증번호는 테스트 주소로 발송되므로 오너(소유자)의 받은편지함에서 확인합니다.
- 테스트 계정 4개 (고객, 판매자, 관리자/오너, 재무) 는 오너가 보관하는 테스트 계정 시트에 있습니다. 시트는 오너에게 요청하세요. 계정 정보를 채팅, 티켓, 저장소에 붙여넣지 마세요.

## 가짜(모의)인 것

- 돈: 실제 결제나 송금이 일어나지 않습니다. 정산 지급은 모의 지급 공급자(`kovil.payout.provider` 기본값 `mock`)를 사용합니다.
- 결제: 토스는 모의(mock) 모드입니다. stg 에는 토스 테스트 키가 없으므로 실제 카드나 토스 결제는 완료되지 않습니다. 오너가 토스 테스트 키(`kovil/stg/*` 시크릿)를 추가하기 전까지 결제 단계는 검증되지 않은 것으로 보세요.
- 택배: 모의 택배 어댑터를 사용합니다. 운송장 번호가 `D` 로 끝나면 배송완료(DELIVERED), 그 외에는 배송중(IN_TRANSIT) 으로 표시됩니다.
- 암호화 키 (Secrets Manager 의 `kovil/stg/*`) 는 스테이징 전용으로 새로 만든 값입니다. Turnstile 은 Cloudflare 의 항상 통과하는 테스트 시크릿을 씁니다.
- 데이터: 테스트 용도입니다. 실제 고객 정보나 실제 계좌를 입력하지 마세요.

## 인프라 (운영용)

- 계정 007303174696, 리전 ap-northeast-2. 모든 리소스는 `kovil-stg-*` 이름과 `Project=KOVIL`, `env=stg` 태그를 씁니다.
- Fargate 태스크 1개 (0.5 vCPU, 1 GB), 공인 서브넷과 공인 IP 사용, NAT 게이트웨이 없음. RDS `db.t4g.micro`, 단일 AZ, 20 GB, 백업 7일.
- 월 예산 경보 $75 (`kovil-stg-monthly`), 알람은 오너의 알림 주소로 발송.
- 적용: `infra-apply` 워크플로를 `env=stg` 로 수동 실행. 값은 `STG_LOCAL_TFVARS` 시크릿에서 가져옵니다.
