# Simple Phone: a home screen for Grandfather

One big, simple screen with:

- **4 big buttons:** Call, WhatsApp, Camera, Pay (Google Pay / PhonePe / Paytm / BHIM)
- **Up to 6 family buttons:** tap one and it says "Calling Raju" for 3 seconds (so a wrong tap can be cancelled), then calls
- **🎤 Speak a name:** he taps it and says "Beta" or "Raju", and the phone calls that person. Saying "help" or "bachao" asks if he wants to send an SOS.
- **🆘 SOS:** hold for 3 seconds. Every emergency number (yours too) gets an SMS with his Google Maps location, and the first number is called. A second SMS follows with his exact GPS location. If no numbers are set, it calls 112.
- **Settings are locked with a PIN.** Hold the clock at the top, then type the PIN. The first PIN is **1234**, so change it.
- The app is tiny, with no libraries and nothing running in the background, so it uses almost no storage or battery.

Nothing on the phone is deleted. It only replaces the home screen, so it is **100% reversible**.

---

## Step 1: Make the APK file (once, on a computer)

### Option A: Android Studio (easiest)
1. Install **Android Studio** (free) from developer.android.com/studio.
2. Unzip this folder. In Android Studio, choose **File → Open** and select the `SimplePhone` folder.
3. Wait until it finishes "Gradle sync". The first time takes 5 to 15 minutes because it downloads tools.
4. Choose **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
5. Click **locate** in the popup. Your file is `app-debug.apk`.

### Option B: No software to install (uses GitHub)
1. Make a free account at github.com and create a new repository.
2. Choose **"uploading an existing file"** and drag in everything inside the `SimplePhone` folder, including the hidden `.github` folder.
3. Open the **Actions** tab and wait about 5 minutes for the green tick.
4. Click the finished run and download **SimplePhone-apk**. Unzip it to get `app-debug.apk`.

## Step 2: Install it on Grandfather's phone
1. Send `app-debug.apk` to his phone. You can send it on WhatsApp "as a document", use a USB cable, or use Google Drive.
2. Tap the file. If asked, allow **"Install unknown apps"** for that app (WhatsApp, Files, and so on).
3. If **Play Protect** warns you, tap **More details → Install anyway**. It warns because the app is not from the Play Store and can send SMS for SOS.
4. Open **Simple Phone** and tap **Allow** for Phone, SMS and Location. Choose "While using the app" or "Allow all the time" for location.

## Step 3: Make it the home screen
- Press the **Home** button and choose **Simple Phone → Always**.
- If no choice appears, go to **Settings → Apps → Default apps → Home app → Simple Phone**.

## Step 4: Set it up
Hold the clock, type `1234`, and fill in:
- His name (this goes in SOS messages)
- A new PIN
- Family contacts: the name, the **voice words** (for example `beta, bete, raju`) and the number
- Emergency numbers: **put your number first**
- Then tap **"Save and send a test SOS SMS"** and check that your phone gets it.

Also turn on **Location** in the phone's quick settings and leave it on, so SOS can find him.

## Going back to the old screen (any time)
In Settings in the app, tap **Choose home screen** and select the original one, such as One UI Home, System Launcher or Pixel Launcher.
Or go to **Settings → Apps → Simple Phone → Uninstall**. Everything goes back to how it was.

## Good to know
- **Voice:** he taps the 🎤 button, then speaks. A phone that always listens for a custom word drains the battery a lot, so this app doesn't do it. "Hey Google, call Raju" still works too.
- **Hindi:** choose Hindi in Settings and type the voice words in Hindi script (बेटा).
- **Changing text or colours:** button text is in `app/src/main/res/values/strings.xml`. Colours and sizes are in `MainActivity.java`. Rebuild after changes.
- The notification bar still works, so he can still see calls and WhatsApp messages.
- **Works on** Android 7.0 and newer.
