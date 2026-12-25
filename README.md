# DocScanPro – Offline AI Scanner & PDF Toolkit

**Project ID:** RIDER-DOCSCANPRO-20261225-001  
**Application ID:** `com.rider.docscanpro`  
**Platform:** Native Android · Kotlin · Jetpack Compose · Material 3  
**Build target:** Android SDK 36 · Minimum Android 7.0 (API 24)

## Implemented phases

- Phase 1: native Kotlin/Compose scaffold, CameraX preview and Android SDK 36 CI build.
- Phase 2: CameraX still capture, local document-boundary processing, perspective correction, scan filters, multi-page session and front/back ID capture workflow.
- Phase 3: bundled ML Kit Latin and Devanagari OCR, OCR text cleanup, and English ↔ Hindi on-device translation.
- Phase 4: image-to-PDF creation; PDF merge, page reorder, page removal, 90-degree rotation, image recompression and split-to-pages ZIP export; AdMob banner integration guarded by UMP consent.

## Offline and network behavior

OCR uses bundled recognition libraries and runs on-device without a first-use OCR model download. Translation uses on-device ML Kit models: each language pair must be downloaded once while internet is available; after download, translation runs locally without a server/API call. Scanning, PDF editing and document processing run locally. Internet access is also used for optional initial translation-model downloads and for consent/AdMob network requests. Documents are not uploaded by the PDF toolkit.

## AdMob and GDPR/UMP

The app currently uses Google's official demo AdMob application and banner IDs for safe development testing. UMP consent information is refreshed at launch; the banner is requested only when UMP reports that ads may be requested. A privacy-options entry point is shown when UMP reports it is required. Before publishing, create the app and consent messages in AdMob, replace the demo application/ad unit IDs with the publisher's own IDs, and verify the configured privacy messages for the target regions. Demo IDs are not production monetization IDs.

## PDF Toolkit

- Create a PDF from selected local images.
- Merge multiple selected PDF files.
- Reverse page order, remove the last page, and rotate all pages by 90 degrees.
- Re-encode embedded page images to JPEG with a bounded quality setting while retaining text/vector elements where possible.
- Split a multi-page PDF into individual page PDFs in one ZIP archive.
- Import/export uses Android's document picker; files are processed in app cache and are not sent to a backend.

## Build and CI

GitHub Actions installs Android SDK 36 and Gradle 8.11.1, runs unit tests, builds the installable debug APK and an unsigned release APK, verifies 16 KB ZIP alignment for both, generates SHA-256 checksums and uploads all artifacts. The release APK is unsigned because no release signing key is stored in the repository; the debug APK is installable for device testing.

## Privacy baseline

No account, API key or application backend is used. Documents are processed locally and are not uploaded. Ads and consent handling are provided by Google SDKs and require internet access when enabled.
