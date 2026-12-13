# Google Play listing checklist

Every step runs in the **KOVIL** Play Console developer account (account selector, top left). The DODA developer
account is not a target. Packages: `com.kovilstyle.app` (KOVIL) and `com.kovilstyle.manager` (KOVIL Manager, placeholder).

- [ ] KOVIL developer account selected; app created (default language English (United States), Korean listing added).
- [ ] Main store listing (EN and KO): name, short and full description from `listing-en.md` / `listing-ko.md`.
- [ ] Category Shopping (Manager: Business). Website https://kovilstyle.com, privacy policy https://kovilstyle.com/en/legal/privacy.
- [ ] Graphics per `screenshots-spec.md`: 512 icon, 1024 x 500 feature graphic, phone screenshots.
- [ ] App content: Data safety and target audience per `app-privacy-answers.md`, content rating questionnaire, ads = No,
      account deletion URL, government/financial features = No.
- [ ] Manager: distribute as a private or internal-testing-only app (staff only), not a public listing.
- [ ] Register the developer account as an **organization** (KOVIL, D-U-N-S); personal accounts must first run a 12-tester, 14-day closed test.
- [ ] Service account for the KOVIL Play account created and stored as the Play JSON secret (replaces the DODA-era one).
- [ ] Internal testing track: first build via `mobile-android-cd.yml` (manual dispatch, gated).
- [ ] Production rollout via `mobile-android-rollout.yml` (start, advance, halt) only after manual sign-off.
