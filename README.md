# RIYA — Futuristic Android AI Agent

RIYA ek native **Android AI Agent app (Kotlin + Jetpack Compose)** hai jo **Dark Neon / Sci-Fi** UI ke saath aapke phone par autonomous kaam karti hai — jaise ChatGPT Agent mobile par.

## Features
- **Gemini AI Brain (`v1beta/interactions`)**: Default `gemini-helium` (Settings mein `gemini-4-neon` aur `gemini-3.5-flash-lite` bhi choose kar sakte hain).
- **Phone Automation (`AccessibilityService`)**: Apps kholna, screen padhna, button tap karna, coordinates tap, text type karna, scroll aur global actions (Back, Home, Recents, Notifications).
- **Screen Vision**: Current screen ka screenshot + UI tree Gemini ko bhej kar screen samajhna (Android 11+).
- **Floating Bubble Overlay**: Dusre apps ke upar draggable neon bubble — tap karke seedha voice command dein.
- **Voice Assistant (Hinglish / Hindi / English)**: Built-in Speech-to-Text aur Text-to-Speech + animated glowing `NeonOrb`.
- **Safety Confirmation Gate**: `make_call`, `send_sms`, aur `send_whatsapp` se pehle RIYA hamesha user se confirmation dialog dikha kar poochti hai.
- **Local On-Device Memory (Room DB)**: Chats, notes, reminders aur action logs sab phone ke andar private save hote hain.
- **Encrypted API Key Storage**: `EncryptedSharedPreferences` se Gemini API key safe rehti hai.

## Setup (First Run)
1. App install karke open karein.
2. **Settings** tab mein jaakar apni **Gemini API Key** (Google AI Studio se) paste karein aur **Save** dabayein.
3. **Access** tab mein jaakar:
   - **Accessibility Service** (`RIYA AI Agent Control`) ON karein.
   - **Floating Bubble (Overlay)** permission ON karein.
   - **Mic & Notifications** grant karein.
   - **Start Floating Bubble Overlay** par tap karein.
4. **RIYA** tab mein wapas aakar glowing Orb par tap karein aur bolein:
   - *"YouTube open karo"*
   - *"Screen par kya hai?"*
   - *"Subah 7 baje alarm lagao"*
   - *"Yaad rakhna kal 10 baje meeting hai"*
   - *"Google par best budget phones search karo"*

## APK Kaise Banayein (Android Studio)
1. **Android Studio** open karein → **Open** → `/RIYA` folder select karein.
2. Gradle sync complete hone dein.
3. Menu se **Build → Build Bundle(s) / APK(s) → Build APK(s)** click karein.
4. APK yahan milegi: `app/build/outputs/apk/debug/app-debug.apk`.
5. Terminal se build karne ke liye:
   ```bash
   gradle assembleDebug
   ```
   *(Android Studio ke bundled Gradle Wrapper se `./gradlew assembleDebug` bhi chala sakte hain.)*

## Important Android Security Note
Android OS ke security rules ke kaaran:
- App `CALL_PHONE` / `SEND_SMS` ke liye safe confirmation dialog ke baad Dialer / SMS Composer / WhatsApp chat pre-fill karke open karti hai.
- Kuch banking/UPI apps screen capture (`FLAG_SECURE`) block karti hain — wahan Screen Vision black image dikha sakta hai.
