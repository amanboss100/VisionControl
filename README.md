# VisionControl v2.0 (Offline Eye Cursor Engine)

100% offline hands-free Android control with **Floating Glassmorphism UI**, **Red/Green Fog Core Orb**, **Floating Mouse-Size Cursor**, **1/2/3 Blink Controls**, and **In-App Icon Switcher**.

## Controls
- **Gaze / Slight Shift** → Smooth full-screen cursor
- **1 Blink** → Click exactly where the cursor is (Play / Pause / Open)
- **2 Blinks** → Scroll Down (Reels / Shorts)
- **3 Blinks** → Back Button

## In-App Icon Switcher
Switch between **Core Eye**, **Neon Pulse**, and **Tools (Minimal)** directly inside the app using native Android `activity-alias`.

## Update via Termux
```bash
cd ~/
unzip ~/storage/shared/vision/VisionControl-v2-Android.zip -d VisionControl_v2
cd VisionControl_v2
git init
git branch -M main
git add .
git commit -m "VisionControl v2: Core Orb UI, Floating Cursor, Blink Controls, Icon Switcher"
git remote add origin https://github.com/Amanboss100/VisionControl.git
git push -f origin main
```
