# Lumi — Release Notes

## v1.10 (Build 15) — Initial Release

Welcome to the initial release of **Lumi**, an intelligent, privacy-first cycle and fertility tracker built for Android.

### ✨ Key Features

* **Guided Onboarding & Calibration**
  * Personalized setup for primary goal (`Track my cycle`, `Understand my symptoms`, `Optimize fertility`), last period date, typical cycle length, and period duration.
  * Optional health profile context (age, weight in `kg`/`lbs`, and underlying conditions such as PCOS, Endometriosis, or Thyroid).
  * Support for entering past cycles manually or auto-calculating a baseline from day one.

* **Adaptive Home Experience**
  * Dynamically adapts across cycle phases (Menstruation, Follicular, Fertile Window, Luteal, Late Luteal, Period Predicted, and Period Missed).
  * Displays current cycle day, 7-day forecast strip, daily insights, 30-day symptom trends, and quick logging actions.
  * Includes missed-period handling so irregular or missed cycles do not skew average cycle length calculations.

* **Comprehensive Daily Logging**
  * **Flow, Symptoms & Mood:** Log menstrual flow intensity, physical/emotional symptoms, and daily moods with date selection.
  * **Basal Body Temperature (BBT):** Built-in keypad with `°F` / `°C` unit switching and context flags for disturbed sleep or fever/illness.
  * **LH Tests:** Record Low, High, or Peak LH test results with optional test brand details.

* **Calendar & Cycle Insights**
  * Monthly calendar view highlighting period days, fertile windows, predicted ovulation, and phase details.
  * **Insights Screen:** Cycle-at-a-glance history, phase hormone status, 30-day logged symptom points, and an interactive hormone cycle tracker scaled to your cycle length.

* **Notifications & Reminders**
  * In-app Notification Center for morning cycle checks, fertile window alerts, and daily reflection reminders, with a one-tap test notification option.

* **Privacy, Security & Data Control**
  * **Offline-First Encrypted Storage:** Local Room database encrypted with SQLCipher using a 256-bit passphrase protected by Android Keystore (`EncryptedSharedPreferences`).
  * **Biometric App Lock:** Optional fingerprint / Face ID lock via Android BiometricPrompt.
  * **Data Portability & Control:** Export a clinical cycle and symptom summary as CSV, or permanently erase all local data at any time.
  * **Support:** In-app Help Center (FAQ), Terms of Service, and Contact Developer form.

---

### 📱 Google Play "What's New" (Short Version)

```text
Welcome to Lumi v1.10!
• Privacy-first, offline-first cycle & fertility tracking with local SQLCipher encryption and optional Biometric App Lock.
• Guided onboarding with manual or auto-calculated past cycle calibration.
• Adaptive Home screen across menstrual, follicular, fertile, and luteal phases.
• Daily logging for flow, symptoms, mood, BBT (°F / °C), and LH tests.
• Monthly cycle calendar, 30-day symptom trends, interactive hormone chart, and CSV health summary export.
```
