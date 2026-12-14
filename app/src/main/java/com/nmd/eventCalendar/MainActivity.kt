package com.nmd.eventCalendar

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.lifecycle.LifecycleCoroutineScope
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.nmd.eventCalendar.MainActivity.RandomEventList.Companion.createRandomEventList
import com.nmd.eventCalendar.interfaces.EventCalendarDayClickListener
import com.nmd.eventCalendar.interfaces.EventCalendarScrollListener
import com.nmd.eventCalendar.model.Day
import com.nmd.eventCalendar.model.Event
import com.nmd.eventCalendarSample.databinding.ActivityMainBinding
import com.nmd.eventCalendarSample.databinding.BottomSheetBinding
import com.nmd.eventCalendarSample.databinding.BottomSheetSingleWeekBinding
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.activityMainMaterialToolbar)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            val insets =
                windowInsets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())

            applyWindowInsets(insets)

            ViewCompat.onApplyWindowInsets(view, windowInsets)
        }

        val insets = ViewCompat.getRootWindowInsets(binding.root)?.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        if (insets != null) {
            applyWindowInsets(insets)
        }

        initialize()
    }

    private fun applyWindowInsets(insets: Insets) = with(binding) {
        activityMainAppBarLayout.updatePadding(
            left = insets.left,
            top = insets.top,
            right = insets.right
        )

        activityMainFloatingActionButtonHolder.updatePadding(
            bottom = insets.bottom + com.nmd.eventCalendarSample.R.dimen.dp_8.getDimensInt(),
            right = insets.right + com.nmd.eventCalendarSample.R.dimen.dp_8.getDimensInt()
        )
    }

    companion object {
        private var randomEventList = ArrayList<Event>()
    }

    private fun Int.getDimensInt(): Int {
        return resources?.getDimensionPixelSize(this) ?: 0
    }

    private fun initialize() = with(binding) {
        activityMainProgressBar.isVisible = true
        eventCalendarView.isVisible = false

        val year = Calendar.getInstance().get(Calendar.YEAR)
        eventCalendarView.setMonthAndYear(
            startMonth = 1, startYear = year, endMonth = 12, endYear = year
        )

        activityMainCompose.setOnClickListener {
            startActivity(Intent(this@MainActivity, EventCalendarComposeActivity::class.java))
        }

        var current = eventCalendarView.weekStartDay
        activityMainWeekStartDayImageView.setOnClickListener {
            // Find the current index in the weekDays list
            val currentIndex = weekDays.indexOf(current)
            // Calculate the next day index cyclically
            val nextIndex = (currentIndex + 1) % weekDays.size
            // Update the current day
            current = weekDays[nextIndex]

            // Apply the new start day to the calendar view
            eventCalendarView.weekStartDay = current
        }

        activityMainCalendarImageView.setOnClickListener {
            eventCalendarView.scrollToCurrentMonth(
                smoothScroll = false,
                scrollToLastIfOutOfRange = true
            )
        }

        activityMainShuffleImageView.setOnClickListener {
            activityMainProgressBar.isVisible = true
            eventCalendarView.isVisible = false

            createRandomEventList(
                lifecycleCoroutineScope = lifecycleScope,
                numRandomEvents = 512
            ) {
                randomEventList = it
                eventCalendarView.events = it
                eventCalendarView.post {
                    activityMainProgressBar.isVisible = false
                    eventCalendarView.isVisible = true
                }
            }
        }

        eventCalendarView.addOnDayClickListener(object :
            EventCalendarDayClickListener {
            override fun onClick(day: Day) {
                val eventList =
                    eventCalendarView.events.filter { it.date == day.date }
                bottomSheet(day, eventList)
            }
        })
        eventCalendarView.addOnCalendarScrollListener(object :
            EventCalendarScrollListener {
            override fun onScrolled(month: Int, year: Int) {
                logInfo("Scrolled to: $month $year")
            }
        })

        if (randomEventList.isEmpty()) {
            createRandomEventList(
                lifecycleCoroutineScope = lifecycleScope,
                numRandomEvents = 512
            ) {
                randomEventList = it
                eventCalendarView.events = it
                eventCalendarView.post {
                    activityMainProgressBar.isVisible = false
                    eventCalendarView.isVisible = true
                }
            }
        } else {
            eventCalendarView.events = randomEventList
            eventCalendarView.post {
                activityMainProgressBar.isVisible = false
                eventCalendarView.isVisible = true
            }
        }

        eventCalendarView.post {
            activityMainFloatingActionButtonExpressiveToggle.setImageResource(
                if (eventCalendarView.expressiveUi) {
                    com.nmd.eventCalendarSample.R.drawable.icon_emoticon_cool_outline
                } else {
                    com.nmd.eventCalendarSample.R.drawable.icon_emoticon_happy_outline
                }
            )
        }

        activityMainFloatingActionButtonExpressiveToggle.setOnClickListener {
            activityMainFloatingActionButtonExpressiveToggle.setImageResource(
                if (eventCalendarView.expressiveUi) {
                    com.nmd.eventCalendarSample.R.drawable.icon_emoticon_happy_outline
                } else {
                    com.nmd.eventCalendarSample.R.drawable.icon_emoticon_cool_outline
                }
            )

            eventCalendarView.expressiveUi = !eventCalendarView.expressiveUi
        }

        activityMainFloatingActionButtonCalendarWeekToggle.setOnClickListener {
            eventCalendarView.calendarWeekVisible =
                !eventCalendarView.calendarWeekVisible
        }

        activityMainFloatingActionButtonSingleWeekView.setOnClickListener {
            bottomSheet2()
        }
    }

    @SuppressLint("SetTextI18n")
    // Not private: it is called from the listener objects above (avoids synthetic accessors).
    internal fun bottomSheet(day: Day, eventList: List<Event>) {
        val dialogBinding = BottomSheetBinding.inflate(LayoutInflater.from(this))
        with(dialogBinding) {
            val bottomSheetDialog = BottomSheetDialog(this@MainActivity)

            bottomSheetMaterialTextView.text = day.date + " (" + eventList.size + ")"
            bottomSheetNoEventsMaterialTextView.isVisible = eventList.isEmpty()

            bottomSheetRecyclerView.adapter = SheetEventsAdapter(ArrayList(eventList))

            bottomSheetDialog.setContentView(root)
            bottomSheetDialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
            bottomSheetDialog.behavior.skipCollapsed = true
            bottomSheetDialog.setCancelable(true)

            bottomSheetDialog.show()
        }
    }

    private fun bottomSheet2() {
        val dialogBinding = BottomSheetSingleWeekBinding.inflate(LayoutInflater.from(this))
        with(dialogBinding) {
            val bottomSheetDialog = BottomSheetDialog(this@MainActivity)

            singleWeekView.weekStartDay =
                binding.eventCalendarView.weekStartDay

            singleWeekView.expressiveUi =
                binding.eventCalendarView.expressiveUi

            singleWeekView.calendarWeekVisible =
                binding.eventCalendarView.calendarWeekVisible

            singleWeekView.events =
                binding.eventCalendarView.events

            singleWeekView.addOnDayClickListener(object :
                EventCalendarDayClickListener {
                override fun onClick(day: Day) {
                    bottomSheetDialog.dismiss()

                    val eventList =
                        binding.eventCalendarView.events.filter { it.date == day.date }
                    bottomSheet(day, eventList)
                }
            })

            bottomSheetDialog.setContentView(root)
            bottomSheetDialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
            bottomSheetDialog.behavior.skipCollapsed = true
            bottomSheetDialog.setCancelable(true)

            bottomSheetDialog.show()
        }
    }

    private val weekDays = listOf(
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY,
        Calendar.FRIDAY,
        Calendar.SATURDAY,
        Calendar.SUNDAY
    )

    data class RandomEventList(
        var name: String,
        val color: String,
    ) {
        companion object {
            private val list = arrayListOf(
                RandomEventList("Meeting", "#e07912"),
                RandomEventList("Vacation", "#4badeb"),
                RandomEventList("Birthday Party", "#ff6f00"),
                RandomEventList("Concert", "#d500f9"),
                RandomEventList("Job Interview", "#7cb342"),
                RandomEventList("Doctor's Appointment", "#29b6f6"),
                RandomEventList("Gym Session", "#ef5350"),
                RandomEventList("Networking Event", "#ab47bc"),
                RandomEventList("Movie Night", "#ffee58"),
                RandomEventList("Dinner Date", "#26a69a"),
                RandomEventList("Business Trip", "#8d6e63"),
                RandomEventList("Charity Event", "#ff9800"),
                RandomEventList("Book Club Meeting", "#b71c1c"),
                RandomEventList("Coffee with Friends", "#9ccc65"),
                RandomEventList("Music Festival", "#7e57c2"),
                RandomEventList("Volunteering", "#78909c"),
                RandomEventList("Sports Game", "#f44336"),
                RandomEventList("Art Exhibition", "#9c27b0"),
                RandomEventList("Language Exchange", "#4caf50"),
                RandomEventList("Hiking Trip", "#cddc39"),
                RandomEventList("Yoga Class", "#26c6da"),
                RandomEventList("Baking Workshop", "#ffab00"),
                RandomEventList("Science Fair", "#6a1b9a"),
                RandomEventList("Board Game Night", "#607d8b"),
                RandomEventList("Fashion Show", "#f57c00"),
                RandomEventList("Political Rally", "#009688"),
                RandomEventList("Writing Workshop", "#ff4081"),
                RandomEventList("Tech Conference", "#1565c0"),
                RandomEventList("Wine Tasting", "#8bc34a"),
                RandomEventList("Cooking Class", "#f4511e"),
                RandomEventList("Open Mic Night", "#673ab7"),
                RandomEventList("Karaoke Night", "#ff5252"),
                RandomEventList("Outdoor Concert", "#64dd17"),
                RandomEventList("Flea Market", "#9e9e9e"),
                RandomEventList("Art Museum Tour", "#ff1744"),
                RandomEventList("Escape Room", "#00bcd4"),
                RandomEventList("Photography Workshop", "#ffd600"),
                RandomEventList("Ballet Performance", "#9fa8da"),
                RandomEventList("Fashion Design Course", "#4caf4f"),
                RandomEventList("Community Service", "#c2185b"),
                RandomEventList("Trivia Night", "#2196f3"),
                RandomEventList("Chess Tournament", "#afb42b"),
                RandomEventList("Stand-up Comedy Show", "#795548"),
                RandomEventList("Book Signing", "#e91e63"),
                RandomEventList("Potluck Party", "#689f38"),
                RandomEventList("Art Auction", "#ba68c8"),
                RandomEventList("Game Night", "#00897b"),
                RandomEventList("Beer Tasting", "#ffd54f"),
                RandomEventList("Stand-up Paddleboarding", "#0277bd"),
                RandomEventList("Charity Run", "#f57f17"),
                RandomEventList("Poetry Slam", "#f44336"),
                RandomEventList("Board Game Cafe", "#8bc34a"),
                RandomEventList("Movie Marathon", "#b71c1c"),
                RandomEventList("Bike Tour", "#4db6ac"),
                RandomEventList("Wine and Paint Night", "#9c27b0"),
                RandomEventList("Plant Swap", "#388e3c"),
                RandomEventList("Beach Clean-up", "#009688"),
                RandomEventList("Indoor Skydiving", "#ff6f00"),
                RandomEventList("Ice Skating", "#0277bd"),
                RandomEventList("Farmers Market", "#cddc39"),
                RandomEventList("Game of Thrones Marathon", "#6d4c41"),
                RandomEventList("Soap Making Workshop", "#26a69a"),
                RandomEventList("Beer and Cheese Pairing", "#ffab00"),
                RandomEventList("Group Painting Session", "#ffa000"),
                RandomEventList("Food Truck Festival", "#f06292"),
                RandomEventList("Ghost Tour", "#7e57c2"),
                RandomEventList("Sushi Making Class", "#0091ea"),
                RandomEventList("Aquarium Visit", "#b2ff59"),
                RandomEventList("Murder Mystery Dinner", "#d500f9"),
                RandomEventList("Vintage Clothing Market", "#f57c00"),
                RandomEventList("Rock Climbing", "#6a1b9a"),
                RandomEventList("DIY Woodworking Class", "#795548"),
                RandomEventList("Meditation Retreat", "#0097a7"),
                RandomEventList("Group Bike Ride", "#d32f2f"),
                RandomEventList("Cooking Competition", "#ff5252"),
                RandomEventList("Haunted House Visit", "#ba68c8"),
                RandomEventList("Beach Volleyball", "#ffa000"),
                RandomEventList("Gardening Workshop", "#4db6ac"),
                RandomEventList("Laser Tag", "#673ab7"),
                RandomEventList("Bird Watching Tour", "#ff4081"),
                RandomEventList("Movie in the Park", "#43a047"),
                RandomEventList("Cider Tasting", "#ef5350"),
                RandomEventList("Escape Game", "#29b6f6"),
                RandomEventList("Cheese Making Class", "#ffc107")
            )

            fun createRandomEventList(
                lifecycleCoroutineScope: LifecycleCoroutineScope,
                ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
                numRandomEvents: Int,
                callback: (ArrayList<Event>) -> Unit
            ) {
                val eventList = arrayListOf<Event>()
                lifecycleCoroutineScope.launch {
                    withContext(ioDispatcher) {
                        val currentDate = Calendar.getInstance()
                        val currentYear = currentDate.get(Calendar.YEAR)

                        val eventsPerMonth = numRandomEvents / 12

                        for (month in 1..12) {
                            val calendar =
                                Calendar.getInstance().apply { set(currentYear, month - 1, 1) }
                            val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)

                            repeat(eventsPerMonth) {
                                val randomEvent = list.random()
                                val randomDay = (1..daysInMonth).random()
                                val dateStr = String.format(
                                    Locale.GERMAN,
                                    "%02d.%02d.%04d",
                                    randomDay,
                                    month,
                                    currentYear
                                )
                                eventList.add(Event(dateStr, randomEvent.name, randomEvent.color))
                            }
                        }
                        eventList.shuffle()
                    }

                    callback.invoke(eventList)
                }
            }

        }
    }

}

// The layouts type both calendar views as FrameLayout (tools:viewBindingType), so the generated
// view bindings do not reference the deprecated :xml views the sample still demonstrates.
@Suppress("DEPRECATION")
private val ActivityMainBinding.eventCalendarView: EventCalendarView
    get() = activityMainEventCalendarView as EventCalendarView

@Suppress("DEPRECATION")
private val BottomSheetSingleWeekBinding.singleWeekView: EventCalendarSingleWeekView
    get() = bottomSheetEventCalendarSingleWeekView as EventCalendarSingleWeekView
