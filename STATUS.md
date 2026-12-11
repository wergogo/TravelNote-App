# Status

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
