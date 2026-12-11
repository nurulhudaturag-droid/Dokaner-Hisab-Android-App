# 📱 Dokaner Hisab — Android (দোকানের হিসাব)

A lightweight native Android client for the **Dokaner Hisab** shop-accounting web app.
It connects to your existing server (any URL), logs in, and lets you run the whole shop
from your phone: sales, services, recharge, purchases, expenses, dues, products,
customers, suppliers, investments, cash/transfer/loans/withdrawals, and entry history.

- **Server-agnostic:** paste any server link on first launch; change it anytime from Settings.
- **Cookie + CSRF session:** mirrors the web app's `dh_session` / `dh_csrf` cookie auth.
- **Offline-ready:** reads are cached; entries made offline are queued and synced when back online.
- **Bangla-first UI**, integer-paisa money, Asia/Dhaka dates.
- **Self-update** from this repo's GitHub Releases (no Play Store).

## 📥 Download & Install (latest build)

**[⬇️ Download DokanerHisab.apk](https://github.com/nurulhudaturag-droid/Dokaner-Hisab-Android-App/releases/latest/download/DokanerHisab.apk)** — this link always points to the newest release.

Past builds & release notes: **[Releases](https://github.com/nurulhudaturag-droid/Dokaner-Hisab-Android-App/releases/latest)**

**On your phone:**
1. Open the APK link above in Chrome — the APK (~13 MB) downloads.
2. Tap the downloaded file; if prompted, allow **Install unknown apps** for Chrome/Files.
3. Install → open **দোকানের হিসাব** → paste your server link → log in.

The app checks this repo on launch and pops an **in-app update** dialog whenever a newer version is published.

## Build

Requires JDK 17+ and Android SDK 36.

```sh
chmod +x gradlew
./gradlew :app:assembleDebug        # debug APK (uses default debug keystore)
./gradlew :app:testDebugUnitTest    # unit tests
```

Release builds are signed via CI secrets (see below); a local `assembleRelease`
needs `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` env vars.

## CI / Release (GitHub Actions)

- `.github/workflows/ci.yml` — unit tests on push/PR (JDK 21, SDK 36), lint advisory.
- `.github/workflows/release.yml` — manual **Release APK** run (`workflow_dispatch`) with
  `versionName` / `versionCode` / `notes`. Signs with repo secrets
  `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_PASSWORD`
  (keystore alias `upload`), then publishes `DokanerHisab.apk` + `update.json`
  as a GitHub Release. The app checks `update.json` for in-app updates.

## Structure

```
app/                     Android app (Jetpack Compose, single :app module)
  src/main/java/com/dokanerhisab/app/
    data/                API client (cookie+CSRF), Room cache + pending-mutation queue, prefs
    domain/              money (paisa), dates (Dhaka), enums/labels
    ui/                  theme, navigation, shared components, screens
.github/workflows/       CI + signed release
```

## Notes

- Money is integer paisa (৳1 = 100); never float.
- The app talks to one server at a time; switching servers clears the session.
- Offline entries are validated server-side on sync; conflicts are surfaced, not silently dropped.