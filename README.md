# EventCalendar

[![](https://jitpack.io/v/michael-winkler/EventCalendar.svg)](https://jitpack.io/#michael-winkler/EventCalendar)
[![Last commit](https://img.shields.io/github/last-commit/michael-winkler/EventCalendar?style=flat)](https://github.com/michael-winkler/EventCalendar/commits)
![GitHub all releases](https://img.shields.io/github/downloads/michael-winkler/EventCalendar/total)
[![API XML](https://img.shields.io/badge/API_XML-23%2B-orange.svg?style=flat)](https://android-arsenal.com/api?level=23)
[![API Compose](https://img.shields.io/badge/API_Compose-24%2B-orange.svg?style=flat)](https://android-arsenal.com/api?level=24)
[![License Apache 2.0](https://img.shields.io/badge/License-Apache%202.0-blue.svg?style=true)](http://www.apache.org/licenses/LICENSE-2.0)

A powerful and highly customizable **Event Calendar Library** for Android. Whether you are using the classic **XML/View System** or the modern **Jetpack Compose**, this library provides a smooth, Material 3 inspired calendar experience.

---

## 📸 Screenshots

<p align="center">
  <img src="images/Screenshot_compose.png" alt="Month view of the Compose calendar on a phone" height="500"> &nbsp;&nbsp;&nbsp;&nbsp;
  <img src="images/Screenshot_xml.png" alt="Month view of the XML calendar on a phone" height="500">
</p>
<p align="center">
  <i>Left: Jetpack Compose Module | Right: XML / View System Module</i>
</p>
<p align="center">
  <img src="images/Screenshot_compose_tablet.png" alt="Compose calendar on a tablet in landscape" height="300"> &nbsp;&nbsp;
  <img src="images/Screenshot_compose_foldable.png" alt="Compose calendar on an unfolded foldable" height="300">
</p>
<p align="center">
  <i>Compose on a tablet (landscape) and an unfolded foldable</i>
</p>

---

## 📦 Modules

Choose the module that fits your project:

### 🚀 [EventCalendar Compose](./compose/README.md)
*For modern Jetpack Compose projects.*
- Built 100% with Compose.
- **Min SDK: 24**
- Supports horizontal paging.
- Continuous **multi-day events** (week-overlapping, with optional auto-merge).
- Made for **phones, tablets and foldables** (half open too), with **keyboard and mouse** support.
- Custom `CalendarController` and `CalendarEventsStore`.
- **[Read Compose Documentation →](./compose/README.md)**

### 🏛️ [EventCalendar XML (View System)](./xml/README.md) — ⚠️ Deprecated
*For classic XML-based projects.*

> [!WARNING]
> **The XML module is deprecated.** It is no longer developed: no new features, no new APIs and
> no further development. It remains available for existing projects, but new projects should use
> the **[Compose module](./compose/README.md)**, and existing projects should plan to migrate.

- `EventCalendarView` & `EventCalendarSingleWeekView`.
- **Min SDK: 23**
- Paging via ViewPager2.
- Full XML attribute support.
- **[Read XML Documentation →](./xml/README.md)**

---

## 🛠 Installation

### 1) Add JitPack repository
Add it to your `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}
```

### 2) Add the dependency
Replace `LATEST_VERSION` with [![](https://jitpack.io/v/michael-winkler/EventCalendar.svg)](https://jitpack.io/#michael-winkler/EventCalendar)

```kotlin
dependencies {
    // For Jetpack Compose (Min SDK 24)
    implementation("com.github.michael-winkler.EventCalendar:compose:LATEST_VERSION")

    // For XML / View System (Min SDK 23) – deprecated, no further development
    implementation("com.github.michael-winkler.EventCalendar:xml:LATEST_VERSION")
}
```

---

## 📱 Sample App
You can download the latest sample APK from the releases page:  
**[Download latest Sample App](https://github.com/michael-winkler/EventCalendar/releases)**

---

## 📄 License
```text
Copyright Author @NMD [Next Mobile Development - Michael Winkler]

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

   http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```

---
If you like this library, feel free to **star** it! ⭐
