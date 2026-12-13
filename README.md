# Instagram AI MultiBot — Android build

This repository contains a Capacitor Android shell and a native Android notification-listener bridge for the Instagram AI MultiBot project.

## Build

GitHub Actions builds a debug APK on every push to `main` and on manual workflow dispatch.

1. Open the **Actions** tab.
2. Select **Build Android APK**.
3. Open the latest successful run.
4. Download the `instagram-ai-multibot-debug-apk` artifact.

The APK is a test build. Android notification access must be enabled manually in system settings. Instagram only exposes notification content that Android delivers, and quick replies only work when an individual notification exposes a compatible RemoteInput action. This is not a full Instagram inbox integration and has not yet been validated on a physical device.
