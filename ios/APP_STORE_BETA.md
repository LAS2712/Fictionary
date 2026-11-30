# Fictionary — Apple App Store & TestFlight Beta Launch Kit

Everything prepared for launching **Fictionary v1.0.0 (Beta)** on **TestFlight** (and moving smoothly into full App Store release).

---

## 1. Pre-Release Compliance Checklist (Completed in Repo)

- [x] **Privacy Manifest (`ios/Fictionary/PrivacyInfo.xcprivacy`)**: Declares `NSPrivacyTracking = false`, `NSPrivacyCollectedDataTypes = []`, and required-reason APIs (`C617.1` File Timestamps, `CA92.1` UserDefaults).
- [x] **Export Compliance (`Info.plist`)**: `ITSAppUsesNonExemptEncryption = false` (no custom encryption — TestFlight builds publish without manual compliance holds).
- [x] **Universal iPhone + iPad Orientations (`Info.plist`)**: Portrait on iPhone; all 4 orientations on iPad (`UISupportedInterfaceOrientations~ipad`).
- [x] **Local Network & Bonjour (`Info.plist`)**: `NSLocalNetworkUsageDescription` + `NSBonjourServices` (`_fictionary._tcp`) configured for Multi-Phone Wi-Fi cross-play.
- [x] **App Icons (`Assets.xcassets/AppIcon.appiconset`)**: 1024×1024 opaque RGB PNGs for **Light**, **Dark**, and **100%-grayscale Tinted** appearances (zero text, full square canvas).
- [x] **Beta Monetization Safety (Guideline 3.1.1)**: All 27 extension packs are marked **`BETA FREE`** during TestFlight (`LocalPreviewBillingProvider.isBetaPreviewMode = true`) so no non-StoreKit payment buttons appear before StoreKit 2 products are configured in App Store Connect.
- [x] **In-App Privacy & Data Controls**: **About & Privacy** sheet on the home screen displays version/build, explains local-only data storage & Local Network usage, and offers **Reset Custom Decks, Packs & History**.
- [x] **Legal & Support Pages (`docs/`)**: Ready for GitHub Pages (`docs/privacy-policy.md`, `docs/terms-of-service.md`, `docs/support.md`) with support email `insayt.info@gmail.com`.

---

## 2. App Store Connect Copy-Paste Metadata

| Field | Value | Limit |
|---|---|---|
| **App Name** | `Fictionary: Bluff Word Game` | 27 / 30 chars |
| **Subtitle** | `Real Words, Wild Bluffs` | 23 / 30 chars |
| **Primary Category** | `Games` → `Word` | — |
| **Secondary Category** | `Games` → `Party` | — |
| **Age Rating** | `4+` (No objectionable content, no user accounts, no tracking) | — |
| **Privacy Label** | **Data Not Collected** | Matches `PrivacyInfo.xcprivacy` |
| **Keywords** | `fictionary,bluff,word game,party game,balderdash,dictionary,trivia,multiplayer,wifi,tabletop` | 92 / 100 chars |

### Promotional Text (166 / 170 chars)
> 1,500 obscure real words in English, Hebrew (RTL), and German! Pass one device around the table or connect iPhones, iPads & Androids on the same Wi-Fi—offline!

### App Description
> Real words. Wild bluffs. Can you spot the real dictionary definition—or fool the whole table?
>
> **Fictionary** brings the classic bluffing word game to your living room for **3–8 players**, with two ways to play:
>
> - **Single-Device Pass & Play:** Hand one iPhone or iPad around the table. Each Explainer secretly flips their 3D card and reads their definition aloud—only ONE holds the real dictionary meaning!
> - **Multi-Device Local Wi-Fi Cross-Play:** Play across iPhones, iPads, and Android phones on the same Wi-Fi or Personal Hotspot—no internet or accounts required!
>
> **The +2 / -1 Scoring Twist:**
> - Guesser picks the **REAL** definition → Guesser **+2**, Truth Explainer **-1** (try not to sound *too* convincing!)
> - Guesser falls for a **BLUFF** → Bluffer **+2**, Guesser **-1**
>
> **1,500 Words Across 3 Languages:**
> - Switch instantly between **English**, **Hebrew (עברית, full RTL)**, and **German (Deutsch)**
> - 50 base words per language + **27 themed extension packs** (500 unique words per language, 6 crafted bluffs per word)
> - Build, edit, import, and export your own custom `.fictpack.json` decks
> - Randomized opening words with played-word history so no two games start the same

---

## 3. TestFlight Beta Information

### Beta App Description
> Welcome to the Fictionary Beta! Play the 3–8 player bluffing word party game on one iPhone/iPad (Pass & Play) or connect nearby iOS & Android devices over local Wi-Fi. Includes 1,500 words across English, Hebrew (RTL), and German, plus a custom deck editor. All 27 extension packs are unlocked free during the Beta.

### What to Test (TestFlight Notes)
1. **Single-Device Mode (3–8 players):** Try both Fixed Rounds and Target Score matches, flip the secret 3D cards, and verify the `+2 / -1` scoring and winner podium.
2. **iPad Portrait & Landscape:** Rotate your iPad across Home, Setup, Card Flip, Reveal, and Word Decks.
3. **Multi-Phone Cross-Play:** Host a room on Wi-Fi or Hotspot and join from another iPhone, iPad, or Android device (accept the Local Network prompt, or use Direct Connect `IP:Port`).
4. **Languages & Extension Packs:** Switch between English, Hebrew (RTL), and German, and download themed packs from Extension Packs (all free in Beta).
5. **Custom Decks:** Create a custom deck, add a word card, and export/import a `.fictpack.json` file.

---

## 4. How to Publish the Beta to TestFlight (2 Options)

### Option A — No Mac Required (GitHub Actions Cloud macOS Runner)
1. Enroll in the **Apple Developer Program** ($99/yr) and create an App record in **App Store Connect** with your chosen Bundle ID (e.g., `com.yourname.fictionary`).
2. Create an **App Store Connect API Key** (*Users & Access → Integrations → App Store Connect API*, role: *App Manager*).
3. Generate an **Apple Distribution** `.p12` certificate and an **App Store** provisioning profile for your Bundle ID.
4. Enable **GitHub Pages** on your repo (`Settings → Pages → Source: /docs`) so `privacy-policy.md`, `terms-of-service.md`, and `support.md` are live HTTPS URLs.
5. In your GitHub repo (`Settings → Secrets and variables → Actions`), add:
   - `APPLE_TEAM_ID`
   - `FICTIONARY_BUNDLE_ID`
   - `IOS_DIST_CERT_BASE64` and `IOS_DIST_CERT_PASSWORD`
   - `IOS_PROVISION_PROFILE_BASE64`
   - `KEYCHAIN_PASSWORD` (any random password for the temporary CI keychain)
   - `APP_STORE_CONNECT_API_KEY_ID`, `APP_STORE_CONNECT_ISSUER_ID`, `APP_STORE_CONNECT_API_PRIVATE_KEY`
6. Open GitHub → **Actions** → **iOS TestFlight Beta Release** → **Run workflow** (`version: 1.0.0`, `build_number: 1`).
7. Within ~5 minutes, Build `1.0.0 (1)` appears in **App Store Connect → TestFlight**, ready to invite internal testers (instant) or external beta testers (quick Beta App Review)!

### Option B — On a Mac with Xcode 16+
```bash
cd ios
brew install xcodegen
xcodegen generate
open Fictionary.xcodeproj
```
1. Select the **Fictionary** target → **Signing & Capabilities** → pick your Apple Team and set your unique Bundle Identifier.
2. Select **Any iOS Device (arm64)** → **Product → Archive**.
3. In **Organizer**, click **Distribute App → TestFlight & App Store → Upload**.
