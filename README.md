# Video Downloader

Part of **Android Suite** — a collection of independent, focused Android applications.

The source is prepared for v1.1.1. The updated signed APK is not yet published. See [release history](https://github.com/InukaWijerathna/android_Video-Downloader/releases).

## Build

Build with JDK 21, Android SDK 35 and ./gradlew assembleDebug. Targets ARM64 Android 10+. Retains the original package for updates signed with the same key.

Share a public video link from YouTube, Facebook or Instagram to Video Downloader. Choose a quality or MP3 in the dialog and allow notifications for progress. The dialog closes and a foreground data sync service saves the file in Downloads/Video Downloader. Android time limits and force stops may interrupt transfers. Keep space for a temporary copy.

Launch directly to paste a link or update yt-dlp from GitHub. Uses youtubedl-android and FFmpeg locally. Authentication and platform restrictions can prevent downloads. Save only authorized content.

## Device checks
1. Install over version 1.0 and verify launcher and share labels.
2. From each platform, share a public clip you own. Dismiss the dialog and verify the source app remains visible.
3. Share again, select a resolution and verify progress while browsing. Play the saved file.
4. Repeat for MP3, notifications denied, offline failure and two queued downloads.
