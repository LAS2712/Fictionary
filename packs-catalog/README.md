# Fictionary Extension Packs Catalog

Host this folder on **GitHub Pages**, **Cloudflare R2**, **Firebase Hosting**, or any static HTTPS host to serve downloadable extension packs to Fictionary players without releasing an app update.

## How to Publish Your Catalog

1. Push this `packs-catalog/` folder to a GitHub repository and enable **GitHub Pages**.
2. In `catalog.json`, replace each `asset://packs/...` URL with your public HTTPS URL, e.g.:
   `https://<your-username>.github.io/<your-repo>/packs-catalog/pack_en_mythology.fictpack.json`
3. In the Fictionary app, open **Extension Packs** → **Catalog Source** and paste your `catalog.json` HTTPS URL (or set it as the default in `PackStoreRepository.kt`).

## Pack File Format (`.fictpack.json`)

Every pack uses the exact same portable `ExtensionPackPayload` JSON schema that the app's **Export Pack** and **Import File / URL** buttons produce and consume.

## Premium / Paid Packs

Set `"priceModel": { "type": "premium", "productId": "your_play_sku", "displayPrice": "$1.99" }` in `catalog.json`. Swap `LocalPreviewBillingProvider` in `AppContainer.kt` for a Google Play Billing Library implementation of `PackBillingProvider` when publishing paid packs on Google Play.
