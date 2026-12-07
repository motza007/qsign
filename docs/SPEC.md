# QSign — Technical & Product Specification (`docs/SPEC.md`)

- **App ID:** `qsign` (`com.pmdeveloper.qsign`)
- **Product Name:** QSign: Offline PDF Signer / QSign: เซ็นเอกสาร PDF ออฟไลน์
- **Engine:** `android-native` (`PdfRenderer` + `PdfDocument`, zero cloud upload)
- **Monetization:**
  - **Pro Lifetime:** SKU `qsign_pro_lifetime` (**฿79** / `$2.49` fallback, Work/B2B tier, Google Play Billing `8.0.0+`, offline cache + Restore Purchase).
  - **AdMob Rewarded + UMP:** App ID `ca-app-pub-9345246520898076~4634046743`, Rewarded Unit `"QSign Rewarded"` = `ca-app-pub-9345246520898076/3118105890` (+10 quota exports per rewarded ad).
  - **Daily Free Quota:** 6 signed PDF exports/day.
- **Core Capabilities:**
  1. **Multi-Page Offline PDF Renderer & Placer:** Opens any PDF via SAF (`ACTION_OPEN_DOCUMENT` or incoming `SEND`/`VIEW`), lets users navigate pages (`Prev / Next`), zoom-to-fit whole page overview by default, and tap anywhere to place elements.
  2. **Reusable Signature Vault:** Draw smooth pressure-styled pen signatures (Blue, Black, or Crimson ink) and save up to multiple reusable signatures locally.
  3. **Executive Stamps & Auto Date/Text:** Instant 1-tap stamps (`APPROVED`, `PAID`, `CONFIDENTIAL`, `สำเนาถูกต้อง`) plus Today's Date (`dd/MM/yyyy`) and custom text fields, draggable/scalable directly on the page before crisp vector-density `PdfDocument` export.
- **Target Compliance:** `compileSdk 36`, `targetSdk 36`, `minSdk 26`, R8 minified + shrunk, bilingual EN/TH.
