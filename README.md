# Windows 11 System Launcher (POCO M6 Pro 5G / `sky` — Infinity-X Android 17)

100% ad-free custom Windows 11 Desktop Launcher with:
- Frosted-glass bottom **Taskbar** + **Windows 11 Start Button** + pinned taskbar apps
- **Start Menu** with live app search, All Apps grid, and long-press Pin to Desktop / Taskbar
- **This PC** storage viewer (`Local Disk (C:)`)
- **Quick Settings / Action Center** panel (Wi-Fi, Bluetooth, Torch, Display, Sound, Media Volume slider, live Battery)
- **OrangeFox Recovery Flashable ZIP** auto-builder (installs into `/product/priv-app/Win11Launcher/` while keeping your stock launcher as a safe fallback)

## Build & Flash Steps (2 Minutes via GitHub Actions)
1. Extract this ZIP and push all files to a new GitHub repository (`main` branch).
2. Open the **Actions** tab on GitHub and wait ~2 minutes for **Build Win11 System Launcher & OrangeFox ZIP** to finish.
3. Download the **`Win11-SystemLauncher-Sky-Output`** artifact — inside you get:
   - `Win11_SystemLauncher_OrangeFox_Sky.zip` (flash directly in OrangeFox after mounting **Product** & **System**)
   - `Win11Launcher-release.apk` (optional: install normally first to test before flashing)
4. Reboot to System, press the **Home** button, and select **Windows 11 Desktop** → Always.
