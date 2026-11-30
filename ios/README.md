# Fictionary for iOS & iPadOS (SwiftUI)

Native iOS / iPadOS 17+ SwiftUI version of **Fictionary** with full feature parity and **Wi-Fi Multi-Phone / iPad cross-play with Android**.

## Highlights

- **Single-Device Pass & Play** with 3D card-flip animations (`TRUTH CARD` / `BLUFF CARD`), randomized opening words + persistent played-word history, exact `+2/-1` scoring, and confetti winner podium.
- **Multi-Device Cross-Play (iPhone / iPad ↔ Android)** using Apple `Network.framework` (`NWListener` / `NWBrowser` Bonjour `_fictionary._tcp` + newline-delimited UTF-8 JSON TCP) and manual `IP:Port` direct connect for phone hotspots.
- **Multi-Language + RTL**: Instant switcher for **English**, **Hebrew (`עברית`, automatic RTL)**, and **German (`Deutsch`)**.
- **1,500 Shared Words**: 50 base words + 450 downloadable extension pack words per language, plus Custom Deck Editor, `.fictpack.json` file/URL import & export, and `PackBillingProvider` ready for StoreKit 2.
- **iPad-Friendly Layout**: Supports both portrait and landscape orientations with centered tabletop card columns on iPad.

---

## Run Directly on iPad (No Mac Required!)

Use Apple's free **Swift Playgrounds** app on any iPad running **iPadOS 17 or newer**:

1. Install **Swift Playgrounds** from the App Store on your iPad.
2. Transfer **`ios/Fictionary.swiftpm.zip`** (or the whole `ios/Fictionary.swiftpm` folder) to your iPad via **iCloud Drive** (`icloud.com/iclouddrive`), **Google Drive**, **OneDrive**, or a USB-C drive.
3. Open the **Files** app on your iPad and tap **`Fictionary.swiftpm.zip`** once to unzip it. It will appear as a Swift Playgrounds app package (**`Fictionary`**).
4. Tap **`Fictionary`** (or inside Swift Playgrounds tap **Open…** and select `Fictionary.swiftpm`).
5. Tap the **Run (▶)** button in the top-right corner of the preview (or open full-screen) to compile and play natively on your iPad!
   - When playing **Multi-Phone** over Wi-Fi with Android devices, tap **Allow** on the iPadOS **Local Network** prompt.

---

## Open & Run on macOS (Xcode)

```bash
cd ios
brew install xcodegen
xcodegen generate
open Fictionary.xcodeproj
```

Select any iOS / iPadOS 17+ Simulator (or your iPhone/iPad with your Apple Team selected under Signing & Capabilities) and press **Run (`⌘R`)** or **Test (`⌘U`)**.
