# DocScanPro – Offline AI Scanner & PDF Toolkit

**Project ID:** RIDER-DOCSCANPRO-20261225-001  
**Application ID:** `com.rider.docscanpro`  
**Platform:** Native Android · Kotlin · Jetpack Compose · Material 3  
**Build target:** Android SDK 36 · Minimum Android 7.0 (API 24)

## Implemented scanner phases

- Phase 1: native Kotlin/Compose scaffold, CameraX preview and Android SDK 36 CI build.
- Phase 2: CameraX still capture, local document-boundary processing, perspective correction, scan filters, multi-page session and front/back ID capture workflow.
- Phase 3: bundled ML Kit Latin and Devanagari OCR, OCR text cleanup, and English ↔ Hindi on-device translation.

## Offline behavior

OCR uses bundled recognition libraries and runs on-device without a first-use OCR model download. Translation uses on-device ML Kit models: each language pair must be downloaded once while internet is available; after the model download succeeds, translation runs locally without a server/API call. Camera capture, image processing and document data remain local. The INTERNET permission is present only to support the optional one-time translation model download.

## Planned modules

- CameraX document capture and local document-boundary detection
- Perspective correction, crop and scan filters
- Dual-side ID card and passport capture
- On-device OCR
- Offline translation using downloaded on-device language models
- PDF create, merge, split, compress, reorder and share
- Local document library and backup/export
- Optional AdMob and GDPR UMP integration placeholders

## Build

The GitHub Actions workflow installs Android SDK 36 and Gradle 8.11.1, builds a debug APK, checks ZIP alignment for 16 KB page-size compatibility, and uploads the APK artifact.

## Privacy baseline

No account, API key or application backend is used. Documents are processed locally and are not uploaded. Internet access is used only when a user requests the initial ML Kit translation model download.

## Important implementation note

The Phase 1 edge analyzer reports a local image-gradient strength signal. It is not yet a complete document-corner detector or perspective-correction implementation. Those capabilities are planned for the scanner feature phase.
