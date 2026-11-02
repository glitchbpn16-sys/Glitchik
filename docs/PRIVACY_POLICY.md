# Glitchik privacy notice — release draft

**Status:** engineering draft for Glitchik 0.8.x, reviewed against the current source tree on 2 November 2026. This is not a final public privacy policy. The publisher must add a real contact route, verify the behaviour of the final APK and obtain appropriate adult/legal review before distribution.

## What Glitchik currently does

Glitchik is a local-first Android music player. The current build does not require an account and does not include an app-operated backend, cloud music library, analytics SDK, advertising SDK, or behavioural advertising.

The app stores these items locally in its Android app data:

- Music-library references: content URIs selected by the user or found through Android MediaStore, plus basic title and artist labels.
- Playback state: the local playlist snapshot, current item, playback position, shuffle mode, repeat mode and playback speed, for playback resumption. Only local content/file URIs are stored for resumption; user-entered remote stream URLs are excluded.
- Preferences: visual profile, theme and component overrides, energy-saving mode, Wi-Fi-only downloads and keep-screen-on setting.
- Theme JSON files only when the user explicitly exports or imports them through Android's document picker.

The music files themselves are not copied into the Room database. Clearing the Glitchik library removes the app's references and playback queue; it does not delete the original songs from the user's storage.

## Permissions and system services

- **Audio/media access:** Android may ask for permission to scan shared audio files. The user can deny it and still import individual files using the system document picker.
- **Document picker:** when a user chooses a document provider that supports persistable access, Glitchik asks Android to retain the read grant so the track can remain in the local library.
- **Internet:** the app can play a user-submitted direct HTTPS audio file or internet-radio stream, pass a separately submitted direct HTTPS file URL to Android DownloadManager, and open third-party websites or apps. The remote host receives the normal network request and can see network information such as the user's IP address. Glitchik does not route these requests through an app-operated server.
- **Backups:** the Android manifest opts out of automatic app-data backup. The user can still export a theme JSON file explicitly using Android's document picker.
- **Background playback:** Android Media3 MediaSessionService publishes the active local playback session to Android's media controls. It can persist a local queue snapshot to support playback resumption.
- **Text to speech:** Blobby speech is requested from the Android TextToSpeech engine selected on the device. The selected engine and its provider may process the text under their own terms; Glitchik does not operate a speech server.

## Direct stream playback and file downloads

For stream playback, the user enters a direct HTTPS audio URL and confirms they have permission to listen to it through a third-party player. Glitchik passes that URL to Media3 for playback. The URL is not added to Room, is not placed in the local playback-resumption snapshot and is not offered for offline playback. Temporary playback buffering may occur as required to play audio; the app does not create a persistent offline copy.

When the user explicitly submits a separate direct HTTPS URL and confirms they have permission to save the file, Glitchik passes that URL to Android DownloadManager. The destination host receives the normal network request, including the user's network address and any request metadata required by that host. The app does not receive or operate the destination server.

A checkbox is not a licence and Glitchik cannot independently establish whether a URL is authorised. Users must use only sources whose rights holders or terms expressly permit the download. Streaming-service pages, protected streams and DRM circumvention are not supported.

## Third-party services

Shortcuts to Spotify, YouTube/YouTube Music, SoundCloud, VK, Discord, Steam, Telegram, Gmail, Calendar, Canva, Adobe, OpenArt, Picsart, GitHub, Ramus, Figma and other tools open the relevant third-party app or website. A shortcut is not an account connection. When a user leaves Glitchik, the third party's privacy notice, terms and account controls apply.

The current build does not collect third-party account passwords or store provider OAuth tokens. Spotify Platform OAuth/Connect is not available in this build. No service is represented as connected until a real, permitted integration exists.

## Data sharing, retention and deletion

Glitchik has no app-operated account system or server to which its local library or listening history is uploaded. Local preferences and library records remain in app storage until the user clears them or uninstalls the app. Android may independently manage system-level media metadata, download notifications, document-provider grants and TextToSpeech processing.

The user can clear the Glitchik library from the app. This removes the app's local library references and playback queue, not original music files. The Android manifest sets `allowBackup=false` to opt out of automatic app-data backup. Uninstalling Glitchik removes its private app data under Android's normal uninstall behaviour.

## Security

The app uses Android's application sandbox and system URI permission model. The current build does not claim end-to-end encryption, cloud security, or protection against a compromised device, malicious document provider, malware with device-level privileges, or a third-party service's own data practices.

## Children and age-appropriate use

The app should not collect personal data from children through an account or telemetry system. Provider integrations must follow each provider's age and eligibility rules; the app must not ask users to misstate their age or bypass an age restriction. Before any public release, the publisher must review applicable child privacy and family-safety rules in each target market.

## Publisher contact — required before release

**This section is intentionally incomplete. Do not publish this policy until it is replaced with a monitored, valid contact method and the publisher's legal identity.**

- Publisher/legal entity: [ADD BEFORE RELEASE]
- Privacy contact: [ADD A MONITORED CONTACT ADDRESS OR FORM BEFORE RELEASE]
- Copyright/rights contact: [ADD A MONITORED CONTACT ADDRESS OR FORM BEFORE RELEASE]
- Effective date: [SET ON PUBLICATION]

This document describes the implementation observed in the named build, not every future version. Material changes to data handling require this notice to be updated before shipping the changed build.
