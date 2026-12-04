# Installing "u got this!!!" with a USB cable (for anyone)

This is the same text that comes inside the USB kit zip as `HOW_TO_INSTALL.txt`.

```text
u got this!!!  -  How to install (or update) using a USB cable
=================================================================

This installs the FULL version: everything, including play/pause/skip for
your music app.

Don't have a laptop handy? The LITE version (everything except the music
buttons) installs from the phone alone: see HOW_TO_INSTALL_LITE.txt. You can
switch later; your progress stays.

Why a cable for FULL? The music controls need "notification access". Android
protects you by blocking apps with that from a download or a chat app.
Installing from a computer over a cable is allowed, and it's safe.

You need: a Windows laptop or PC, your phone, and a USB cable that can carry
data. (Some cheap cables only charge. If the phone isn't found, try another
cable.)

You only do steps 1 and 2 once. Updates later are just step 3 again.

-----------------------------------------------------------------
STEP 1 - Get the installer ready on the computer (one time, 3 minutes)
-----------------------------------------------------------------
 1. Unzip the kit you received. You get a folder with:
      install.bat, SaveRoom.apk, HOW_TO_INSTALL.txt
    (SaveRoom.apk is the FULL version. Don't use SaveRoom-lite.apk here:
    install.bat looks for SaveRoom.apk.)
 2. Download "SDK Platform-Tools for Windows" from Google's official page:
      https://developer.android.com/tools/releases/platform-tools
    (accept the terms. It's a small zip from Google.)
 3. Unzip that download INTO the same folder. When you're done, the folder has:
      install.bat
      SaveRoom.apk
      HOW_TO_INSTALL.txt
      platform-tools   <- a folder with adb.exe inside

-----------------------------------------------------------------
STEP 2 - Let the phone talk to the computer (one time, 2 minutes)
-----------------------------------------------------------------
 1. On the phone, open Settings -> About phone.
 2. Find "Build number" (on some phones it's under "Version" or
    "Software information") and tap it 7 times. It says
    "You are now a developer".
    (On OPPO/Realme it may ask for your screen lock first. That's normal.)
 3. Go back to Settings. Open "Developer options". It may be under
    "Additional settings" or "System".
 4. Turn ON "USB debugging". Tap OK.
    (On Xiaomi/Redmi also turn on "Install via USB".)

-----------------------------------------------------------------
STEP 3 - Install (every time: first install AND every update)
-----------------------------------------------------------------
 1. Plug the phone into the computer and unlock the phone.
 2. If the phone asks "Use USB for...", choose "File transfer".
 3. On the computer, double-click install.bat.
 4. The first time, the phone shows "Allow USB debugging?".
    Tick "Always allow from this computer" and tap Allow.
    (If install.bat already stopped, just double-click it again.)
 5. Wait for "Done!". Open "u got this!!!" on the phone.
    Updating never deletes your progress.

-----------------------------------------------------------------
After installing - first time only
-----------------------------------------------------------------
 - Allow the permissions the app asks for. The user guide explains each one.
 - OPPO, Realme, OnePlus, Vivo, Xiaomi: Settings -> Battery -> u got this!!!
   -> allow background activity. Otherwise the time pill and the pause card
   may not appear. (Your minutes are still counted right.)
 - You can leave USB debugging on for future updates. It only works over a
   cable that you plug in and approve.

-----------------------------------------------------------------
If something goes wrong
-----------------------------------------------------------------
 "No phone found"
   -> Try another cable (data cable) or USB port. Unlock the phone.
      Check that USB debugging is ON.
      Windows may need your phone maker's USB driver (search
      "<your phone brand> USB driver" on the maker's own website).
 "unauthorized" / "asking for permission"
   -> Unlock the phone and tap Allow on the popup. If there's no popup, turn
      USB debugging off and on again, then replug.
 INSTALL_FAILED_UPDATE_INCOMPATIBLE
   -> The phone has a copy signed by someone else (for example an old test
      version). Back up your progress in the app first (Settings -> Save
      backup file). Then uninstall the old app, run install.bat again, and
      restore the backup.
 INSTALL_FAILED_VERSION_DOWNGRADE
   -> The phone already has a newer version. You're up to date.
 INSTALL_FAILED_USER_RESTRICTED (Xiaomi/Redmi)
   -> Turn on "Install via USB" in Developer options and watch the phone for
      a confirmation popup.
 Windows says "Windows protected your PC" when you double-click install.bat
   -> Click "More info" then "Run anyway". install.bat is a small text script:
      right-click -> Edit to read it. It only runs adb install.
```
