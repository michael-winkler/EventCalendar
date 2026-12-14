# EventCalendarCompose

A simple, highly customizable **month, week, and day calendar** for **Jetpack Compose** with
per-day events, **continuous multi-day events**, time-based layouts, optional ISO week numbers, and
horizontal paging.

---

## 📸 Screenshots

<p align="center">
  <img src="../images/Screenshot_compose.png" alt="Month view of the Compose calendar on a phone" height="500">
</p>
<p align="center">
  <img src="../images/Screenshot_compose_tablet.png" alt="Compose calendar on a tablet in landscape" height="320"> &nbsp;&nbsp;
  <img src="../images/Screenshot_compose_foldable.png" alt="Compose calendar on an unfolded foldable" height="320">
</p>
<p align="center">
  <i>Phone, tablet (landscape) and unfolded foldable</i>
</p>

---

## Installation (JitPack)

### 1) Add JitPack repository

In your **root** `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}
```

### 2) Add the dependency

Replace `LATEST_VERSION`
with [![](https://jitpack.io/v/michael-winkler/EventCalendar.svg)](https://jitpack.io/#michael-winkler/EventCalendar)

```kotlin
dependencies {
    implementation("com.github.michael-winkler.EventCalendar:compose:LATEST_VERSION")
}
```

---

## Requirements

- **Min SDK:** 24
- **Kotlin:** 2.0+
- **kotlinx-datetime:** 0.6.0+
- **androidx.window:** 1.5.1 (included; reads the fold of foldables)
- **Jetpack Compose:** 1.7.0+
- **Material3:** 1.2.0+
- **Localization:** Supports English, German, Czech, and Polish.

---

## Minimal Setup

```kotlin
@Composable
fun MyCalendarScreen() {
    val options = defaultCalendarOptions().copy(
        calendarWeekVisible = true
    )
    val controller = rememberCalendarController(options)

    // Using kotlinx-datetime to get current date
    val today = kotlinx.datetime.Clock.System.todayIn(TimeZone.currentSystemDefault())

    val eventsStore = rememberCalendarEventsStore(
        key = "main",
        initialEvents = listOf(
            Event(
                date = today,
                name = "Project Kickoff",
                shapeColor = Color.Blue,
                textColor = Color.White
            )
        )
    )

    EventCalendarCompose(
        calendarStyle = defaultCalendarStyle(),
        calendarOptions = options,
        calendarController = controller,
        calendarEventsStore = eventsStore,
        onDaySelected = { day ->
            println("Selected: ${day.date}")
        },
        onMonthChange = { month ->
            println("Changed to: $month")
        }
    )
}
```

## Time-Based Week/Day View

For a more detailed view with time-based event positioning, use `EventCalendarWeekTime`. It
supports 1, 3, or 7-day layouts.

```kotlin
@Composable
fun MyWeekCalendarScreen() {
    val options = defaultCalendarOptions().copy(
        noOfVisibleDays = 7 // Use 1 for Day, 3 for 3-Day, 7 for Week view
    )
    val eventsStore = rememberCalendarEventsStore(
        key = "week",
        initialEvents = listOf(
            Event(
                date = today,
                name = "Team Meeting",
                shapeColor = Color.Red,
                textColor = Color.White,
                timeRange = EventTimeRange(startHour = 9, startMinute = 0, endHour = 10, endMinute = 30)
            )
        )
    )

    EventCalendarWeekTime(
        calendarStyle = defaultCalendarStyle(),
        calendarOptions = options,
        calendarEventsStore = eventsStore,
        onDaySelected = { date ->
            println("Background clicked: $date")
        },
        onEventSelected = { event ->
            println("Event clicked: ${event.name}")
        }
    )
}
```

---

## Multi-Day Events

In the month view, an event that covers more than one day is rendered as a **single continuous bar**
across the day cells it spans. Bars are split correctly across week boundaries (the part in each week
keeps a flat edge where it continues) and stay correct for any configured `weekStart`.

There are two ways to create a multi-day event:

### 1) Explicit end date (recommended)

Give a single `Event` an inclusive `endDate`. This is the unambiguous way to model a multi-day event
in the **month view**.

> Multi-day spanning is a **month-view** feature. The time-grid view (`EventCalendarWeekTime`) only
> positions events by `timeRange` within a single day (`EventTimeRange` does not cross midnight), so
> a multi-day event is not drawn as a single spanning block there.

```kotlin
Event(
    date = LocalDate(2026, 8, 6),   // start (inclusive)
    name = "Vacation",
    shapeColor = Color(0xFF039BE5),
    textColor = Color.White,
    endDate = LocalDate(2026, 8, 11) // end (inclusive) — may cross weeks/months
)
```

`endDate` is optional and defaults to `null` (single-day). An `endDate` before `date` is ignored and
treated as single-day.

### 2) Auto-merge of consecutive events

If you model a multi-day event as several **separate** single-day `Event` objects of the same type
(same `name` + colors) on consecutive days, they are automatically combined into one continuous bar.
This is controlled by `CalendarOptions.mergeAdjacentEvents` (default `true`).

```kotlin
// These three separate events render as ONE "Conference" bar spanning Tue–Thu.
listOf(
    Event(LocalDate(2026, 8, 18), "Conference", Color(0xFF3949AB), Color.White),
    Event(LocalDate(2026, 8, 19), "Conference", Color(0xFF3949AB), Color.White),
    Event(LocalDate(2026, 8, 20), "Conference", Color(0xFF3949AB), Color.White),
)
```

Auto-merge is intentionally conservative so genuinely independent occurrences (e.g. a daily recurring
appointment) are **not** joined:

- Only **all-day** events (`timeRange == null`) are merged — timed events are always kept separate.
- Only pure single-day events participate — events that already declare an `endDate` are left as-is.
- Events must share the exact type (`name` + colors) and cover strictly consecutive, gap-free days.
- A day may hold several same-type events: one forms the span, any extras remain their own chips.

Set `mergeAdjacentEvents = false` to disable this and render every event on its own day.

> **Note:** Day selection reports the underlying store events for the tapped day, so an auto-merged
> event is reported as the individual single-day event, not the span. If you want the merged span in
> your own UI too (e.g. to show a "Mon–Wed" range in a details sheet), apply the same transformation
> yourself — it is exposed publicly:
>
> ```kotlin
> val merged = mergeAdjacentEvents(store.eventsFlow.value)
> val onDay = merged.filter { it.occursOn(date) } // an auto-merged event now has an endDate
> ```

---

## Key Components

### 📅 Event Model

The `Event` class represents a calendar entry.

- **`date`**: `LocalDate` (from `kotlinx.datetime`) of the event.
- **`name`**: Title shown in the calendar.
- **`shapeColor`**: Background color of the event chip.
- **`textColor`**: Text color of the event chip.
- **`timeRange`**: Optional `EventTimeRange(startHour, startMinute, endHour, endMinute)`.
- **`endDate`**: Optional inclusive end day for multi-day events (see
  [Multi-Day Events](#multi-day-events)). Defaults to `null` (single-day).

### 🎮 Entry Points

- **`EventCalendarCompose`**: Standard month-grid view.
- **`EventCalendarWeekTime`**: Time-grid view for 1, 3, or 7 days. Events without a time range
  (including multi-day events) appear in an all-day row above the hours, and the grid initially
  scrolls to the earliest visible event.

### 🗃️ CalendarEventsStore

Provides the events to the calendar. Use `rememberCalendarEventsStore(initialEvents, key = "...")`
for the built-in, configuration-change-safe implementation, or implement the interface yourself:

```kotlin
interface CalendarEventsStore {
    // Events in a stable display order (by start date, then start time, then name).
    val eventsFlow: StateFlow<List<Event>>
    fun setEvents(events: List<Event>)
}
```

The calendar resolves which events fall on a given day on demand via `event.occursOn(date)`, so the
cost scales with the number of events, not with how many days a multi-day event spans.

The `key` identifies the store on the current screen: calls with the same key share their events,
so give **each calendar its own key**:

```kotlin
val workStore = rememberCalendarEventsStore(workEvents, key = "work")
val holidayStore = rememberCalendarEventsStore(holidayEvents, key = "holidays")
```

**Migrating from the keyless call:** `rememberCalendarEventsStore(initialEvents)` without a key still
works but is deprecated, because every keyless call on a screen shares one store (two calendars would
show the same events). Android Studio marks such calls; press <kbd>Alt</kbd>+<kbd>Enter</kbd> →
*Replace with …* to migrate in one click, then pick a meaningful key per calendar:

```kotlin
// Before (deprecated)
val store = rememberCalendarEventsStore(events)

// After
val store = rememberCalendarEventsStore(events, key = "calendar")
```

### 🎮 CalendarController

Use the controller to navigate programmatically:

- `controller.goToNextMonth()`
- `controller.goToPreviousMonth()`
- `controller.jumpToCurrentMonth()`
- `controller.goToMonth(YearMonth(2025, Month.DECEMBER))`

### ⚙️ CalendarOptions

Configure the behavior of the calendar:

- `weekStart`: Set starting day (e.g., `DayOfWeek.MONDAY`).
- `calendarWeekVisible`: Show/hide ISO week numbers.
- `minDate` / `maxDate`: Restrict navigation range.
- `isCurrentWeekOnly`: If true, only the current calendar week is displayed. `minDate`, `maxDate`
  and `openEndedWindowMonths` will be ignored. The calendar will automatically filter and show only
  events that fall within the current week.
- `noOfVisibleDays`: Number of days to show in `EventCalendarWeekTime` (1, 3, or 7). The 7-day view
  shows the current week (aligned to `weekStart`); the 1- and 3-day views start with today.
- `mergeAdjacentEvents`: If `true` (default), separate single-day, all-day events of the same type on
  consecutive days are merged into one continuous multi-day bar (see
  [Multi-Day Events](#multi-day-events)).
- `scrollBarVisible`: If `true`, a slim scroll bar shows at the trailing edge while the hours of
  `EventCalendarWeekTime` or the weeks of the phone-landscape month grid scroll, and fades out
  shortly after. Default `false`.

### 🎨 CalendarStyle

Customize colors, text sizes, and shapes:

- `monthNameTextColor`
- `dayItemBackgroundColor`
- `currentDayTextColor`
- and more...

---

## Large Screens, Keyboard & Mouse

The month calendar follows Android's
[large-screen app quality guidelines](https://developer.android.com/docs/quality-guidelines/large-screen-app-quality)
without any setup:

- **Every window size:** The layout follows the window, not the device, so split screen and freely
  resized windows work too. Phones use a compact grid (portrait) or a scrolling grid with a side
  header (landscape).
- **Tablets and unfolded foldables** (both window sides at least 600 dp): larger day numbers, event
  bars and month title, the month title at the start with both arrows together at the end, and a
  slim calendar-week column whose numbers sit on the line of the day numbers.
- **Foldables, half open:** Lying like a laptop (horizontal fold), the grid breaks between two
  weeks exactly at the fold. Held like a book (vertical fold), the day-column boundary nearest the
  fold moves onto it, so no day lies across the crease. The weekday labels follow the same columns.
- **Keyboard:** Tab reaches the days, the arrow keys move between them (with a clear focus ring),
  Enter selects a day. While the focus is in the calendar, **Page Up / Page Down** change the month
  and **Home** returns to the current month.
- **Mouse & trackpad:** Hand pointer and hover highlight over days, events and the month arrows;
  the **mouse wheel** pages one month per notch (a horizontal trackpad swipe pages as before; in
  phone landscape the wheel scrolls the weeks).
- **Touch targets:** The whole day column is the touch target, gaps between the cells included.
- **Scroll bar:** Optional, see `CalendarOptions.scrollBarVisible`.

> The fold is read with `androidx.window` (`WindowInfoTracker`) from the activity the calendar is
> shown in; outside an activity (previews, tests) the calendar simply ignores folds.

---

## Features

- **Paging:** Smooth horizontal paging between months.
- **Multi-Day Events:** Events spanning several days render as one continuous bar across day cells,
  split correctly across week boundaries and independent of the configured week start. Consecutive
  same-type events can be auto-merged (see [Multi-Day Events](#multi-day-events)).
- **Time-Based Grid:** Detailed weekly and daily views with precise event positioning and overlap
  handling.
- **Dynamic Events:** Cells automatically stack multiple events into aligned lanes; events that do
  not fit are collapsed into a per-day “+N” indicator.
- **Large Screens:** Adapts to phones, tablets and foldables (half open included), with keyboard
  and mouse support (see [Large Screens, Keyboard & Mouse](#large-screens-keyboard--mouse)).
- **Theming:** Full support for Material 3 and Dark Mode.
- **Lightweight:** Minimal dependencies, focused on performance.
- **Fast from the first frame:** Ships a Baseline Profile, so the calendar's hot paths are
  precompiled when your app is installed (no setup needed). Each month page picks its events in a
  single pass, so paging stays smooth even with tens of thousands of events.
- **KMP Ready:** Uses `kotlinx-datetime` and resource-based localization for future multiplatform
  support.
- **Backward Compatible:** Supports Android API level 23 and above without requiring Java 8+ API
  desugaring.

---

## Migration

### `CalendarEventsStore`: prefer `eventsFlow` over `eventsByDateFlow`

To support multi-day events efficiently, `CalendarEventsStore` now exposes events as a flat,
stably ordered list ([`eventsFlow`](#-calendareventsstore)) and resolves per-day overlap on demand,
instead of a pre-grouped `Map<LocalDate, List<Event>>`. The old map was built by expanding every
multi-day event across each covered day, so its cost grew with an event's span (a far-away `endDate`
could allocate thousands of entries).

**This upgrade is non-breaking.** `eventsByDateFlow` still exists as a `@Deprecated` alias (grouped by
**start** date, derived on demand from `eventsFlow`), so existing code keeps compiling.

**One-click migration in Android Studio / IntelliJ:** the deprecated `eventsByDateFlow` is annotated
with `ReplaceWith("eventsFlow")`. Put the caret on a usage and press <kbd>Alt</kbd>+<kbd>Enter</kbd> →
**Replace with 'eventsFlow'** (or batch it via *Analyze → Run inspection by name → “Deprecated
member”*). The rename is applied automatically; because the type changes from `Map` to `List`, adjust
the lookup itself by hand:

```kotlin
// Before
val eventsOnDay = store.eventsByDateFlow.value[date].orEmpty()

// After — occursOn() also includes multi-day events overlapping the day
val eventsOnDay = store.eventsFlow.value.filter { it.occursOn(date) }
```

**If you implemented `CalendarEventsStore` yourself**, just expose `eventsFlow: StateFlow<List<Event>>`;
`eventsByDateFlow` is inherited as a deprecated default, so nothing else is required.

> The built-in `rememberCalendarEventsStore(...)` behaves the same; only its keyless overload is
> deprecated (see "CalendarEventsStore" above).
> The `eventsByDateFlow` alias will be removed in a future major release.
