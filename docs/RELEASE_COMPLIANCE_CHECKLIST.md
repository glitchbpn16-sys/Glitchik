# Glitchik pre-release checklist

This checklist is a release gate, not a guarantee that no complaint or legal action can occur.

## Product and playback
- [ ] Local imports work through Android's document picker.
- [ ] MediaStore scan works only after permission is granted and can be skipped.
- [ ] Files play offline after the relevant URI access remains valid.
- [ ] Playback continues when the Activity is backgrounded or the screen locks.
- [ ] Wired, Bluetooth and system media controls play/pause/skip correctly.
- [ ] Playback resumption restores the local queue, position, repeat/shuffle state and speed only after an explicit resume action.
- [ ] A permitted direct HTTPS audio/radio stream plays through Media3, including with the screen locked.
- [ ] Remote stream URLs are not written to Room or the playback-resumption snapshot, and no offline copy is created.
- [ ] Invalid stream links, missing files and network errors produce a useful message and do not crash the player.
- [ ] Audio focus and headphone-disconnect behaviour are tested.
- [ ] Shuffle preview reflects Media3's actual next index.
- [ ] Repeat Off / All / One and playback speed controls work.
- [ ] Clearing the Glitchik library does not delete original audio files.
- [ ] A moved, deleted or revoked file is handled gracefully.

## Online catalogue, video and downloads
- [ ] Search results show the archive source and the detected CC/PD licence metadata.
- [ ] Check the archive item's rights page and the exact file's terms before every download or redistribution.
- [ ] Download URLs are restricted to direct HTTPS archive.org download endpoints and supported media extensions.
- [ ] Wi-Fi-only mode, size limits, DownloadManager notifications, failure paths and existing-file behaviour are tested.
- [ ] Online audio joins the Media3 queue without being written to Room or offline playback-resumption storage.
- [ ] Local files and online tracks both support seek, next/previous, shuffle, repeat, speed and background audio where supported.
- [ ] Video playback, orientation, controls, lifecycle release and screen-on handling are tested.
- [ ] SponsorBlock only makes read-only lookups, uses hash-prefix privacy, displays attribution, and does not submit segments/votes or claim to remove YouTube ads.
- [ ] SponsorBlock CC BY-NC-SA 4.0 terms are reviewed for the actual distribution model.

## Copyright, provider and branding
- [ ] Every bundled audio/image/font/icon asset has a licence or documented permission.
- [ ] Album art comes from user files or a source with appropriate rights; no third-party app artwork is copied.
- [ ] Provider API terms are rechecked immediately before enabling each adapter.
- [ ] No private API scraping, credential sharing, DRM bypass, advertisement removal or subscription circumvention exists.
- [ ] Spotify Platform remains unavailable to known or suspected child users; users are never asked to misstate their age.
- [ ] YouTube playback stays in the official YouTube experience where required by its developer policies.
- [ ] Any third-party style profile is an original design, not a copied screen or branded impersonation.
- [ ] Direct-stream wording says Glitchik does not verify rights or grant a licence.
- [ ] Direct stream endpoints are tested against service-page URLs, video URLs and unsupported manifests; no third-party restrictions are bypassed.
- [ ] The removed arbitrary-URL downloader is not present in the release build or store description.

## Privacy and security
- [ ] The final APK's permissions match the public privacy policy.
- [ ] No API keys, OAuth client secrets, access tokens, signing keys or passwords are packaged or committed.
- [ ] No analytics or advertising collection is enabled without an accurate notice and lawful basis.
- [ ] A public privacy policy and Terms of Use are available at stable URLs.
- [ ] Publisher identity, support contact and rights-reporting contact are real and monitored.
- [ ] User data deletion and local-file deletion behaviour are tested and accurately explained.
- [ ] Google Play Data Safety and content-rating declarations match the exact release.

## Legal / publisher review
- [ ] An adult publisher representative reviews the distribution plan and provider contracts.
- [ ] Qualified legal review covers each target jurisdiction and whether the app's features create intermediary, copyright, consumer, privacy or child-safety obligations.
- [ ] Dependency SBOM and complete licence report are archived.
- [ ] Rights complaint, takedown, response and appeal procedures are operational.
- [ ] Store name, icon, screenshots and descriptions contain no misleading affiliation claims.
- [ ] No release statement promises immunity from lawsuits, takedowns, provider termination or platform enforcement.
