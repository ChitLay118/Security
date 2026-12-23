# Android Release Setup Checklist (`com.novanex.security`)

This project builds and publishes signed Android releases via `.github/workflows/android-release.yml`, using GitHub as the single source of truth for versioning.

## Build Outputs (per release run)
1. `Security-v<version>-b<code>-universal-release.apk` (all ABIs, largest, works on every device)
2. `Security-v<version>-b<code>-arm64-v8a-release.apk` (modern 64-bit ARM devices)
3. `Security-v<version>-b<code>-armeabi-v7a-release.apk` (legacy 32-bit ARM devices)
4. `Security-v<version>-b<code>-release.aab` (Google Play Android App Bundle)
5. `SHA256SUMS.txt` (SHA-256 checksums for all APKs and AAB)
6. `SHA1SUMS.txt` (SHA-1 checksums for all APKs and AAB)
7. `SIGNING_FINGERPRINTS.txt` (public certificate `SHA-1` & `SHA-256` fingerprints + `apksigner` check)

> **AI Studio compatibility:** ABI splits turn on automatically for release tasks (or when `-PENABLE_ABI_SPLITS=true` is passed), while debug/emulator builds remain a single universal APK. AI Studio's `signingConfigs` (`release` and `debugConfig`), `secrets` plugin config, and `googleServices` warning behavior are preserved.

## 1. Create or Locate Your Upload Keystore (run locally, never commit)
```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias upload
```
Encode the keystore as single-line Base64:
- **macOS:** `base64 -i my-upload-key.jks | tr -d '\n' | pbcopy`
- **Linux:** `base64 -w 0 my-upload-key.jks`
- **Windows (PowerShell):** `[Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks")) | Set-Clipboard`

## 2. Configure GitHub Actions Secrets
Open **GitHub Repository → Settings → Secrets and variables → Actions → New repository secret** and add:

| Secret Name | Value |
| --- | --- |
| `KEYSTORE_BASE64` | Single-line Base64 output of your `.jks` file |
| `STORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias (e.g. `upload`) |
| `KEY_PASSWORD` | Key password |

> Never commit `.jks`, `.keystore`, `keystore.properties`, or `.env` files to Git. They are blocked in `.gitignore`.

## 3. Register SHA-1 / SHA-256 in Firebase (if enabling Firebase / Google Sign-In)
1. Run the workflow once (or inspect `SIGNING_FINGERPRINTS.txt` / GitHub Actions Summary).
2. Open **Firebase Console → Project Settings → Your Apps → Android (`com.novanex.security`)**.
3. Add both the **SHA-1** and **SHA-256** fingerprints from `SIGNING_FINGERPRINTS.txt`.
4. If using **Google Play App Signing**, also add the **App signing key certificate** SHA-1 and SHA-256 from Play Console.
5. Download the updated `google-services.json` and place it at `app/google-services.json` (or omit it; builds warn instead of failing).

## 4. Trigger a Release
- **Tag push (recommended):**
  ```bash
  git tag v1.0.0
  git push origin v1.0.0
  ```
  - `versionName` = `1.0.0` (leading `v` stripped)
  - `versionCode` = GitHub `run_number`
- **Manual run:** **Actions → Android Release → Run workflow**
  - Optionally override `version_name`, `version_code`, `draft`, or `prerelease`.

## 5. Notes on ProGuard / R8 Minification
`isMinifyEnabled` is currently `false` in `app/build.gradle.kts`. When turning it on later, review the commented template rules in `app/proguard-rules.pro` and test a signed release build before publishing.
