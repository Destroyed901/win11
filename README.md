# NOVADESK — Ultimate Android Tablet Desktop Environment

**Target Device:** Lenovo Tab M11 (TB330FU / TB330XU — MediaTek Helio G88, Mali-G52 MC2, 4/8 GB RAM, 1920×1200 16:10 Landscape, Android 13/14)

## Architecture (18 Modular Gradle Subprojects)
1. `:core-model` — Domain models, window geometries, snap zones, built-in app registry, preferences, local user profiles, workspace definitions.
2. `:core-ui` — Fluent Design 3 tokens, hardware-safe `FluentSurface` (Mali-G52 optimized elevation & translucency), adaptive dark/light color schemes.
3. `:core-data` — Jetpack DataStore preferences & `NovaStorageManager` (real filesystem + SAF + ZIP compression/extraction + SHA-256 verification + backup).
4. `:window-manager` — Multi-window floating/maximized/snapped compositor (`50/50`, `70/30`, `30/70`, 4-quadrant snap zones, drag title bar, corner resize, z-order focus).
5. `:desktop` — Desktop icon grid with grid-snap, multi-select, desktop context menu (New Folder, New Text File, Sort, Personalize, Terminal), and item context menu.
6. `:taskbar` — Persistent bottom taskbar (centered or left-aligned), Start button, pinned & active window indicators, Show Desktop button, system clock & battery status.
7. `:start-menu` — Live fuzzy search across built-in tools & installed Android apps, Pinned Apps grid, All Apps list, user avatar, Lock & Power menu.
8. `:notifications` — Quick Settings flyout (Dark/Light mode, Power Mode, Android Wi-Fi/Bluetooth/Display/Sound bridges) & persistent Notification Center.
9. `:file-manager` — Full File Explorer with Quick Access, Breadcrumbs, Grid/List toggle, Search, Sort, Copy/Cut/Paste, Rename, Delete, Properties, and Android SAF picker.
10. `:android-apps` — PackageManager launcher inventory, category filters, search, launch, and Android App Info shortcut.
11. `:applications` — Calculator (with history), Notepad (auto-save), Code & Text Studio, Calendar (with persistent events), Clock (Stopwatch, Timer, Android Alarms), Image Viewer (zoom/rotate), Native PDF Reader (`PdfRenderer`), Task Manager (real heap/RAM/battery metrics + window control), NovaShell Terminal, Downloads & Archive Manager, Media Player (`VideoView`).
12. `:browser` — Multi-tab `WebView` browser with omnibox search/URL routing, bookmarks bar, browsing history, download triggers, and Pin Web App to Desktop.
13. `:store` — Categorized open-source & web-app catalog, HTTPS JSON catalog sync, SHA-256 APK verification, and Android `PackageInstaller` handoff.
14. `:security` — Android Keystore (`AES256_GCM` / `EncryptedSharedPreferences`) credential vault, storage integrity audit, SHA-256 file verifier, ZIP backup creator, and permission audit.
15. `:users` — Local NOVADESK profiles, PIN/password lock screen, Guest session, and Android `BiometricPrompt` integration.
16. `:settings` — All 16 Settings sections (System, Personalization, Applications, Accounts, Network, Bluetooth, Display, Sound, Storage, Battery, Security, Privacy, Updates, Language, Date & Time, Accessibility).
17. `:workspaces` — Study, Work, Entertainment, and Custom multi-window workspaces with automatic split/quadrant arrangement.
18. `:remote-windows` & `:updates` — Windows RDP connection profile manager (`.rdp` generator + `rdp://` URI launcher), ARM64 Box64/Wine hardware readiness inspector, Windows-to-Web/Android alternatives, and HTTPS update manifest checker.
19. `:app` — `MainActivity` with immersive landscape mode, physical keyboard shortcuts (`Super/Meta`, `Alt+Tab`, `Ctrl+W`, `Ctrl+L`, `Alt+Left/Right`), and full desktop composition.

## Build Instructions (Android Studio / Gradle CLI)
1. Open `/NOVADESK` in Android Studio Ladybug (2024.2+) or newer with JDK 17 and Android SDK 35 installed.
2. Run `./gradlew assembleDebug` (or `assembleRelease` with your signing keystore).
3. Install `app/build/outputs/apk/debug/app-debug.apk` on Lenovo Tab M11 via ADB (`adb install -r app-debug.apk`).
