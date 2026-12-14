# EventCalendar (XML/View System)

> [!WARNING]
> **Deprecated – no further development.** The XML/View module is no longer developed: it gets no
> new features, no new APIs and no further development. `EventCalendarView` and
> `EventCalendarSingleWeekView` are marked `@Deprecated`. Use the
> **[Jetpack Compose module](../compose/README.md)** for new projects and plan a migration for
> existing ones.

A highly customizable **Month Calendar View** for the Android View System (XML), featuring event
support, Material 3 design, and smooth navigation.

---

## 📸 Screenshot

<p align="center">
  <img src="../images/Screenshot_xml.png" alt="Month view of the XML calendar on a phone" height="500">
</p>

---

## 🚀 Installation

### 1) Add JitPack repository

In your `settings.gradle.kts` or root `build.gradle.kts`:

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
    implementation("com.github.michael-winkler.EventCalendar:xml:LATEST_VERSION")
}
```

---

## Requirements

- **Min SDK:** 23
- **Kotlin:** 2.0+
- **Material Components:** 1.12.0+
- **Localization:** Supports English, German, Czech, and Polish.

---

## 🛠 Features

- **Paging:** Horizontal month-to-month paging using ViewPager2.
- **Expressive UI:** Modern Material 3 look and feel.
- **Single Week View:** `EventCalendarSingleWeekView` for space-saving layouts.
- **Customizable:** Extensive XML attributes for colors, visibility, and behavior.
- **Edge-to-Edge:** Native support for edge-to-edge drawing.
- **Event Handling:** Easy-to-use API for adding and managing events.

---

## 📖 Usage

### XML Layout (Full Month)

Add the `EventCalendarView` to your layout with all available attributes:

```xml

<com.nmd.eventCalendar.EventCalendarView
    android:id="@+id/eventCalendarView"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    app:ecv_calendar_week_visible="true"
    app:ecv_header_visible="true"
    app:ecv_week_start_day="monday"
    app:ecv_expressive_ui="true"
    app:ecv_edge_to_edge_enabled="false"
    app:ecv_disallow_intercept="false"
    app:ecv_count_visible="true"
    app:ecv_event_item_automatic_text_color="true"
    app:ecv_current_weekday_text_color="@color/primary"
    app:ecv_current_day_background_tint_color="@color/primary"
    app:ecv_current_day_text_color="@color/white"
    app:ecv_count_background_tint_color="@color/secondary"
    app:ecv_count_background_text_color="@color/white"
    app:ecv_event_item_text_color="@color/white"
    app:ecv_event_item_dark_text_color="@color/black"
    app:ecv_expressive_cw_background_tint_color="#F0F0F0"
    app:ecv_expressive_day_background_tint_color="#FFFFFF" />
```

### XML Layout (Single Week)

For a more compact layout, use the `EventCalendarSingleWeekView`. It supports most attributes of the
full view:

```xml

<com.nmd.eventCalendar.EventCalendarSingleWeekView
    android:id="@+id/eventCalendarSingleWeekView"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    app:ecv_calendar_week_visible="true"
    app:ecv_expressive_ui="true"
    app:ecv_header_visible="false"
    app:ecv_week_start_day="monday" />
```

### Programmatic Setup

Initialize events and listeners in your Activity or Fragment (works for both View types):

```kotlin
val calendarView = binding.eventCalendarView // or eventCalendarSingleWeekView

// Add Events
calendarView.events = arrayListOf(
    Event(date = "24.12.2025", name = "Christmas", backgroundHexColor = "#FF0000"),
    Event(date = "01.01.2026", name = "New Year", backgroundHexColor = "#00FF00")
)

// Listen for Clicks
calendarView.addOnDayClickListener(object : EventCalendarDayClickListener {
    override fun onClick(day: Day) {
        Log.d("Calendar", "Clicked on: ${day.date}")
    }
})

// Listen for Scroll/Month Changes (Full Month View only)
calendarView.addOnCalendarScrollListener(object : EventCalendarScrollListener {
    override fun onScrolled(month: Int, year: Int) {
        Log.d("Calendar", "Visible month: $month/$year")
    }
})
```

---

## ⚙️ Configuration

### Customizing Colors via Theme

You can also override the default styles in your `themes.xml`:

```xml

<style name="ECV_TEXT_ICON_COLOR">
    <item name="android:textColor">#FF5733</item>
    <item name="tint">#FF5733</item>
</style>
```

---

## 📦 Data Models

### Event

```kotlin
data class Event(
    val date: String, // Format: dd.MM.yyyy
    val name: String,
    val backgroundHexColor: String,
    val data: Any? = null,
    val timeRange: EventTimeRange? = null
)
```

### Day

```kotlin
data class Day(
    val value: String,        // Day of month (e.g. "31")
    val isCurrentMonth: Boolean,
    var isCurrentDay: Boolean,
    var date: String          // Format: dd.MM.yyyy
)
```
