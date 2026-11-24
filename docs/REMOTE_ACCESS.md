# Remote access: ChatGPT, Windows PC and Android phone

This document describes supported, visible remote-access options for the user's own devices. It does not enable unattended monitoring, hidden control, permission bypasses, or arbitrary device changes.

## Preferred route: ChatGPT Remote / Codex Remote

Official guide: https://learn.chatgpt.com/docs/remote-connections

1. On the Windows PC, install/update the ChatGPT desktop app and sign into the same account used on the Android phone.
2. In the desktop app, open **Settings → Connections → Control this PC → Set up / Add**. Approve access and complete any requested account verification.
3. Scan the QR code using the phone and finish pairing inside ChatGPT.
4. In the ChatGPT Android app, open **Codex / Remote** and choose the paired host.
5. Keep the PC awake and online. The host runs commands and exposes its local files, credentials, installed tools and permissions. Review diffs, terminal output and screenshots before approving changes.

Availability depends on account, rollout and workspace controls. If Codex/Remote is not present in the current account, use the alternatives below; do not install unofficial patched clients.

## Existing Desktop Commander connection

The connected Desktop Commander account currently lists a Windows device named `DESKTOP-92MK5J4`, but it is offline. The machine must be running and the Desktop Commander remote agent must be started again from an authorized terminal on that PC:

```powershell
npx @wonderwhy-er/desktop-commander@latest remote
```

Once it reconnects, confirm the allowed directories and blocked commands before using file or terminal tools. Do not set `allowedDirectories` to an empty list: that expands access to the entire filesystem.

## Viewing and controlling Android through Windows: scrcpy

Official project and releases: https://github.com/Genymobile/scrcpy

- Mirrors and controls an Android screen from Windows over USB or TCP/IP.
- Does not require root or a permanent companion app on the phone.
- The phone must be unlocked for the user-approved USB debugging pairing.
- Xiaomi/HyperOS may require an additional USB debugging security setting for input control. Keep that disabled unless the user explicitly approves it after reviewing the setting.
- USB debugging should be disabled again when remote control is no longer needed.

This lets a PC-side assistant inspect and operate an Android screen only while the phone is connected and the user has enabled the necessary debugging permissions.

## Independent fallback: RustDesk

Official downloads and Android instructions:
- https://rustdesk.com/
- https://rustdesk.com/docs/en/client/android/

RustDesk can provide attended screen sharing and remote-control sessions between Windows and Android. Android screen capture and input-control permissions must be granted on the phone. Use a private/self-hosted relay or the official service, use a strong one-time password, and stop the session after work.

## Recommended architecture for Glitch projects

- **ChatGPT Remote/Codex or Desktop Commander:** reach the Windows host and work with the approved project directory.
- **scrcpy:** expose the live Android UI through the PC when physical-device tests are needed.
- **Glitch Agent Connect:** keep MCP connections explicit, HTTPS-only for remote hosts, token-protected, and manually approved per tool call.
- **Jelly Bridge:** keep its media workspace limited to user-selected files, preserve the original file and export only to a new destination.

No access path is currently active: Desktop Commander reports the registered Windows host offline, and no Ramus Android test session is running. A human must complete the pairing/agent startup steps first.


## Free emulator and test options

These are alternatives with published no-cost quotas. None is currently connected to the user's account.

- **Firebase Test Lab Spark:** the no-cost Spark plan lists up to 10 virtual-device test runs/day and 5 physical-device test runs/day. Android Device Streaming has 30 no-cost minutes per project per month. Test Lab is for automated test runs; it is not a permanent interactive desktop emulator. A Firebase project and APK/test APK are required. Russian account/region availability has not been verified. Official quota page: https://firebase.google.com/docs/test-lab/usage-quotas-pricing
- **Appetize Free:** 30 minutes/month, up to 2 active devices, and 3-minute sessions. Useful for brief interactive UI checks, not long debugging. Camera, Bluetooth and NFC hardware are not available in the emulator. Russian account/region availability has not been verified. Pricing: https://appetize.io/pricing
- **Genymotion Desktop:** free for personal use when selecting Personal Use at startup. It runs locally, but the saved Windows PC has only 4 GB RAM and a Pentium G6405; performance is likely poor. Not recommended until the PC has more memory. Pricing: https://www.genymotion.com/pricing/
- **Ramus:** GitHub App installation is awaiting the user's approval. The current monthly 30-minute preview allowance is exhausted and resets on 1 December 2026. No live session is available.
- **GitHub Actions:** the dedicated workflow can run unit tests and assemble APKs in cloud CI, but it is not an interactive emulator. No successful run for the current Agent Connect/Jelly Bridge head has been confirmed.

Do not add a payment method or switch to a paid plan just to unlock testing. Do not treat monthly streaming quotas as unlimited.
