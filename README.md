# poki device prototype (Android), two-way

Each phone pretends to be a poki charm. Two phones pair with a 6-digit code and send real signals to each other over the internet. Only the device, its LED face, the glow and the haptics are shown.

## Pairing (once)
1. On each phone, choose who carries it: **Riya** (sees Kabir's poki) or **Kabir** (sees Riya's poki).
2. On one phone tap **Create a pair code**. On the other tap **Enter code** and type it.
3. Both pokis celebrate with heart eyes and a buzz when they find each other. The pairing is remembered after restarts.

Both phones need mobile data or Wi-Fi. They can be in the same room or in different countries.

## Gestures (sent to the partner's phone)

| Gesture | Your poki | Partner's poki |
|---|---|---|
| Tap | love you: heart eyes, light double buzz | bounces, ripple, heart eyes, double heartbeat buzz |
| Double tap | miss you: droopy eyes | droops with a falling tear, slow swelling buzz |
| Press and hold (1.2 s) | hug: squishes while the buzz builds | squeezes, warm glow, long hug buzz |
| Shake | nudge: wobbles | wobbles with `> <` eyes, buzz-buzz |
| Swipe left / right | changes your mood | glow and face change to your mood |
| Turn face down | goes to sleep; incoming signals wait and replay when you turn it face up | shows you asleep (zz) |
| Tap the keyring | status, gesture list, unpair | |
| Swipe down | gesture list | |

The top of the screen shows the connection: green means the partner's poki is connected, amber means you're waiting for it. When the partner's app is closed, the poki shows three dots and signals sent then are missed.

## How the connection works
The app connects to a free public MQTT relay over secure WebSockets (HiveMQ, with EMQX and Mosquitto as fallbacks) and listens on a topic made from the pair code. No account or server setup is needed. Because the relay is public, this is for demos only: a production poki would use its own server.

## Build the APK
**GitHub (no installs):** upload this folder (including `.github`) to a new repository, open **Actions**, wait for "Build poki APK", then download **poki-apk**.
**Android Studio:** open the folder, then **Build → Build APK(s)**.

Install `app-release.apk` on both phones (allow installing from unknown sources). If an older poki build is installed, uninstall it first.
