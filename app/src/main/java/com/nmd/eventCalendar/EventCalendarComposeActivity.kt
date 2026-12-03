package com.nmd.eventCalendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nmd.eventCalendar.compose.EventCalendarCompose
import com.nmd.eventCalendar.compose.EventCalendarWeekTime
import com.nmd.eventCalendar.compose.model.CalendarDay
import com.nmd.eventCalendar.compose.model.Event
import com.nmd.eventCalendar.compose.model.EventTimeRange
import com.nmd.eventCalendar.compose.model.YearMonth
import com.nmd.eventCalendar.compose.ui.config.CalendarOptions
import com.nmd.eventCalendar.compose.ui.config.CalendarStyle
import com.nmd.eventCalendar.compose.ui.config.defaultCalendarStyle
import com.nmd.eventCalendar.compose.ui.controller.rememberCalendarController
import com.nmd.eventCalendar.compose.ui.events.CalendarEventsStore
import com.nmd.eventCalendar.compose.ui.events.rememberCalendarEventsStore
import com.nmd.eventCalendar.compose.util.mergeAdjacentEvents
import com.nmd.eventCalendar.compose.util.toStringRes
import com.nmd.eventCalendar.theme.AppTheme
import com.nmd.eventCalendarSample.R
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.random.Random
import kotlin.time.Clock

class EventCalendarComposeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                Screen { onBackPressedDispatcher.onBackPressed() }
            }
        }
    }
}

@Composable
fun Screen(
    callback: () -> Unit
) {
    val initialSeed = rememberSaveable { System.currentTimeMillis() }
    // Generated once per seed, not on every recomposition of this screen.
    val initialEvents = remember(initialSeed) {
        shuffleEventsForCurrentYear(
            templates = eventTemplates,
            eventCount = 250,
            seed = initialSeed
        )
    }
    val calendarEventsStore = rememberCalendarEventsStore(initialEvents = initialEvents, key = "sample")

    var weekStartValue by rememberSaveable { mutableIntStateOf(DayOfWeek.MONDAY.isoDayNumber) }
    var headerVisible by rememberSaveable { mutableStateOf(true) }
    var showCalendarWeek by rememberSaveable { mutableStateOf(true) }
    var showCurrentWeekSheet by rememberSaveable { mutableStateOf(false) }
    var selectedDateForSheet by rememberSaveable { mutableStateOf<String?>(null) }
    var viewMode by rememberSaveable { mutableIntStateOf(0) } // 0: Month, 1: Week, 2: 3-Day, 3: Day
    val events by calendarEventsStore.eventsFlow.collectAsStateWithLifecycle()

    val selectedDayForSheet = remember(selectedDateForSheet, events) {
        selectedDateForSheet?.let { dateString ->
            val date = LocalDate.parse(dateString)
            CalendarDay(
                date = date,
                isCurrentMonth = true,
                // Apply the same auto-merge the month view uses, so a tapped event that spans several
                // days as separate consecutive events (not an explicit endDate) also reports its full
                // range in the sheet. Overlap-aware so it shows on every covered day, not only its start.
                events = mergeAdjacentEvents(events).filter { it.occursOn(date) }
            )
        }
    }

    val calendarOptions = remember(weekStartValue, headerVisible, showCalendarWeek) {
        CalendarOptions(
            weekStart = DayOfWeek(weekStartValue),
            headerVisible = headerVisible,
            calendarWeekVisible = showCalendarWeek,
            minDate = null,
            maxDate = null,
            openEndedWindowMonths = 5 * 12
        )
    }

    val calendarController = rememberCalendarController(calendarOptions)

    val baseStyle = defaultCalendarStyle()
    val calendarStyle = remember(baseStyle) { baseStyle.copy(textUnit = 12.sp) }

    val isDark = isSystemInDarkTheme()
    val topBarColor = remember(isDark) { if (isDark) Color(0xFF1B1B1F) else Color.White }
    val iconTint = remember(isDark) { if (isDark) Color.White else Color.Black }
    val containerColor = remember(isDark) { if (isDark) Color(0xFF1B1B1F) else Color.White }

    val onDaySelected: (CalendarDay) -> Unit = remember {
        {
            logInfo("Selected day: ${it.date}")
            logInfo("Selected events: ${it.events}")
            selectedDateForSheet = it.date.toString()
        }
    }

    val onMonthChange: (YearMonth) -> Unit = remember {
        { logInfo("Selected month: $it") }
    }

    val onWeekStartClick: () -> Unit = remember {
        { weekStartValue = (weekStartValue % 7) + 1 }
    }

    val onJumpToCurrentMonth: () -> Unit = remember(calendarController) {
        { calendarController.jumpToCurrentMonth() }
    }

    val onToggleCalendarWeek: () -> Unit = remember {
        { showCalendarWeek = !showCalendarWeek }
    }

    val onShuffleEvents: () -> Unit = remember(calendarEventsStore) {
        {
            calendarEventsStore.setEvents(
                shuffleEventsForCurrentYear(
                    templates = eventTemplates,
                    eventCount = 250
                )
            )
        }
    }

    val onShowCurrentWeek: () -> Unit = remember {
        { showCurrentWeekSheet = true }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_variant_compose),
                        color = iconTint
                    )
                },
                navigationIcon = {
                    IconButton(onClick = callback) {
                        Icon(
                            painter = painterResource(R.drawable.icon_arrow_left),
                            contentDescription = stringResource(R.string.action_back),
                            tint = iconTint
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onShowCurrentWeek) {
                        Icon(
                            painter = painterResource(R.drawable.icon_calendar_week_begin_outline),
                            contentDescription = stringResource(R.string.action_show_current_week),
                            tint = iconTint
                        )
                    }
                    IconButton(onClick = onWeekStartClick) {
                        Icon(
                            painter = painterResource(R.drawable.icon_calendar_start),
                            contentDescription = stringResource(R.string.action_change_week_start),
                            tint = iconTint
                        )
                    }
                    IconButton(onClick = onJumpToCurrentMonth) {
                        Icon(
                            painter = painterResource(R.drawable.icon_calendar_today),
                            contentDescription = stringResource(R.string.action_jump_to_current_month),
                            tint = iconTint
                        )
                    }
                    IconButton(onClick = onShuffleEvents) {
                        Icon(
                            painter = painterResource(R.drawable.icon_shuffle),
                            contentDescription = stringResource(R.string.action_shuffle_events),
                            tint = iconTint
                        )
                    }
                    IconButton(onClick = { viewMode = (viewMode + 1) % 4 }) {
                        val icon = when (viewMode) {
                            0 -> R.drawable.icon_calendar_today
                            1 -> R.drawable.icon_calendar_week_begin_outline
                            2 -> R.drawable.icon_calendar_start
                            else -> R.drawable.icon_calendar_today
                        }
                        Icon(
                            painter = painterResource(icon),
                            contentDescription = stringResource(R.string.action_switch_view),
                            tint = iconTint
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = topBarColor)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onToggleCalendarWeek,
                containerColor = Color(0xFFF0E3A8),
                contentColor = Color(0xFF895900)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.icon_calendar_week_begin_outline),
                    contentDescription = stringResource(R.string.action_toggle_calendar_week)
                )
            }
        },
        containerColor = containerColor
    ) { paddingValues ->
        val layoutDirection = LocalLayoutDirection.current
        // A small margin at both sides, so the grid never runs into the screen edge.
        val contentModifier = Modifier.padding(
            start = paddingValues.calculateStartPadding(layoutDirection) + 8.dp,
            end = paddingValues.calculateEndPadding(layoutDirection) + 8.dp,
            top = paddingValues.calculateTopPadding(),
            bottom = paddingValues.calculateBottomPadding() + 8.dp
        )

        if (viewMode == 0) {
            EventCalendarCompose(
                modifier = contentModifier,
                calendarStyle = calendarStyle,
                calendarOptions = calendarOptions,
                calendarController = calendarController,
                calendarEventsStore = calendarEventsStore,
                onDaySelected = onDaySelected,
                onMonthChange = onMonthChange
            )
        } else {
            val noOfDays = when (viewMode) {
                1 -> 7
                2 -> 3
                3 -> 1
                else -> 7
            }
            EventCalendarWeekTime(
                modifier = contentModifier,
                calendarStyle = calendarStyle,
                calendarOptions = calendarOptions.copy(noOfVisibleDays = noOfDays),
                calendarEventsStore = calendarEventsStore,
                onDaySelected = { date ->
                    selectedDateForSheet = date.toString()
                },
                onEventSelected = { event ->
                    logInfo("Clicked on event: ${event.name}")
                    selectedDateForSheet = event.date.toString()
                }
            )
        }

        if (showCurrentWeekSheet) {
            ModalBottomSheetWrapper(
                onDismiss = { showCurrentWeekSheet = false },
                containerColor = containerColor,
                weekStartValue = weekStartValue,
                calendarEventsStore = calendarEventsStore,
                calendarStyle = calendarStyle
            )
        }

        if (selectedDayForSheet != null) {
            val sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
            )
            ModalBottomSheet(
                onDismissRequest = { selectedDateForSheet = null },
                sheetState = sheetState,
                containerColor = containerColor
            ) {
                DayEventsSheetContent(
                    calendarDay = selectedDayForSheet,
                    calendarStyle = calendarStyle
                )
            }
        }
    }
}

@Composable
private fun ModalBottomSheetWrapper(
    onDismiss: () -> Unit,
    containerColor: Color,
    weekStartValue: Int,
    calendarEventsStore: CalendarEventsStore,
    calendarStyle: CalendarStyle
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = containerColor
    ) {
        CurrentWeekSheetContent(
            weekStartValue = weekStartValue,
            calendarEventsStore = calendarEventsStore,
            calendarStyle = calendarStyle
        )
    }
}

@Composable
private fun CurrentWeekSheetContent(
    weekStartValue: Int,
    calendarEventsStore: CalendarEventsStore,
    calendarStyle: CalendarStyle
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.event_calendar_current_week),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            color = calendarStyle.dayItemTextColor
        )

        Spacer(modifier = Modifier.height(16.dp))

        val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }
        val monthName = stringResource(today.month.toStringRes())
        val monthTitle = "$monthName ${today.year}"

        Text(
            text = monthTitle,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
            color = calendarStyle.dayItemTextColor
        )

        Spacer(modifier = Modifier.height(16.dp))

        val weekOptions = remember(weekStartValue) {
            CalendarOptions(
                weekStart = DayOfWeek(weekStartValue),
                headerVisible = false,
                calendarWeekVisible = true,
                openEndedWindowMonths = 1,
                isCurrentWeekOnly = true
            )
        }

        val weekController = rememberCalendarController(weekOptions)

        EventCalendarCompose(
            modifier = Modifier
                .wrapContentHeight()
                .padding(bottom = 8.dp, end = 8.dp),
            calendarStyle = calendarStyle,
            calendarOptions = weekOptions,
            calendarController = weekController,
            calendarEventsStore = calendarEventsStore,
            onDaySelected = { day ->
                logInfo("Selected week day: ${day.date}")
            },
            onMonthChange = {}
        )
    }
}

private fun shuffleEventsForCurrentYear(
    templates: List<Pair<String, Color>>,
    eventCount: Int = 250,
    seed: Long = System.currentTimeMillis()
): List<Event> {
    if (templates.isEmpty() || eventCount <= 0) return emptyList()

    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    val year = today.year
    val start = LocalDate(year, 1, 1)
    val rnd = Random(seed)

    // Check if it's a leap year
    val isLeap = (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
    val daysInYear = if (isLeap) 366 else 365

    return buildList {
        // Deterministic showcase anchored around "today" so an auto-merged multi-day bar is always
        // visible on open. Each of these is modeled as SEPARATE single-day, all-day events of the
        // same type on consecutive days; the calendar merges them into one continuous bar.
        addAll(
            consecutiveAllDayEvents(
                name = "Road Trip",
                color = Color(0xFF039BE5),
                startDate = today.minus(2, kotlinx.datetime.DateTimeUnit.DAY),
                days = 6 // spans across a week boundary
            )
        )
        addAll(
            consecutiveAllDayEvents(
                name = "Sprint Week",
                color = Color(0xFF3949AB),
                startDate = today.plus(9, kotlinx.datetime.DateTimeUnit.DAY),
                days = 3
            )
        )

        repeat(eventCount) {
            val (name, shape) = templates[rnd.nextInt(templates.size)]
            // Use daysInYear to generate a random date within the current year
            val date = start.plus(rnd.nextInt(daysInYear), kotlinx.datetime.DateTimeUnit.DAY)

            when (rnd.nextInt(5)) {
                // ~1/5: multi-day event modeled as a single event with an explicit end date.
                0 -> add(
                    Event(
                        date = date,
                        name = name,
                        shapeColor = shape,
                        textColor = Color.White,
                        endDate = date.plus(rnd.nextInt(1, 7), kotlinx.datetime.DateTimeUnit.DAY)
                    )
                )
                // ~1/5: multi-day event modeled as several SEPARATE single-day, all-day events of
                // the same type on consecutive days. These are auto-merged into one continuous bar.
                1 -> {
                    val span = rnd.nextInt(2, 6)
                    repeat(span) { offset ->
                        add(
                            Event(
                                date = date.plus(offset, kotlinx.datetime.DateTimeUnit.DAY),
                                name = name,
                                shapeColor = shape,
                                textColor = Color.White
                            )
                        )
                    }
                }
                // Remaining: single-day events, some with a time range.
                else -> {
                    val timeRange = if (rnd.nextBoolean()) {
                        val startHour = rnd.nextInt(8, 20)
                        val duration = rnd.nextInt(1, 4)
                        EventTimeRange(startHour, 0, startHour + duration, 0)
                    } else null

                    add(
                        Event(
                            date = date,
                            name = name,
                            shapeColor = shape,
                            textColor = Color.White,
                            timeRange = timeRange
                        )
                    )
                }
            }
        }
    }
}

/**
 * Builds [days] separate single-day, all-day [Event]s of the same type on consecutive days starting
 * at [startDate]. The calendar auto-merges them (see `CalendarOptions.mergeAdjacentEvents`) into one
 * continuous multi-day bar.
 */
private fun consecutiveAllDayEvents(
    name: String,
    color: Color,
    startDate: LocalDate,
    days: Int
): List<Event> = (0 until days).map { offset ->
    Event(
        date = startDate.plus(offset, kotlinx.datetime.DateTimeUnit.DAY),
        name = name,
        shapeColor = color,
        textColor = Color.White
    )
}

private val eventTemplates: List<Pair<String, Color>> = listOf(
    "Meeting" to Color(0xFFE07912),
    "Vacation" to Color(0xFF4BADEB),
    "Birthday Party" to Color(0xFFFF6F00),
    "Concert" to Color(0xFFD500F9),
    "Job Interview" to Color(0xFF7CB342),
    "Doctor's Appointment" to Color(0xFF29B6F6),
    "Gym Session" to Color(0xFFEF5350),
    "Networking Event" to Color(0xFFAB47BC),
    "Movie Night" to Color(0xFFFFEE58),
    "Dinner Date" to Color(0xFF26A69A),
    "Business Trip" to Color(0xFF8D6E63),
    "Charity Event" to Color(0xFFFF9800),
    "Book Club Meeting" to Color(0xFFB71C1C),
    "Coffee with Friends" to Color(0xFF9CCC65),
    "Music Festival" to Color(0xFF7E57C2),
    "Volunteering" to Color(0xFF78909C),
    "Sports Game" to Color(0xFFF44336),
    "Art Exhibition" to Color(0xFF9C27B0),
    "Language Exchange" to Color(0xFF4CAF50),
    "Hiking Trip" to Color(0xFFCDDC39),
    "Yoga Class" to Color(0xFF26C6DA),
    "Baking Workshop" to Color(0xFFFFAB00),
    "Science Fair" to Color(0xFF6A1B9A),
    "Board Game Night" to Color(0xFF607D8B),
    "Fashion Show" to Color(0xFFF57C00),
    "Political Rally" to Color(0xFF009688),
    "Writing Workshop" to Color(0xFFFF4081),
    "Tech Conference" to Color(0xFF1565C0),
    "Wine Tasting" to Color(0xFF8BC34A),
    "Cooking Class" to Color(0xFFF4511E),
    "Open Mic Night" to Color(0xFF673AB7),
    "Karaoke Night" to Color(0xFFFF5252),
    "Outdoor Concert" to Color(0xFF64DD17),
    "Flea Market" to Color(0xFF9E9E9E),
    "Art Museum Tour" to Color(0xFFFF1744),
    "Escape Room" to Color(0xFF00BCD4),
    "Photography Workshop" to Color(0xFFFFD600),
    "Ballet Performance" to Color(0xFF9FA8DA),
    "Fashion Design Course" to Color(0xFF4CAF4F),
    "Community Service" to Color(0xFFC2185B),
    "Trivia Night" to Color(0xFF2196F3),
    "Chess Tournament" to Color(0xFFAFB42B),
    "Stand-up Comedy Show" to Color(0xFF795548),
    "Book Signing" to Color(0xFFE91E63),
    "Potluck Party" to Color(0xFF689F38),
    "Art Auction" to Color(0xFFBA68C8),
    "Game Night" to Color(0xFF00897B),
    "Beer Tasting" to Color(0xFFFFD54F),
    "Stand-up Paddleboarding" to Color(0xFF0277BD),
    "Charity Run" to Color(0xFFF57F17),
    "Poetry Slam" to Color(0xFFF44336),
    "Board Game Cafe" to Color(0xFF8BC34A),
    "Movie Marathon" to Color(0xFFB71C1C),
    "Bike Tour" to Color(0xFF4DB6AC),
    "Wine and Paint Night" to Color(0xFF9C27B0),
    "Plant Swap" to Color(0xFF388E3C),
    "Beach Clean-up" to Color(0xFF009688),
    "Indoor Skydiving" to Color(0xFFFF6F00),
    "Ice Skating" to Color(0xFF0277BD),
    "Farmers Market" to Color(0xFFCDDC39),
    "Game of Thrones Marathon" to Color(0xFF6D4C41),
    "Soap Making Workshop" to Color(0xFF26A69A),
    "Beer and Cheese Pairing" to Color(0xFFFFAB00),
    "Group Painting Session" to Color(0xFFFFA000),
    "Food Truck Festival" to Color(0xFFF06292),
    "Ghost Tour" to Color(0xFF7E57C2),
    "Sushi Making Class" to Color(0xFF0091EA),
    "Aquarium Visit" to Color(0xFFB2FF59),
    "Murder Mystery Dinner" to Color(0xFFD500F9),
    "Vintage Clothing Market" to Color(0xFFF57C00),
    "Rock Climbing" to Color(0xFF6A1B9A),
    "DIY Woodworking Class" to Color(0xFF795548),
    "Meditation Retreat" to Color(0xFF0097A7),
    "Group Bike Ride" to Color(0xFFD32F2F),
    "Cooking Competition" to Color(0xFFFF5252),
    "Haunted House Visit" to Color(0xFFBA68C8),
    "Beach Volleyball" to Color(0xFFFFA000),
    "Gardening Workshop" to Color(0xFF4DB6AC),
    "Laser Tag" to Color(0xFF673AB7),
    "Bird Watching Tour" to Color(0xFFFF4081),
    "Movie in the Park" to Color(0xFF43A047),
    "Cider Tasting" to Color(0xFFEF5350),
    "Escape Game" to Color(0xFF29B6F6),
    "Cheese Making Class" to Color(0xFFFFC107),
)

@Preview(showBackground = true)
@Composable
fun EventCalendarComposePreview() {
    AppTheme {
        Screen(callback = {})
    }
}

@Preview(showBackground = true)
@Composable
fun CurrentWeekSheetPreview() {
    AppTheme {
        val store = rememberCalendarEventsStore(emptyList(), key = "preview")
        val style = defaultCalendarStyle()
        Box(modifier = Modifier.background(Color.White)) {
            CurrentWeekSheetContent(
                weekStartValue = DayOfWeek.MONDAY.isoDayNumber,
                calendarEventsStore = store,
                calendarStyle = style
            )
        }
    }
}

@Preview(
    showBackground = true,
    widthDp = 740,
    heightDp = 360
)
@Composable
fun EventCalendarComposePreviewLandscape() {
    AppTheme {
        Screen(callback = {})
    }
}
