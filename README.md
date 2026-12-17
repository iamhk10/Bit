# Bit

**Every bit counts.** A private, offline budget tracker for Android — AMOLED black or Light theme, serif type, your choice of accent colour.

## Features
- Home with tappable income / expense cards (donut + category breakdown), date-grouped transactions, quick add (expense, income, account transfer, planned payment)
- Accounts with balances, per-account history, include-in-balance switch
- Categories, tags, search, recent-title quick fill
- Reports: category donut, 6-month bars, daily line, top expenses, CSV export
- Budgets (with per-day allowance), Loans (repayments + interest), Planned payments (pay / skip), Savings goals
- Themes: AMOLED, Light, System, plus 6 accent colours
- Settings: name, currency, hide income/expense, hide balance, PIN + fingerprint lock, secure screen, daily reminder
- Backup & restore (JSON), automatic daily backups, import from compatible budget-app backups (`.zip` / `.json`), merge or replace
- Launcher shortcuts for adding expense / income / transfer
- Works offline (internet only for in-app update checks), no ads, no account
- In-app updates: a pop-up appears when a new release is out and installs over the old app

## Build
The project is built by GitHub Actions (`.github/workflows/build.yml`): every push produces a `Bit.apk` artifact, and pushes to `main` publish a release.

Local build: open in Android Studio (JDK 17), or run `gradle assembleRelease` with Gradle 8.9.

## Stack
Kotlin 2.0 · Jetpack Compose (Material 3) · WorkManager · JSON file storage (no Room) · minSdk 26
