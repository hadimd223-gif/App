MHX FAKE LAG integration

- Android module: :fakelag (root Gradle project).
- Server: new /api/fakelag/activate endpoint and Admin > Fake Lag panel.
- Password prefixes: FL-; durations 1/3/7/15/30 days; public and single/multi-use settings.
- Shortener setting: Admin > Fake Lag > Fake Lag Shortener.

IMPORTANT DEPLOYMENT STEP:
Set fakelag/build.gradle BuildConfig.MHX_SERVER_URL to the real deployed MHX server base URL (without trailing slash). The supplied archives do not contain a deployment URL, so a placeholder is intentionally used.
Run `python server/embed.py` after any admin.html / shortener HTML edit so server.py embeds the updated admin and Fake Lag shortener assets.
Build: `./gradlew :fakelag:assembleDebug` (Android SDK + Gradle wrapper required).
