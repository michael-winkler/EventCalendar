package com.nmd.eventCalendar

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Typeface
import android.graphics.drawable.RippleDrawable
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.MotionEvent
import android.widget.FrameLayout
import androidx.annotation.RestrictTo
import androidx.appcompat.widget.LinearLayoutCompat
import androidx.core.content.ContextCompat
import androidx.core.content.withStyledAttributes
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textview.MaterialTextView
import com.nmd.eventCalendar.adapter.EventsAdapter
import com.nmd.eventCalendar.databinding.EcvEventCalendarSingleWeekViewBinding
import com.nmd.eventCalendar.databinding.EcvTextviewCircleBinding
import com.nmd.eventCalendar.interfaces.EventCalendarDayClickListener
import com.nmd.eventCalendar.model.Event
import com.nmd.eventCalendar.utils.Utils.Companion.dayEvents
import com.nmd.eventCalendar.utils.Utils.Companion.expressiveCwHelper
import com.nmd.eventCalendar.utils.Utils.Companion.getCurrentMonth
import com.nmd.eventCalendar.utils.Utils.Companion.getCurrentWeekNumber
import com.nmd.eventCalendar.utils.Utils.Companion.getCurrentYear
import com.nmd.eventCalendar.utils.Utils.Companion.getDayName
import com.nmd.eventCalendar.utils.Utils.Companion.getDaysForCurrentWeek
import com.nmd.eventCalendar.utils.Utils.Companion.getDimensInt
import com.nmd.eventCalendar.utils.Utils.Companion.getMonthName
import com.nmd.eventCalendar.utils.Utils.Companion.getTextTypeface
import com.nmd.eventCalendar.utils.Utils.Companion.orEmptyArrayList
import com.nmd.eventCalendar.utils.Utils.Companion.setItemTint
import java.util.Calendar

/**
 * Provides a [EventCalendarSingleWeekView].
 *
 * This view provides a single-week calendar view for the Android View System (XML).
 * It is a lightweight version of the [EventCalendarView], optimized for compact layouts
 * while retaining most styling and event capabilities.
 *
 * ## Compatibility
 * - **Min SDK:** Supports Android API 23 and above.
 * - **Localization:** Fully localized via Android resources (EN, DE, CS, PL).
 *
 * You can create a new [EventCalendarSingleWeekView] inside your XML-Layout like this:
 * ```xml
 * <com.nmd.eventCalendar.EventCalendarSingleWeekView
 *     android:id="@+id/eventCalendarSingleWeekView"
 *     android:layout_width="match_parent"
 *     android:layout_height="wrap_content"
 *     app:ecv_calendar_week_visible="true"
 *     app:ecv_expressive_ui="true"
 *     app:ecv_header_visible="false"
 *     app:ecv_week_start_day="monday" />
 * ```
 */
@Deprecated(
    "The XML/View module is deprecated and no longer developed. Migrate to the Jetpack Compose " +
        "module (com.github.michael-winkler.EventCalendar:compose)."
)
class EventCalendarSingleWeekView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : FrameLayout(context, attrs) {
    private val binding =
        EcvEventCalendarSingleWeekViewBinding.inflate(LayoutInflater.from(context))

    private var clickListener: EventCalendarDayClickListener? = null
    private var eventArrayList: ArrayList<Event> = ArrayList()

    // For XML layout
    internal var headerVisible = true
    private var isCalendarWeekVisible = false

    // Current day
    internal var currentWeekdayTextColor =
        ContextCompat.getColor(getContext(), R.color.ecv_item_day_name_color)
    internal var currentDayBackgroundTintColor =
        ContextCompat.getColor(getContext(), R.color.ecv_black)
    internal var currentDayTextColor = ContextCompat.getColor(getContext(), R.color.ecv_white)

    // Count background
    internal var countBackgroundTintColor =
        ContextCompat.getColor(getContext(), R.color.ecv_black)
    internal var countBackgroundTextColor = ContextCompat.getColor(getContext(), R.color.ecv_white)
    internal var countVisible = true

    // Event item
    internal var eventItemAutomaticTextColor = true
    internal var eventItemTextColor = ContextCompat.getColor(getContext(), R.color.ecv_white)
    internal var eventItemDarkTextColor =
        ContextCompat.getColor(getContext(), R.color.ecv_black)

    // Expressive UI
    internal var isExpressiveUi = false
    internal var expressiveCwBackgroundTintColor =
        ContextCompat.getColor(getContext(), R.color.ecv_expressive_cw_background_color)
    internal var expressiveDayBackgroundTintColor =
        ContextCompat.getColor(getContext(), R.color.ecv_expressive_day_background_color)

    private val noDividers = LinearLayoutCompat.SHOW_DIVIDER_NONE
    private val beginDivider = LinearLayoutCompat.SHOW_DIVIDER_BEGINNING
    private val allDividers =
        LinearLayoutCompat.SHOW_DIVIDER_BEGINNING or LinearLayoutCompat.SHOW_DIVIDER_MIDDLE or LinearLayoutCompat.SHOW_DIVIDER_END

    // Week start day
    internal var weekStartDayValue: Int = Calendar.MONDAY

    init {
        getContext().withStyledAttributes(attrs, R.styleable.EventCalendarSingleWeekView) {
            headerVisible =
                getBoolean(
                    R.styleable.EventCalendarSingleWeekView_ecv_header_visible,
                    headerVisible
                )
            isCalendarWeekVisible = getBoolean(
                R.styleable.EventCalendarSingleWeekView_ecv_calendar_week_visible,
                isCalendarWeekVisible
            )
            currentWeekdayTextColor = getColor(
                (R.styleable.EventCalendarSingleWeekView_ecv_current_weekday_text_color),
                currentWeekdayTextColor
            )
            currentDayBackgroundTintColor = getColor(
                (R.styleable.EventCalendarSingleWeekView_ecv_current_day_background_tint_color),
                currentDayBackgroundTintColor
            )
            currentDayTextColor = getColor(
                (R.styleable.EventCalendarSingleWeekView_ecv_current_day_text_color),
                currentDayTextColor
            )
            countBackgroundTintColor = getColor(
                (R.styleable.EventCalendarSingleWeekView_ecv_count_background_tint_color),
                countBackgroundTintColor
            )
            countBackgroundTextColor = getColor(
                (R.styleable.EventCalendarView_ecv_count_background_text_color),
                countBackgroundTextColor
            )
            countVisible =
                getBoolean(R.styleable.EventCalendarSingleWeekView_ecv_count_visible, countVisible)
            eventItemAutomaticTextColor = getBoolean(
                R.styleable.EventCalendarSingleWeekView_ecv_event_item_automatic_text_color,
                eventItemAutomaticTextColor
            )
            eventItemTextColor = getColor(
                (R.styleable.EventCalendarSingleWeekView_ecv_event_item_text_color),
                eventItemTextColor
            )
            eventItemDarkTextColor = getColor(
                (R.styleable.EventCalendarSingleWeekView_ecv_event_item_dark_text_color),
                eventItemDarkTextColor
            )
            isExpressiveUi =
                getBoolean(
                    R.styleable.EventCalendarSingleWeekView_ecv_expressive_ui,
                    isExpressiveUi
                )
            expressiveCwBackgroundTintColor = getColor(
                (R.styleable.EventCalendarSingleWeekView_ecv_expressive_cw_background_tint_color),
                expressiveCwBackgroundTintColor
            )
            expressiveDayBackgroundTintColor = getColor(
                (R.styleable.EventCalendarSingleWeekView_ecv_expressive_day_background_tint_color),
                expressiveDayBackgroundTintColor
            )
            weekStartDayValue = getInt(
                R.styleable.EventCalendarSingleWeekView_ecv_week_start_day,
                Calendar.MONDAY
            )
        }

        addView(binding.root)

        // We want an initial calendar week ui. That is the reason why we update the layout.
        // Without the call we see an empty view.
        post {
            monthYearText()
            expressiveUi()
            headerVisible()

            updateWeekNumberView()
            updateCalendarWeekUiForExpressive()
            updateCalendarWeekVisibility()

            updateLayout(shouldStyleCurrentDayHeader = true)
        }

    }

    /**
     * Set a [EventCalendarDayClickListener] to the [EventCalendarSingleWeekView].
     * You can also insert null to remove the listener.
     * @param eventCalendarDayClickListener [EventCalendarDayClickListener]?
     */
    fun addOnDayClickListener(eventCalendarDayClickListener: EventCalendarDayClickListener?) {
        clickListener = eventCalendarDayClickListener
    }

    /**
     * Set events to the [EventCalendarSingleWeekView].
     * The [Event] model looks like this:
     * ```
     * @Parcelize
     * data class Event(
     *     val date: String,
     *     val name: String,
     *     val backgroundHexColor: String,
     *     val data: @RawValue Any? = null,
     * ) : Parcelable
     * ```
     *
     * You can also associate a custom payload with your event:
     * ```
     * val data: @RawValue Any? = null,
     * ```
     * Ensure your custom model implements [android.os.Parcelable] if you want to preserve state.
     *
     * If you do not want to use a custom model, you can also use [String], [Int], or any other
     * type as data.
     *
     * If there are more events on a single day than can be displayed, the last fully visible item
     * will be replaced by a count indicator (e.g., "+2"). This behavior can be disabled in XML:
     * ```xml
     * <com.nmd.eventCalendar.EventCalendarSingleWeekView app:ecv_count_visible="false" />
     * ```
     *
     * The text color for events is automatically adjusted (light or dark) based on the
     * "backgroundHexColor" to ensure readability. This can be disabled in XML:
     * ```xml
     * <com.nmd.eventCalendar.EventCalendarSingleWeekView app:ecv_event_item_automatic_text_color="false" />
     * ```
     *
     * If disabled, you can set a fixed text color:
     * ```xml
     * <com.nmd.eventCalendar.EventCalendarSingleWeekView app:ecv_event_item_text_color="@android:color/white" />
     * ```
     *
     * @return The current list of events.
     */
    var events: ArrayList<Event>
        get() {
            return eventArrayList
        }
        set(events) {
            eventArrayList = events
            updateLayout(shouldStyleCurrentDayHeader = false)
        }

    /**
     * Set this to true if you want to display the calendar week on each week row.
     *
     * You can also set this value inside your XML layout:
     * ```
     * app:ecv_calendar_week_visible="true"
     * ```
     * Default is "false"
     */
    var calendarWeekVisible: Boolean
        get() = isCalendarWeekVisible
        set(value) {
            isCalendarWeekVisible = value
            updateWeekNumberView()
            updateCalendarWeekVisibility()
            updateLayout(shouldStyleCurrentDayHeader = false)
        }

    /**
     * Indicates whether to display the expressive UI.
     *
     * Set this property to `true` to display the expressive UI. By default, this is `false`.
     *
     * Example usage in XML:
     * ```
     * app:ecv_expressive_ui="true"
     * ```
     */
    var expressiveUi: Boolean
        get() = isExpressiveUi
        set(value) {
            isExpressiveUi = value
            updateCalendarWeekUiForExpressive()
            expressiveUi()
            updateLayout(shouldStyleCurrentDayHeader = false)
        }

    /**
     * Sets the first day of the week for the calendar.
     *
     * You can choose the start day of the week, e.g., `Calendar.MONDAY` or `Calendar.SUNDAY`.
     * By default, the week starts on Monday (`Calendar.MONDAY`).
     *
     * Changing this value will update the calendar layout immediately.
     *
     * Example usage in XML:
     * ```
     * app:ecv_week_start_day="monday"
     * ```
     *
     * Example usage in code:
     * ```
     * eventCalendarSingleWeekView.weekStartDay = java.util.Calendar.SUNDAY
     * ```
     */
    var weekStartDay: Int
        get() = weekStartDayValue
        set(value) {
            weekStartDayValue = value
            updateWeekNumberView()
            updateCalendarWeekVisibility()
            updateLayout(shouldStyleCurrentDayHeader = true)
        }

    /**
     * Internal method.
     */
    @RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
    private fun updateLayout(shouldStyleCurrentDayHeader: Boolean) {
        renderWeekView(shouldStyleCurrentDayHeader = shouldStyleCurrentDayHeader)
    }

    /**
     * Internal method.
     */
    @RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
    private fun monthYearText() = with(binding) {
        val monthYearText = "${getCurrentMonth().getMonthName(context)} ${getCurrentYear()}"
        eventCalendarSingleWeekViewMonthYearTextView1.text = monthYearText
    }

    /**
     * Internal method.
     */
    @RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
    private fun headerVisible() = with(binding) {
        eventCalendarSingleWeekViewMonthYearHeader.isVisible = headerVisible
    }

    /**
     * Internal method.
     */
    @RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
    private fun updateCalendarWeekVisibility() = with(binding) {
        eventCalendarSingleWeekViewHeaderCw.isVisible = isCalendarWeekVisible
        eventCalendarSingleWeekViewCalendarWeek.root.isVisible = isCalendarWeekVisible
    }

    /**
     * Internal method.
     */
    @RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
    private fun expressiveUi() = with(binding) {
        if (expressiveUi) {
            eventCalendarViewLinearLayoutCompat.showDividers = noDividers
            eventCalendarSingleWeekViewRowsLinearLayoutCompat.showDividers = noDividers
        } else {
            eventCalendarViewLinearLayoutCompat.showDividers = allDividers
            eventCalendarSingleWeekViewRowsLinearLayoutCompat.showDividers = allDividers
        }
    }

    /**
     * Internal method.
     */
    @RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
    private fun renderWeekView(shouldStyleCurrentDayHeader: Boolean) = with(binding) {
        val headerViews = listOf(
            eventCalendarSingleWeekViewHeaderDay1,
            eventCalendarSingleWeekViewHeaderDay2,
            eventCalendarSingleWeekViewHeaderDay3,
            eventCalendarSingleWeekViewHeaderDay4,
            eventCalendarSingleWeekViewHeaderDay5,
            eventCalendarSingleWeekViewHeaderDay6,
            eventCalendarSingleWeekViewHeaderDay7
        )
        headerViews.forEachIndexed { index, textView ->
            textView.text = root.context.getDayName(
                day = index + 1,
                weekStartDay = weekStartDayValue
            )
        }

        styleTextViews()
        if (shouldStyleCurrentDayHeader) {
            styleHeaderCurrentWeekDay()
        }
        styleCalendarWeekUi()
    }

    /**
     * Internal method.
     */
    @RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
    private fun getWeeklyDayBindings(): ArrayList<EcvTextviewCircleBinding> = with(binding) {
        return arrayListOf(
            eventCalendarSingleWeekViewDay1,
            eventCalendarSingleWeekViewDay2,
            eventCalendarSingleWeekViewDay3,
            eventCalendarSingleWeekViewDay4,
            eventCalendarSingleWeekViewDay5,
            eventCalendarSingleWeekViewDay6,
            eventCalendarSingleWeekViewDay7
        )
    }

    /**
     * Internal method.
     */
    @RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
    private fun styleTextViews() {
        val currentWeekDays = getDaysForCurrentWeek(weekStartDay = weekStartDayValue)
        val eventsList = ArrayList(eventArrayList.filter { event ->
            currentWeekDays.any { it.date == event.date }
        })

        val ecvTextviewCircleBindings = getWeeklyDayBindings()
        for (index in currentWeekDays.indices) {
            val day = currentWeekDays[index]
            val dayItemLayout = ecvTextviewCircleBindings[index]

            with(dayItemLayout.eventCalendarViewDayLinearLayoutCompat) {
                setOnClickListener {
                    clickListener?.onClick(day)
                }

                background = if (expressiveUi) {
                    val ripple = ContextCompat.getDrawable(
                        context, when (index) {
                            0 -> {
                                // First day
                                R.drawable.ecv_ripple_expressive_single_left
                            }

                            6 -> {
                                // Last day
                                R.drawable.ecv_ripple_expressive_single_right
                            }

                            else -> {
                                // Default rounded
                                R.drawable.ecv_ripple_expressive_default
                            }
                        }
                    ) as RippleDrawable
                    ripple.setItemTint(
                        expressiveDayBackgroundTintColor
                    )
                    ripple
                } else {
                    ContextCompat.getDrawable(
                        context,
                        R.drawable.ecv_ripple_default
                    )
                }

                showDividers = if (expressiveUi) {
                    noDividers
                } else {
                    beginDivider
                }
            }

            with(dayItemLayout.eventCalendarViewDayRecyclerView) {
                val eventList = day.dayEvents(eventsList.orEmptyArrayList())

                suppressLayout(true)
                addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {
                    override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
                        return true
                    }
                })
                setItemViewCacheSize(100)
                setHasFixedSize(true)
                isSaveEnabled = false
                itemAnimator = null

                if (eventList.isNotEmpty() && countVisible) {
                    addItemDecoration(
                        LastPossibleVisibleItemForUserDecoration(
                            eventList
                        )
                    )
                }

                adapter = EventsAdapter(
                    list = eventList,
                    eventItemAutomaticTextColor = eventItemAutomaticTextColor,
                    eventItemTextColor = eventItemTextColor,
                    eventItemDarkTextColor = eventItemDarkTextColor
                )
            }

            with(dayItemLayout.eventCalendarViewDayTextView) {
                text = day.value

                if (day.isCurrentDay) {
                    setTextColor(currentDayTextColor)

                    background = ContextCompat.getDrawable(
                        context,
                        if (expressiveUi) R.drawable.ecv_expressive_circle else R.drawable.ecv_circle
                    )

                    ViewCompat.setBackgroundTintList(
                        this, ColorStateList.valueOf(currentDayBackgroundTintColor)
                    )
                }

                updateLayoutParams {
                    height = if (expressiveUi) {
                        LayoutParams.WRAP_CONTENT
                    } else {
                        R.dimen.dp_current_day_height.getDimensInt(context.resources)
                    }
                }

                setTypeface(typeface, day.getTextTypeface())
            }
        }
    }

    /**
     * Internal method.
     */
    @RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
    private fun styleCalendarWeekUi() = with(binding) {
        if (isCalendarWeekVisible) {
            expressiveUi.expressiveCwHelper(
                frameLayout = eventCalendarSingleWeekViewCalendarWeek.eventCalendarSingleWeekViewExpressiveFrameLayout,
                index = -1,
                cwBackgroundTintColor = expressiveCwBackgroundTintColor
            )
        }
    }

    /**
     * Internal method.
     */
    @RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
    private fun updateWeekNumberView() = with(binding) {
        if (isCalendarWeekVisible) {
            eventCalendarSingleWeekViewCalendarWeek.eventCalendarSingleWeekViewTextView.text =
                "${getCurrentWeekNumber()}"
        }
    }

    /**
     * Internal method.
     */
    @RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
    private fun updateCalendarWeekUiForExpressive() = with(binding) {
        eventCalendarSingleWeekViewCalendarWeek.root.showDividers = if (expressiveUi) {
            noDividers
        } else {
            beginDivider
        }
    }

    /**
     * Internal method.
     */
    @RestrictTo(RestrictTo.Scope.LIBRARY_GROUP)
    private fun styleHeaderCurrentWeekDay() = with(binding) {
        val today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val headerIndex = (today - weekStartDayValue + 7) % 7

        val headerViews = listOf(
            eventCalendarSingleWeekViewHeaderDay1,
            eventCalendarSingleWeekViewHeaderDay2,
            eventCalendarSingleWeekViewHeaderDay3,
            eventCalendarSingleWeekViewHeaderDay4,
            eventCalendarSingleWeekViewHeaderDay5,
            eventCalendarSingleWeekViewHeaderDay6,
            eventCalendarSingleWeekViewHeaderDay7
        )

        headerViews.getOrNull(headerIndex)?.let { currentDayView ->
            currentDayView.setTypeface(currentDayView.typeface, Typeface.BOLD)
            currentDayView.setTextColor(currentWeekdayTextColor)
        }
    }

    inner class LastPossibleVisibleItemForUserDecoration(private val eventList: ArrayList<Event>) :
        RecyclerView.ItemDecoration() {
        @SuppressLint("SetTextI18n")
        override fun onDraw(c: Canvas, parent: RecyclerView, state: RecyclerView.State) {
            super.onDraw(c, parent, state)
            if (eventList.isEmpty()) return

            val layoutManager = parent.layoutManager as? LinearLayoutManager ?: return
            val lastCompleteVisiblePosition = layoutManager.findLastCompletelyVisibleItemPosition()

            if (lastCompleteVisiblePosition == RecyclerView.NO_POSITION || lastCompleteVisiblePosition == eventList.lastIndex) return

            val count = eventList.size - lastCompleteVisiblePosition - 1
            if (count > 0) {
                val materialTextView =
                    parent.findViewHolderForAdapterPosition(lastCompleteVisiblePosition)?.itemView as? MaterialTextView
                materialTextView?.let { textView ->
                    textView.text = "+${count.plus(1)}"
                    textView.setTextColor(countBackgroundTextColor)
                    textView.setTypeface(textView.typeface, Typeface.BOLD)

                    ViewCompat.setBackgroundTintList(
                        textView, ColorStateList.valueOf(countBackgroundTintColor)
                    )
                }
            }

            for (i in lastCompleteVisiblePosition + 1..eventList.lastIndex) {
                val view = parent.findViewHolderForAdapterPosition(i)?.itemView ?: continue
                view.isVisible = false
            }
        }
    }

}