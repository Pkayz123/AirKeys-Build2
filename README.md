# AirKeys — Smooth 90Hz iOS-Inspired Android Keyboard (Galaxy A15 Optimized)

AirKeys is a complete, lightweight, zero-bloat Android `InputMethodService` keyboard inspired by the clean Apple iOS keyboard aesthetic:

- **Top Quick Emoji Strip** (`😘 😒 😍 🤣 😊 😁 😉 😎 😢`) with live recent tracking and spring pop animations.
- **Tactile iOS Layout & Bevel Shadows** drawn on a single hardware-accelerated `Canvas` view (`KeyboardCanvasView`) with zero allocations inside `onDraw()` for locked 90Hz smoothness on the **Samsung Galaxy A15** (Super AMOLED 90Hz, Helio G99 / Dimensity 6100+).
- **Zero-Clipping Floating Callout Balloons** rendered in transparent headroom using `onComputeInsets()` — no slow `PopupWindow` window creation on every tap.
- **Smooth Layer & Emoji Transitions** (`145–170ms` cubic bezier crossfade + rise).
- **Multi-Touch Rollover & Extended Hit Slop** so fast two-thumb typing never misses keys.
- **Spacebar Trackpad Cursor Scrubbing** — long-press or drag horizontally on `space` to glide the cursor across text in any app.
- **Grapheme-Safe Backspace** using `BreakIterator` so ZWJ emojis, skin tones, and flags delete cleanly in one tap (with accelerating hold repeat).
- **Long-Press Alternates** for vowels (`à é ê î ô ü…`), smart quotes, dashes, and currency (`€ £ ¥ ¢ ₵ ₦`).
- **Auto Light & Dark Themes**, adjustable height, haptic intensity, click sounds, auto-caps, double-tap Caps Lock, and double-space period.
- **Edge-to-Edge Navigation Bar Aware** — works cleanly with both Samsung One UI gesture bar and 3-button navigation.
- **Companion Settings App** with live enable/select status indicators and a built-in test box.

---

## How to Build the `.apk` (2 Easy Ways)

### Option A: One-Click Cloud Build via GitHub Actions (No PC / Android Studio Needed)
1. Create a new GitHub repository and upload all extracted files from this folder (including `.github/workflows/build-apk.yml`).
2. Open the **Actions** tab → select **Build AirKeys APK** → click **Run workflow**.
3. Wait ~2 minutes, then download the **`AirKeys-Samsung-A15-debug-apk`** artifact, unzip it on your Galaxy A15, and tap `app-debug.apk` to install!

### Option B: Build Locally in Android Studio
1. Open this unzipped `AirKeys/` folder in **Android Studio** (JDK 17 / Gradle 8.7 auto-configured).
2. Let Gradle sync once.
3. Click **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Copy `app/build/outputs/apk/debug/app-debug.apk` to your Samsung Galaxy A15 and install.

---

## Samsung Galaxy A15 Setup Tips
1. Open **AirKeys** from your app drawer.
2. Tap **1. Enable AirKeys** and toggle it ON in Samsung Settings → General management → Keyboard list and default.
3. Tap **2. Set as Active Keyboard** and pick **AirKeys Keyboard**.
4. Make sure **Motion smoothness** is set to **High (90Hz)** in Samsung **Settings → Display** for maximum animation fluidity.

## Optional: Custom Emoji Font
By default, AirKeys renders crisp system emojis natively with zero copyrighted files bundled. If you prefer a different open-source emoji style (such as Noto Color Emoji or Twemoji), place the `.ttf` file at:

```
app/src/main/assets/fonts/emoji.ttf
```

`EmojiRepository.getEmojiTypeface()` will load it automatically on next launch!
