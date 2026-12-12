# Birthdays

A calendar for birthdays, anniversaries and remembrance days on Android. Kotlin, Jetpack Compose, Material 3, Room.

**Version 1.7** · Android 8.0 or later · [Download the APK](https://github.com/umang988/YearBook/releases/latest)

- **Occasions:** birthday, marriage anniversary, engagement anniversary, death anniversary, or Other with your own name for it (for example Graduation). Anniversaries get a little heart or ring after the name, Other gets a star, and a remembrance shows a flower instead of a face.
- **Faces:** everyone gets a drawn face on a pastel blob: sweet, happy, wink, lashes, grin or in love, in one of seven colours. New entries pick one from the name until you choose.
- **Upcoming:** a big pink card for the next date, with bunting and a countdown, then a lavender box for everyone else under their date. On the day the card says "Today!", the face gets a party hat, and confetti falls once.
- **Calendar:** a swipeable month grid with a colour dot for each date. Tap a day to filter the list.
- **Star and heart friends:** on anyone's page (or in the form), make them a ★ star friend or a ♥ heart friend. Both stand out in every list and on the calendar, come first on a shared day, and get a bigger party on their day: stars or hearts in the bunting and round the face, a sticker on the big card, and a longer burst of star or heart confetti on the card and on their page. Star friends' rows get a gold star on a butter paper layer; heart friends' rows turn pink with a heart. The heart at the top left of Upcoming switches to just your favourites. Remembrance days stay quiet.
- **Heart friends are never forgotten:** they are reminded a week, 3 days and a day ahead and on the day, whatever the reminder settings say, even with reminders switched off. On their day a second nudge comes at 7 pm ("Have you wished Neha yet?"), unless the morning reminder is set for 5 pm or later. Their notifications use a separate "Heart friends" channel at high importance, so they pop up and make a sound.
- **Details:** tap anyone for their page: the date, the count, your note, Edit and Delete (with undo).
- **Add or edit:** a face and colour, the occasion, a name (a couple works too, like "Rahul & Priya"), the day, month and an optional year, plus notes. With a year, the app counts it: "Turns 31", "7th marriage anniversary", "11th death anniversary", "6 years since Graduation".
- **Reminders:** a notification on the day at a time you choose, plus optional ones the day before, 3 days before, or a week before. Reminders come back after a reboot or a clock change.
- **Death anniversaries** are kept quiet. There's no confetti or party hat, and the notification reads "Remembering Nanaji today".
- **Import from contacts:** brings in the birthdays, anniversaries and custom-labelled dates saved in your phone's contacts, and skips any already added.
- 29 February dates fall on 28 February in non-leap years.
- **App updates:** each time Settings opens, it looks for the newest [release](https://github.com/umang988/YearBook/releases) on GitHub. When there's a newer version, the box at the bottom turns pink and says **Update now**, with what's new under it. A tap downloads the APK and opens Android's installer, which asks before updating; the first time, Android asks you to allow installs from this app. Your dates and reminders are kept.

## Privacy

Your dates stay on the phone, in the app's own database. The app goes online only for App updates: it reads the latest release on GitHub and downloads its APK. That needs the internet permission, and installing needs Android's "Install unknown apps" permission for this app, which Android asks for the first time.

## Build

```sh
# Git Bash
export JAVA_HOME="$USERPROFILE/.jdks/jdk-21.0.13.1+2"
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease      # app/build/outputs/apk/release/app-release.apk (shrunk, signed with the debug key)
```

Install on a phone with USB debugging on:

```sh
adb install -r app/build/outputs/apk/release/app-release.apk
```

The release build is signed with the debug key so you can sideload it. Use a real signing key before publishing to the Play Store. Android only updates an app with an APK signed by the same key, so releases must be built on the computer whose debug key signed the copies already installed.

## Versions

The version is set in [`app/build.gradle.kts`](app/build.gradle.kts) and shown at the bottom of Settings. Every APK that differs from the last one gets a new number, and no number is used twice:

- `versionCode` goes up by one every time.
- `versionName` raises the minor number for a new feature or a visible change (1.6 → 1.7), and the patch number for a release with only fixes (1.7 → 1.7.1).
- Each version is one commit titled like `Birthdays 1.7 (build 8)`, tagged `v1.7`.

To publish a version so phones can update to it from Settings:

```sh
./gradlew assembleRelease
git commit -am "Birthdays 1.7 (build 8)"   # the message body becomes "What's new" in the app
git tag -a v1.7 -m "Birthdays 1.7 (build 8)"
git push --follow-tags
powershell -ExecutionPolicy Bypass -File scripts/publish-release.ps1
```

[`scripts/publish-release.ps1`](scripts/publish-release.ps1) creates the GitHub release for the tag and attaches the APK as `birthdays-<version>.apk`. The app compares the tag with its own `versionName`, so a version that is only tagged, with no release, never reaches phones.

| Version | What changed |
|---|---|
| 1.8 (build 9) | Each date sits inside its card: rows show the days left, a dotted line and a little calendar page; the big card does the same. |
| 1.7 (build 8) | Settings → App updates: finds a newer version on GitHub and installs it. |
| 1.6 (build 7) | Star and heart friends. Heart friends are always reminded, with a second nudge at 7 pm on the day. |
| 1.5 | Favourites (database version 4). |
| 1.4 | Wedding and engagement faces. A new entry starts with a random face and colour. |
| 1.3 | Theme setting: Light, Dark or Match phone. |
| 1.2 | Kawaii notebook redesign with drawn faces (database version 3). |
| 1.1 | Marriage, engagement and death anniversaries, and Other (database version 2). |
| 1.0 | Birthdays, the calendar, reminders and import from contacts. |

Versions 1.0 to 1.5 were made before the project was in git and were all built as 1.0 (build 1). They were numbered afterwards, one number per round of features, so they have no commits or tags of their own. The first commit is 1.6.

## Database upgrades

Room exports each schema version to `app/schemas/`. Version 2 added the `kind` and `label` columns with an automatic migration, so entries saved by version 1 come through as birthdays. Version 3 added `face`; older entries have none and get one picked from their name. Version 4 added `favorite`, off for everyone already saved. It holds a `Favorite` code: 0 none, 1 heart, 2 star. The codes are fixed, so people hearted before stars existed stay heart friends. If you change the `Birthday` entity, bump the version and add another `AutoMigration`, or a manual `Migration` if Room can't work it out. `MigrationTest` checks that a version 1 database opens cleanly through every migration.

## Tests and screenshots

```sh
./gradlew testDebugUnitTest
```

This runs the date, wording, reminder, contact-import, migration and app-update tests. It also renders every screen with Robolectric into `app/build/screenshots/`, so you can review the UI without a device. The current renders are in [docs/screenshots](docs/screenshots).

## Design

A kawaii notebook, direction C from the design canvas, built with the `frontend-design` skill in `.claude/skills/`.

- **Page and sheet:** a pink page `#FFD3E4` with one cream sheet of grid paper `#FFF9E8` (pale `#FBEFC8` lines every 40dp), shadowed down and to the left in pink.
- **Titles:** lilac `#6A55B8` on a pink cloud `#FFB8D2`. The cloud stretches for long names and the text shrinks to fit.
- **Boxes:** every item is a lilac label (usually the date) over a hand-cut lavender box `#D5CCF6`. The outlines are generated: corners jitter, radii differ and edges bow, so no two boxes match (`WonkyShape` and `WonkyPillShape` in `ui/components/Paper.kt`). Buttons, tabs and chips are cut the same way, and they squish a little when pressed instead of rippling.
- **Next date:** a big pink card `#FFC9DC` on a lilac sheet, with pastel bunting and a large face on a white halo. Death anniversaries stay quiet: no bunting, hat or confetti.
- **Doodles:** a few flat lilac stars and pink hearts on the paper.
- **Type:** Fredoka for titles, labels and numbers, Nunito for reading. Both are under the SIL Open Font License, bundled as one static file per weight.
- **Dark mode:** follows the phone by default; Settings → Theme can fix it to Light or Dark instead (the paper fades across when you switch). The page turns plum `#2B1D33`, the sheet ink-blue `#221E36` and the boxes deep lilac `#3A3360`; the cloud and the big card stay pink.
