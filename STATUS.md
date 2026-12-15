# Status

Version 1.0 was the final project for a university mobile-development course: an original app and
idea, approved by the instructors and built solo. It is now being developed further as a personal
project.

Version 1.0.4 adds:
- trip map pins that join one group, like "3–5", where they would overlap, and zoom in when tapped;
- place search that leans toward the day's places, the trip's saved places before you type, and a
  search box on the map, to move the pin to the exact spot;
- the phone's position looked up only on today's page, and fewer place search requests;
- sharper trip covers in WebP, with a bridge and a road to choose, in less space;
- trip page rows that stack at large font sizes, so plan names stay readable;
- a release APK of about 20 MB, down from 22 MB, mostly thanks to the covers;
- bug fixes:
  - Near you no longer times out where nothing is around;
  - the booking field's label stays on one line at the largest font.

Version 1.0.3 adds:
- a trip page with an agenda of the days, today highlighted, and a trip map;
- a timeline day screen with a floating add dock and a Select mode;
- trains, buses, ferries and car trips alongside flights;
- places for activities and expenses: search, the phone's location, or a pin on the map;
- a clock-dial time picker, with quick times for activities and an automatic next-day arrival;
- times in the phone's 12- or 24-hour style, and amounts with currency symbols (a plain $ for
  every dollar), with new trips in Canadian dollars;
- Material 3 1.5 with expressive motion, and a screenshot of every preview;
- a release APK with 64-bit ARM native code only (about 22 MB, map engine included);
- an accessibility pass: text contrast to WCAG AA, layouts that hold at the largest font size,
  and screen-reader labels that read each plan as one item;
- editable notes, a progress bar while a trip or day loads, and form problems shown at their field;
- forms with Save above the keyboard, a prompt before discarding changes, and one range picker for
  a trip's dates;
- a Home screen with New trip first, and cards that show where today falls in each trip;
- maps drawn with OpenGL ES, so they open on emulators and phones without a Vulkan driver;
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

Version 1.0.1 adds:
- a choice of animal-themed profile avatars in place of the color blocks (icons by Freepik);
- each member's total trip spending, on the Members page;
- any member as the payer when adding an activity or expense.
