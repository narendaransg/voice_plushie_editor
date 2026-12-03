@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"
title u got this!!! - USB installer
echo.
echo  ==============================================
echo     u got this!!!  -  install / update over USB
echo  ==============================================
echo.

if not exist "SaveRoom.apk" (
  echo  [!] SaveRoom.apk is missing from this folder.
  echo      Put SaveRoom.apk next to this install.bat and run it again.
  goto :end
)
if not exist "platform-tools\adb.exe" (
  echo  [!] The "platform-tools" folder is missing.
  echo      1. Download "SDK Platform-Tools for Windows" from:
  echo         https://developer.android.com/tools/releases/platform-tools
  echo      2. Unzip it INTO this folder, so you have:  platform-tools\adb.exe
  echo      3. Run install.bat again.
  goto :end
)

set "ADB=platform-tools\adb.exe"
"%ADB%" start-server >nul 2>&1
echo  Looking for your phone...
set "STATE="
for /f "skip=1 tokens=2" %%s in ('"%ADB%" devices') do set "STATE=%%s"

if "!STATE!"=="" (
  echo  [!] No phone found.
  echo      - Use a cable that can carry data ^(not charge-only^).
  echo      - On the phone: USB debugging must be ON ^(see the guide, step 2^).
  echo      - Unlock the phone, unplug and plug the cable back in, then run this again.
  goto :end
)
if "!STATE!"=="unauthorized" (
  echo  [!] Your phone is asking for permission.
  echo      Unlock it, tap "Allow" on the "Allow USB debugging?" message
  echo      ^(tick "Always allow from this computer"^), then run this again.
  goto :end
)

echo  Phone found. Installing... ^(this takes about 30 seconds^)
"%ADB%" install -r "SaveRoom.apk"
if errorlevel 1 (
  echo.
  echo  [!] The install did not finish. Read the message above, then check
  echo      "If something goes wrong" in HOW_TO_INSTALL.txt.
  goto :end
)
echo.
echo  ** Done! Open "u got this!!!" on your phone. Your progress is kept. **

:end
echo.
pause
