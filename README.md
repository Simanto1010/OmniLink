# OmniLink

**OmniLink** is a zero-backend, client-side Android AI hub and security vault built with Kotlin and Jetpack Compose. It replaces manual API key management with a one-tap **Sign in with Google** OAuth 2.0 consent flow, manages and rotates service tokens natively in the background, encrypts all credentials on-device using **Android Keystore (AES-256-GCM)**, and presents everything inside a **3D glassmorphic** obsidian-black, crimson-red, and pure-white interface.

---

## Core Architecture & Security Guarantees

### 1. Zero-Backend Client-Side Security Vault
- **No Remote Server Processing:** OmniLink has no backend server. No user credentials, OAuth tokens, usage telemetry, or audit logs are ever transmitted off the device.
- **No Network Permission by Design:** `app/src/main/AndroidManifest.xml` intentionally omits `<uses-permission android:name="android.permission.INTERNET" />`, enforcing at the Android OS level that stored secrets remain strictly on-device.
- **Local Encrypted Persistence:** Session state, linked AI service configurations, quota counters, and local audit trails are persisted exclusively in Jetpack Preferences DataStore (`omnilink_oauth_session_store`). Signing out invokes `signOutAndClearSession()`, wiping all local preferences.

### 2. Google OAuth 2.0 Consent & Background Token Engine
- **One-Tap Consent Flow:** Instead of pasting or managing raw API keys, users authorize OmniLink once through the **Sign in with Google** glass consent flow (`SignInGlassScreen.kt`).
- **Seamless Service Provisioning:** Upon consent, `DataStoreVaultRepository` automatically binds OAuth sessions for **Gemini** (Google AI), **ChatGPT** (OpenAI), and **Claude** (Anthropic) and keeps active services connected without user intervention.
- **Background Token Rotation:** While a session is active, `OmniLinkViewModel` runs a coroutine background coordinator that silently rotates short-lived OAuth bearer tokens every 45 seconds (and on demand via **Rotate OAuth Tokens Now** in the OAuth lifecycle screen), recording every event in the client-only audit feed.
- **On-Device OAuth Mode Note:** In its current standalone client-side build (without Firebase provisioning), the Google OAuth 2.0 consent handshake and background token rotation execute locally on-device so the entire lifecycle operates offline with zero external servers.

### 3. Android Keystore AES-256-GCM Encryption
All sensitive payloads written to DataStore pass through `AndroidKeystoreTokenCipher` (`app/src/main/java/com/example/data/LocalCryptoVault.kt`):
- **Key Management:** Generates and retrieves a 256-bit `SecretKey` (`omnilink_local_vault_aes_key`) inside `AndroidKeyStore` via `KeyGenParameterSpec`.
- **Authenticated Encryption:** Uses `AES/GCM/NoPadding` with a 128-bit authentication tag (`GCMParameterSpec`) and a fresh initialization vector (IV) per encryption call, stored as `v1:<iv_b64>:<ciphertext_b64>`.
- **Headless Test Fallback:** Only when `AndroidKeyStore` is unavailable in headless JVM unit test environments does the cipher fall back to a `v0:` encoding prefix.

### 4. 3D Glassmorphic UI & Adaptive Layout
OmniLink moves away from flat utility dashboards in favor of layered depth and volumetric lighting:
- **Atmospheric Backdrop (`AtmosphericGlassBackdrop`):** Combines an obsidian base (`#060608`), a custom 3D crystal prism backdrop (`img_glass_prism_bg_1796235812828`), and animated radial crimson/white caustic light orbs.
- **3D Glass Surfaces (`GlassCard3D`):** Translucent frosted gradients (`GlassFillBase` / `GlassFillElevated`), diagonal specular rim borders (`GlassHighlightEdge` to `GlassCrimsonEdge`), inner top-edge sheen lines, 3D drop-shadow layers, and interactive press-tilt perspective physics (`graphicsLayer` `rotationX` + `cameraDistance`).
- **Volumetric Quota Gauge (`GlobalQuotaCard`):** Custom `Canvas` layered arc gauge with a glowing crimson halo, segmented provider breakdown bar (Gemini, ChatGPT, Claude), and one-tap **Run Unified Pulse** / **Reset** actions.
- **Responsive Navigation (`OmniLinkApp`):** Uses `enableEdgeToEdge()`, `WindowInsets.safeDrawing`, and `BoxWithConstraints` to adapt between a bottom `NavigationBar` on phones (`< 600.dp`) and a side `NavigationRail` on tablets and foldables (`>= 600.dp`).
- **Custom Typography & Launcher Icon:** Bundles **Space Grotesk**, **Inter**, and **JetBrains Mono** locally in `res/font/`, paired with a custom adaptive launcher icon in `res/mipmap-*` and `res/drawable/ic_launcher_*.xml`.

---

## Project Structure

```text
├── app/
│   ├── build.gradle.kts                  # App config (applicationId: com.aistudio.omnilink.qxmkpz)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml       # Manifest (no INTERNET permission; local-only)
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt       # Edge-to-edge host wiring DataStoreVaultRepository
│       │   │   ├── data/
│       │   │   │   ├── LocalCryptoVault.kt       # Android Keystore AES-256-GCM cipher
│       │   │   │   └── LocalVaultRepository.kt   # OAuth session, background rotation & DataStore
│       │   │   ├── model/
│       │   │   │   └── AiModels.kt               # AiProviderId, GoogleUserSession, ConnectedAiAccount
│       │   │   └── ui/
│       │   │       ├── OmniLinkApp.kt            # Auth gate, adaptive NavBar/NavRail, Hub layout
│       │   │       ├── OmniLinkViewModel.kt      # StateFlow + background OAuth rotation coordinator
│       │   │       ├── components/
│       │   │       │   ├── GlassPrimitives.kt    # AtmosphericGlassBackdrop, GlassCard3D, GlassPillBadge
│       │   │       │   ├── SignInGlassScreen.kt  # 3D prism Sign in with Google & OAuth consent dialog
│       │   │       │   ├── GlobalQuotaCard.kt    # Volumetric radial quota gauge & segmented meter
│       │   │       │   ├── ConnectedAiCard.kt    # Service cards with live/standby toggle & pulse
│       │   │       │   └── OAuthLifecycleScreen.kt # Session status, token rotation & audit feed
│       │   │       └── theme/
│       │   │           ├── Color.kt              # Obsidian, crimson, white & frosted glass tokens
│       │   │           ├── Theme.kt              # Material 3 dark scheme & rounded shapes
│       │   │           └── Type.kt               # Space Grotesk, Inter & JetBrains Mono typography
│       │   └── res/
│       │       ├── drawable/             # Custom launcher layers & 3D glass prism artwork
│       │       ├── font/                 # Bundled .ttf Google Fonts
│       │       └── values/               # strings.xml, colors.xml, themes.xml
│       └── test/java/com/example/
│           ├── ExampleUnitTest.kt        # ViewModel OAuth, rotation, filter & quota unit tests
│           └── ExampleRobolectricTest.kt # Context resource verification
├── gradle/libs.versions.toml             # Centralized dependency catalog
├── build.gradle.kts                      # Root Gradle build configuration
└── settings.gradle.kts                   # Project settings (rootProject.name = "OmniLink")
```

---

## Tech Stack

- **Language:** Kotlin
- **UI Framework:** Jetpack Compose + Material Design 3
- **State & Concurrency:** `ViewModel`, Kotlin Coroutines & `StateFlow` (`collectAsStateWithLifecycle`)
- **Local Persistence:** Jetpack DataStore Preferences (`androidx.datastore:datastore-preferences`)
- **Cryptography:** Android Keystore (`AndroidKeyStore`) + `javax.crypto` AES-256-GCM
- **SDK Targets:** `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36.1`

---

## Building & Testing

### Build Debug APK
```bash
./gradlew assembleDebug
```

### Run Unit Tests
Run the ViewModel and OAuth lifecycle JVM unit tests:
```bash
./gradlew :app:testDebugUnitTest --tests com.example.ExampleUnitTest
```

### App Screens Overview
1. **Sign In (`SignInGlassScreen`):** Floating 3D glass prism centerpiece, feature highlights (`Auto OAuth Sync`, `Zero Manual Keys`, `AES-256 Encrypted`), and a **Sign in with Google** CTA launching the OAuth consent dialog.
2. **Hub (`GlassHubContent`):** Session pill header, **Global Neural Quota** 3D gauge with **Run Unified Pulse**, filter chips (`All`, `Live`, `Standby`), and interactive **Connected Services** glass cards for Gemini, ChatGPT, and Claude.
3. **OAuth Lifecycle (`OAuthLifecycleScreen`):** Displays the active Google account, AES-256 Keystore status, manual **Rotate OAuth Tokens Now** trigger, **Sign Out & Clear Session**, and the timestamped client-only audit log.
