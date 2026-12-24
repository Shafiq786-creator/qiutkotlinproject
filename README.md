# QIUT

**Agricultural Welfare & Islamic Education Management System** for solar tube-well irrigation, Ushr, inventory, and farm finance.

Farmers who join the trust's participation agreement receive free solar tube-well irrigation. Their harvest is assessed for Ushr, payable in cash or produce, and that support helps fund the madrasa, tube-well maintenance, and other trust work. Non-participants can still buy irrigation commercially.

## Who it's for

- **Super Admin**
- **Operations Admin**
- **Finance & Ushr Admin**
- **Farmer**

Admins get a full dashboard; farmers get a simpler portal after login.

## Main modules

- **Farmers & land** — farmer records, land parcels (acre / kanal / marla), verification, participation agreements
- **Irrigation** — tube-wells, irrigation requests (requested → scheduled → in progress → completed), free vs. paid service, scheduling
- **Agriculture** — seasons (Rabi / Kharif), crops, harvest records
- **Ushr** — policies with rates approved by a Mufti, assessments based on harvest and irrigation type (rain-fed vs. solar), cash / produce collection
- **Inventory & finance** — stock movements (receive, sale, madrasa distribution, spoilage), restricted vs. unrestricted funds, expenses
- **Receipts** — PDF receipts with QR codes
- Announcements, audit logs, trust branding, module on/off controls, English / Urdu language support

## Tech stack

- **Language / UI:** Kotlin, Jetpack Compose, Material 3
- **Local data:** Room
- **Cloud:** Firebase Auth and Firestore
- **Offline sync:** WorkManager-based queue with retries, designed for areas with weak internet
- **Preferences:** DataStore (language, dark mode, branding)
- **QR codes:** ZXing

## Project structure

```
app/src/main/java/.../
  ui/       screens and app shell
  data/     Room, Firestore, repositories, sync
  domain/   business logic
  core/     shared utilities
  di/       dependency wiring
```

## Getting started

1. Open the project in Android Studio.
2. Add your Firebase configuration (`google-services.json`) for your own Firebase project.
3. Sync Gradle and run the `app` configuration on a device or emulator.

> Note: Firestore security rules live in `firestore.rules` — review them before deploying to production.

## Roadmap / cleanup ideas

- [ ] Rename the `com.example` package to the trust's real application ID before release
- [ ] Remove the duplicate GitHub workflow file inside `app/src/main/`
- [ ] Add screenshots of the admin dashboard and farmer portal
- [ ] Document the Ushr calculation rules with worked examples
- [ ] Document the offline sync flow
