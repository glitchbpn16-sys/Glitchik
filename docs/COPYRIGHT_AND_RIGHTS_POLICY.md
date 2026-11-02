# Copyright, content rights and complaint handling

**Release gate:** this policy is an engineering and operations draft. It is not a DMCA safe-harbour registration, an EU DSA compliance determination, a licence to music, or a guarantee against complaints or legal claims. Do not claim any of those effects.

## 1. Current product boundary

The current Glitchik build is designed as a local media player:
- user-selected audio files and Android MediaStore entries are played on the user's device;
- Room stores local content URIs and basic metadata, not audio bytes;
- Media3 handles playback and exposes Android's media session controls;
- playback resumption stores a local playlist snapshot of content/file URIs and the current position;
- the optional downloader passes a user-supplied direct HTTPS file URL to Android DownloadManager after an explicit rights confirmation;
- the app does not provide public uploads, public user profiles, file sharing, a cloud media library or an app-operated music-streaming backend.

This boundary must remain accurate. If the product later adds server storage, user uploads, sharing, public playlists, user comments, public catalogues or creator uploads, this policy and the legal analysis must be redone before that feature is released.

## 2. Rights required

A user must have a lawful basis for every use of a work. Depending on the use, separate rights may exist in:
- the musical composition and lyrics;
- the sound recording / master recording;
- cover artwork, photographs and illustrations;
- music videos and other audiovisual material;
- metadata, logos, names and other protected brand elements.

A service's permission to stream a track in its official app does not automatically grant permission to copy the stream, add the track to a different app, cache it, or distribute it. A Creative Commons or public-domain label must be checked against the exact work, version, attribution requirements, restrictions on commercial use and restrictions on adaptations. A search result or file URL is not proof that a licence is valid.

## 3. Direct stream and download feature guardrails

Direct stream playback and file downloading are separate functions. A public audio URL does not prove that the uploader has licensed the work for third-party streaming. Users must use only sources whose rights holder or licence expressly permits independent player playback. The app must not market this field as a way to obtain commercial music for free or to bypass provider access restrictions.

For online playback, Glitchik sends the user-entered direct HTTPS audio URL to Media3. It does not save the URL to the local library or the resumption queue and does not create an offline copy. This does not itself make the stream lawful; the source must be authorised.



The direct-file downloader is not a streaming-service downloader. It must:
- accept only direct HTTPS file URLs for supported media formats;
- reject known streaming-service page hosts and must not resolve or extract streaming manifests;
- require the user to confirm they have the right to save and retain the file;
- clearly state that the app does not verify the source or licence and that the confirmation is not a licence;
- never decrypt, rip, record, remove DRM, block ads or bypass access controls;
- not be marketed as a way to obtain copyrighted music for free or to replace subscription/offline features in third-party services.

Before public distribution, the publisher should decide whether the generic URL-download field is necessary. If it is retained, its warning and provider-host block list must be maintained and tested. A host block list is not a substitute for rights review, because links can redirect and new services can appear.

## 4. Provider adapters

Every provider adapter requires a written review record containing:
1. the provider's current official API terms and documentation;
2. user eligibility and account requirements;
3. the specific scopes and data requested;
4. content playback, caching, offline, attribution and commercial-use rules;
5. secret storage and token revocation design;
6. privacy-policy changes, data minimisation and deletion behaviour;
7. a test showing that unsupported actions are unavailable.

Do not use scraping, private APIs, reverse-engineered endpoints, cookie sharing, credential sharing, DRM bypass or subscription circumvention as substitutes for an approved API.

## 5. Rights complaint workflow

Before release, publish a monitored rights-reporting contact or form and an in-app or public route that makes it easy to find. The publisher must be able to receive and review notices.

For each report, the operator should:
- record the date, complainant contact, identified work, exact allegedly infringing Glitchik material, its location/version, the claimed rights basis and a good-faith statement;
- acknowledge receipt and assess whether the report identifies material controlled by the publisher;
- preserve relevant project/release records without unnecessarily collecting user personal data;
- temporarily remove or disable the specific publisher-controlled material where a credible claim warrants it, while avoiding broader action than necessary;
- request further details where ownership, scope or location is unclear;
- document the decision, changes made and any response;
- provide a correction or appeal route where material was removed in error;
- seek qualified legal advice for disputed ownership, counter-notices, court orders or threats of litigation.

Because the present build does not host users' music, the publisher generally cannot remove a local media file from a user's device. The publisher can still review and remove its own code, assets, documentation, branding, store listing or any publisher-controlled server material if such material is introduced later.

## 6. EU and platform policy considerations

The Digital Services Act requires covered hosting services to provide a notice-and-action mechanism. Whether any specific Glitchik release or distribution model qualifies as a hosting service or another regulated intermediary must be assessed against the actual product and target markets; do not self-certify an exemption in this file.

The EU Copyright in the Digital Single Market Directive contains specific rules for online content-sharing service providers. A local-only player is not designed to give the public access to user-uploaded works, but adding hosted uploads or sharing could materially change the analysis.

Google Play prohibits copyright and trademark infringement and apps that encourage infringement. If future builds add user-generated content visible to others, the relevant Google Play UGC policy requires additional terms, reporting and moderation controls.

## 7. Originality and branding

- Keep Glitchik's name, Blobby mascot, artwork, UI copy, layouts, animations and sound effects original.
- Do not use third-party app logos, screenshots, proprietary fonts, album artwork or marketing assets without permission or an applicable licence.
- Mention providers only to identify compatible destinations or explain factual interoperability; do not imply partnership, sponsorship or endorsement.
- Keep the clean-room and dependency-provenance records up to date.

## 8. Required release details

The following must be completed before distribution:
- publisher's legal identity;
- monitored copyright/rights contact or notice form;
- privacy contact and public privacy-policy URL;
- public Terms of Use URL;
- target-country and age-suitability review;
- a qualified review of direct-download wording and provider adapters;
- dependency/asset licence inventory and release archive of notices.
