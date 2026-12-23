NetHelper (DNS guard, notification-listener version, fixed signing key)

WHY THIS VERSION
Accessibility is not used anywhere in this build, because some banking
apps (SBI YONO, super.money) refuse to proceed while any third-party
accessibility service is enabled. Enforcement (the instant Private DNS
revert) runs inside the app's notification listener instead, which is a
different, much less scrutinised permission. There is no lock or bounce
on the Settings / Private DNS screen in this version: it only reverts
the setting, usually within a second, which makes turning it off
pointless without blocking the screen outright.

ONE-TIME: SET UP THE FIXED SIGNING KEY (so updates install over old ones)
1. GitHub repo > Settings > Secrets and variables > Actions > New repository secret
   Name: KEYSTORE_B64
   Value: paste the full contents of nethelper-keystore-base64.txt (one long line)
2. Add a second secret:
   Name: KEYSTORE_PASSWORD
   Value: (the password given to you alongside this zip - keep it, you cannot recover it from the keystore file)
3. Keep the repo PRIVATE. Anyone with both secrets could sign an update
   that replaces this app on a phone that already trusts this key.
4. Do this once. Every build from now on reuses the same key, so
   "adb install" over an existing NetHelper install will work without
   uninstalling first, as long as you don't change the applicationId.

BUILD
5. Upload everything in this zip to the ROOT of the repo (keep the
   .github folder at the root). Do NOT upload nethelper.keystore or
   nethelper-keystore-base64.txt to the repo - they are for secrets only.
6. Repo > Actions > "Build APK" > when green, download artifact
   NetHelper-debug-apk, unzip, install app-debug.apk.

SETUP ON THE PHONE (adb)
  adb shell pm grant com.nethelper.dnsguard android.permission.WRITE_SECURE_SETTINGS
7. Open "Network Helper", enter the app password, enter the NextDNS
   hostname, tap "Save and start".
8. Status should say: Enforcement service: on.
   If it says off, run on the PC:
     adb shell cmd notification allow_listener com.nethelper.dnsguard/com.nethelper.dnsguard.NotifBlocker
9. Tap "Battery: allow background". Samsung: Settings > Battery >
   Background usage limits > Never sleeping apps > add Network Helper.
10. Close the app and swipe it out of recents.

UPDATING LATER
Once the secrets are set, every future build is signed with the same
key. Install with adb install -r app-debug.apk (the -r keeps app data,
including your saved hostname) instead of uninstalling first.

LIMITS
- No lock screen, no bounce-to-home: the Settings app and the
  notification-access list still show "Network Helper" by name.
- The notification-access workaround is based on how these banking
  apps are documented to behave today, not a guarantee from the bank.
- To remove the app: open it, unlock, tap Stop, then uninstall; or
  adb uninstall com.nethelper.dnsguard works any time.
