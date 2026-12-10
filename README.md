# TravelNote

A collaborative trip journal for Android. Create a trip, invite friends with a
six-character code, and build a shared day-by-day itinerary of flights, trains
and other journeys, activities, expenses and notes. Everything syncs in real
time, and spending is tracked against the trip budget.

Built with **Kotlin**, **Jetpack Compose (Material 3)** and **Firebase**.

## Features

- **Accounts:** email/password sign-up and sign-in with a persistent session,
  change password, and an editable nickname and avatar.
- **Trips:** name, destination, dates, budget, currency and cover art. Owners
  can edit or delete a trip; members can leave.
- **Trip page:** an agenda of the days and their plans, with today highlighted
  during the trip, the budget bar, and a map of the trip's places.
- **Invite by code:** every trip gets a join code. Owners can regenerate it or
  lock the trip to stop new members joining.
- **Day-by-day itinerary:** a timeline of journeys by plane, train, bus, ferry
  or car (from, to, operator, arrival and booking code) and activities with a
  time, place and cost, plus free-text notes. Times are picked on the clock
  dial and shown in the phone's 12- or 24-hour style. A Select mode deletes
  several entries at once.
- **Places and maps:** search nearby places and addresses, use the phone's
  location, or drop a pin on the map, for an activity or an expense.
- **Expenses:** categorised expenses with an optional place and a "paid by"
  member, shown with currency symbols. The trip shows a live budget bar,
  per-day totals, and how much each member has paid.
- **Real-time collaboration:** Firestore listeners keep every member's screens
  in sync, and each entry is tagged with the member who added or paid for it.

## Tech stack

| Area | Technology |
| --- | --- |
| UI | Jetpack Compose, Material 3 1.5 (expressive motion), Navigation Compose |
| State | ViewModel, Compose state and `StateFlow`, Kotlin coroutines and `Flow` |
| Backend | Firebase Authentication, Cloud Firestore (snapshot listeners) |
| Maps and places | MapLibre Native with OpenFreeMap tiles, Geoapify place search |
| Device | Fused Location Provider (Google Play services) |
| Testing | JUnit, Robolectric, Roborazzi screenshots of every preview, Firestore rules tests on the emulator |
| Build | Gradle Kotlin DSL with a version catalog, AGP 9.5, Kotlin 2.2, compile SDK 37, min SDK 28, target SDK 36 |

## Architecture

MVVM with a thin repository layer and manual dependency injection:

```
Compose screen  →  ViewModel  →  Repository interface  →  Firebase implementation  →  Firestore / Auth
```

```
app/src/main/java/com/wergogo/travelnote/
├── data/
│   ├── AppContainer.kt         # manual DI, created once in TravelNoteApplication
│   ├── model/                  # domain models and form "draft" classes
│   ├── places/                 # Geoapify place search
│   ├── repository/             # Auth, Profile, Trip and Day repository interfaces
│   └── source/firebase/        # Firestore/Auth implementations exposing Flows via callbackFlow
├── ui/
│   ├── navigation/             # routes and NavHost
│   ├── components/             # shared composables (TripCard, BudgetBar, pickers, …)
│   ├── map/                    # the MapLibre map, shared by the place picker and trip map
│   ├── theme/                  # Material 3 colours and typography
│   └── <feature>/              # one package per screen: Screen + ViewModel
└── util/                       # dates, times and money, bundled images, location helper
```

Firestore data model:

```
users/{uid}
trips/{tripId}
├── members/{uid}               # nickname and avatar copied in for fast reads
└── days/{yyyy-MM-dd}
    ├── events/{eventId}
    ├── expenses/{expenseId}
    └── notes/{noteId}
joinCodes/{CODE}                # code → tripId lookup used to join a trip
```

## Security rules

Every Android app ships its Firebase API key, so the
[Firestore security rules](firebase/firestore.rules) are what protects the data:

- A trip and everything in it is visible only to its members.
- Profiles are private to their owner.
- Only the owner can change a trip's settings or delete it.
- A non-member can add only themselves, and only to an open trip they have the code for.
- Entries record who created them, and that can't be forged.

The rules are covered by emulator tests that replay each of the app's reads and writes, plus a
list of attacks that must be refused:

```bash
cd firebase
npm install
npm test      # starts the Firestore emulator (needs Java 21+) and runs the rules and migration tests
```

Projects with data from before 1.0.2 should run the one-off migration in
[`firebase/scripts/migrate-1.0.2.mjs`](firebase/scripts/migrate-1.0.2.mjs) before publishing the
rules. The script's header shows how to run it.

## Getting started

**Requirements:** a recent Android Studio (JDK 21), Android SDK 37, and a
Firebase project.

1. Clone the repository.
2. In the [Firebase console](https://console.firebase.google.com/), add an
   Android app with the package name `com.wergogo.travelnote`, then download
   its `google-services.json` into `app/`. The file is gitignored; the build
   fails without it.
3. Enable **Authentication → Email/Password** and create a **Cloud Firestore**
   database. Publish the rules in `firebase/firestore.rules` (Firestore →
   Rules).
4. Optional, for place search: get a free API key at
   [geoapify.com](https://www.geoapify.com/) and add `geoapify.api.key=YOUR_KEY`
   to `local.properties`, which is gitignored. Without it, the place picker
   still offers the phone's location and the map.
5. Open the project in Android Studio and run it, or from the command line:

   ```bash
   ./gradlew installDebug
   ./gradlew testDebugUnitTest       # unit tests: ViewModels, helpers and form UI
   ./gradlew recordRoborazziDebug    # renders every preview to app/build/outputs/roborazzi
   ```

## Status

Version 1.0 was built as a university mobile-development course project. It is
now being developed further as a personal project.

Version 1.0.3 adds:
- a trip page with an agenda of the days, today highlighted, and a trip map;
- a timeline day screen with a floating add dock and a Select mode;
- trains, buses, ferries and car trips alongside flights;
- places for activities and expenses: search, the phone's location, or a pin on the map;
- a clock-dial time picker, with quick times for activities and an automatic next-day arrival;
- times in the phone's 12- or 24-hour style, and amounts with currency symbols;
- Material 3 1.5 with expressive motion, and a screenshot of every preview;
- a release APK with 64-bit ARM native code only (about 24 MB, map engine included);
- bug fixes:
  - forms save once per tap, and keep saving when the phone turns;
  - Home offers Retry when trips can't load, instead of spinning forever;
  - trip and day screens say when a trip is no longer available;
  - deleting a trip also deletes its days and entries;
  - leaving or deleting a trip goes back to My Trips only when it worked.

Version 1.0.2 adds:
- membership-based Firestore rules with emulator tests;
- join-code lookups with atomic batched writes;
- ViewModel unit tests;
- R8 code and resource shrinking, which takes the release APK from ~60 MB to under 10 MB;
- bug fixes:
  - days list events in time order;
  - amounts like "12,50" or "1,500" parse the same in any locale;
  - location works on Android 12+;
  - profile changes reach older entries.

## Credits

Map tiles by [OpenFreeMap](https://openfreemap.org/), place search powered by
[Geoapify](https://www.geoapify.com/), map and place data
© [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors.
