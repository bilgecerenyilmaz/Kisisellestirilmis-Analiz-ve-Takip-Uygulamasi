package com.example.tasarimcalismasimobil

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu

import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import com.github.mikephil.charting.utils.ColorTemplate

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.google.firebase.database.FirebaseDatabase

import java.text.SimpleDateFormat
import java.util.*
import kotlin.collections.ArrayList


class GelisimActivity : AppCompatActivity() {
    private lateinit var profileImage: ImageView
    private val auth = FirebaseAuth.getInstance()
    private val userId: String? by lazy { auth.currentUser?.uid }
    private lateinit var dateTextView: TextView
    private lateinit var timeTextView: TextView
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var textViewIndividualEventDetail: TextView

    private lateinit var textViewSelectedDateGelisim: TextView
    private lateinit var buttonShowEventDatesDialog: Button

    private lateinit var pieChartAverageProgress: PieChart
    private lateinit var textViewNoAverageChartData: TextView
    private lateinit var barChartIndividualProgress: BarChart
    private lateinit var textViewNoIndividualChartData: TextView

    private var seciliTakvimGunu: Calendar? = null
    private var userEventsRef: DatabaseReference? = null
    private val calendarDatesWithEvents = mutableSetOf<Calendar>()
    private lateinit var database: FirebaseDatabase
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_gelisim)
        database = FirebaseDatabase.getInstance()
        if (userId == null) {
            Toast.makeText(this, "Kullanıcı girişi yapılmamış.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        userEventsRef = FirebaseDatabase.getInstance().getReference("etkinlikler").child(userId!!)

        dateTextView = findViewById(R.id.date_text)
        timeTextView = findViewById(R.id.time_text)
        profileImage = findViewById(R.id.profile_image)

        textViewSelectedDateGelisim = findViewById(R.id.textViewSelectedDateGelisim)
        buttonShowEventDatesDialog = findViewById(R.id.buttonShowEventDatesDialog)
        buttonShowEventDatesDialog.isEnabled = false

        pieChartAverageProgress = findViewById(R.id.pieChartAverageProgress)
        textViewNoAverageChartData = findViewById(R.id.textViewNoDataAverageProgress)
        barChartIndividualProgress = findViewById(R.id.barChartIndividualProgress)
        textViewNoIndividualChartData = findViewById(R.id.textViewNoDataIndividualEvents)
        textViewIndividualEventDetail = findViewById(R.id.textViewIndividualEventDetail)
        textViewIndividualEventDetail.visibility = View.GONE

        setupPieChart(pieChartAverageProgress, "Günlük Ortalama")
        setupBarChart(barChartIndividualProgress)

        buttonShowEventDatesDialog.setOnClickListener {
            showEventDatesDialog()
        }

        profileImage.setOnClickListener {
            val popupMenu = PopupMenu(this, it, Gravity.END)
            popupMenu.menuInflater.inflate(R.menu.profile_menu, popupMenu.menu)
            popupMenu.setOnMenuItemClickListener { menuItem ->
                when (menuItem.itemId) {
                    R.id.profile_settings -> {
                        ProfilAyari.showProfilDuzenleDialog(this, auth, database)
                        true
                    }
                    R.id.logout -> {
                        cikisYap()
                        true
                    }
                    else -> false
                }
            }
            popupMenu.show()
        }
        updateDateTime()

        val button1 = findViewById<Button>(R.id.button1)
        val button2 = findViewById<Button>(R.id.button2)
        val button3 = findViewById<Button>(R.id.button3)
        val button4 = findViewById<Button>(R.id.button4)
        button1.setOnClickListener { startActivity(Intent(this, RuhHaliActivity::class.java)) }
        button2.setOnClickListener { startActivity(Intent(this, TakvimActivity::class.java)) }
        button3.setOnClickListener { startActivity(Intent(this, RuyaActivity::class.java)) }
        button4.setOnClickListener { startActivity(Intent(this, EtkinliklerActivity::class.java)) }

        fetchAllEventDatesAndSetupSelector()
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    private fun updateSelectedDateTextViewDisplay() {
        seciliTakvimGunu?.let {
            val sdfDisplay = SimpleDateFormat("dd MMMM yyyy, EEEE", Locale("tr", "TR"))
            val formattedDate = sdfDisplay.format(it.time)
            if (::textViewSelectedDateGelisim.isInitialized) {
                textViewSelectedDateGelisim.text = formattedDate
            }
        } ?: run {
            if (::textViewSelectedDateGelisim.isInitialized) {
                textViewSelectedDateGelisim.text = "Tarih Seçiniz"
            }
        }
    }

    private fun setupPieChart(chart: PieChart, defaultCenterText: String) {
        chart.apply {
            setUsePercentValues(false)
            description.isEnabled = false
            setExtraOffsets(5f, 10f, 5f, 5f)
            dragDecelerationFrictionCoef = 0.95f
            isDrawHoleEnabled = true
            setHoleColor(Color.WHITE)
            setTransparentCircleColor(Color.WHITE)
            setTransparentCircleAlpha(110)
            holeRadius = 50f
            transparentCircleRadius = 55f
            setDrawCenterText(true)
            this.centerText = defaultCenterText
            rotationAngle = 0f
            isRotationEnabled = true
            isHighlightPerTapEnabled = true
            legend.isEnabled = true
            legend.formSize = 10f
            legend.textSize = 10f
            legend.verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
            legend.horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            legend.orientation = Legend.LegendOrientation.HORIZONTAL
            legend.setDrawInside(false)
            setDrawEntryLabels(true)
            setEntryLabelTextSize(10f)
            setEntryLabelColor(Color.BLACK)
        }
    }
    private fun setupBarChart(chart: BarChart) {
        chart.apply {
            description.isEnabled = false
            setDrawGridBackground(false)
            setDrawBarShadow(false)
            setDoubleTapToZoomEnabled(false)
            setPinchZoom(false)
            setScaleEnabled(false)
            setDragEnabled(true)

            setVisibleXRangeMaximum(6f)

            val xAxis = chart.xAxis
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.granularity = 1f
            xAxis.isGranularityEnabled = true
            xAxis.setDrawGridLines(false)
            xAxis.setDrawAxisLine(true)
            xAxis.textColor = Color.BLACK
            xAxis.textSize = 10f

            val axisLeft = chart.axisLeft
            axisLeft.axisMinimum = 0f
            axisLeft.axisMaximum = 100f
            axisLeft.setDrawGridLines(true)
            axisLeft.granularity = 20f
            axisLeft.labelCount = 6
            axisLeft.textColor = Color.BLACK
            axisLeft.textSize = 10f
            axisLeft.valueFormatter = object : ValueFormatter() {
                override fun getFormattedValue(value: Float): String {
                    return "${value.toInt()}%"
                }
            }
            axisRight.isEnabled = false

            legend.isEnabled = true
            legend.verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
            legend.horizontalAlignment = Legend.LegendHorizontalAlignment.CENTER
            legend.orientation = Legend.LegendOrientation.HORIZONTAL
            legend.setDrawInside(false)
            legend.form = Legend.LegendForm.SQUARE
            legend.textColor = Color.BLACK
            legend.textSize = 10f
            legend.xEntrySpace = 10f

            setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                override fun onValueSelected(e: Entry?, h: Highlight?) {
                    if (e == null) {
                        textViewIndividualEventDetail.visibility = View.GONE
                        return
                    }

                    if (e is BarEntry && e.data != null) {
                        val event = e.data as? Event
                        event?.let {
                            val eventTitle = it.title ?: "Başlık Yok"
                            val eventDescription = it.description ?: "Ayrıntı Yok"
                            val eventTime = it.time ?: "Saat Yok"

                            val displayText = "Etkinlik: $eventTitle\n" +
                                    "Saat: $eventTime\n" +
                                    "Ayrıntı: $eventDescription"

                            textViewIndividualEventDetail.text = displayText
                            textViewIndividualEventDetail.visibility = View.VISIBLE
                        } ?: run {
                            textViewIndividualEventDetail.visibility = View.GONE
                        }
                    } else {
                        textViewIndividualEventDetail.visibility = View.GONE
                    }
                }

                override fun onNothingSelected() {
                    textViewIndividualEventDetail.visibility = View.GONE
                }
            })
        }
    }

    private fun fetchAllEventDatesAndSetupSelector() {
        userEventsRef?.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                calendarDatesWithEvents.clear()
                val sdfParse = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                snapshot.children.forEach { eventSnapshot ->
                    eventSnapshot.child("date").getValue(String::class.java)?.let { dateString ->
                        try {
                            sdfParse.parse(dateString)?.let { date ->
                                val cal = Calendar.getInstance().apply { time = date; normalizeCalendarTime() }
                                calendarDatesWithEvents.add(cal)
                            }
                        } catch (e: Exception) {
                            Log.e("EventDates", "Tarih parse edilemedi: $dateString", e)
                        }
                    }
                }
                Log.d("EventDates", "Etkinlik olan ${calendarDatesWithEvents.size} adet tarih bulundu.")

                if (calendarDatesWithEvents.isNotEmpty()) {
                    buttonShowEventDatesDialog.isEnabled = true
                } else {
                    buttonShowEventDatesDialog.isEnabled = false
                    textViewSelectedDateGelisim.text = "Etkinlik olan tarih bulunamadı."
                }
                setInitialSelectedDateAndLoadCharts()
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("EventDates", "Etkinlik tarihleri alınamadı: ${error.message}", error.toException())
                Toast.makeText(this@GelisimActivity, "Etkinlik tarihleri yüklenemedi.", Toast.LENGTH_SHORT).show()
                buttonShowEventDatesDialog.isEnabled = false
                textViewSelectedDateGelisim.text = "Tarihler yüklenemedi."
                setInitialSelectedDateAndLoadCharts()
            }
        })
    }

    private fun showEventDatesDialog() {
        if (calendarDatesWithEvents.isEmpty()) {
            Toast.makeText(this, "Gösterilecek etkinlik tarihi yok.", Toast.LENGTH_SHORT).show()
            return
        }

        val sortedDatesList = calendarDatesWithEvents.toList().sorted()
        val sdfDialogDisplay = SimpleDateFormat("dd MMMM yyyy, EEEE", Locale("tr", "TR"))
        val dateStrings = sortedDatesList.map { sdfDialogDisplay.format(it.time) }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Etkinlik Tarihi Seçin")
            .setItems(dateStrings) { dialog, which ->
                val selectedCalendar = sortedDatesList[which]
                seciliTakvimGunu = selectedCalendar
                updateSelectedDateTextViewDisplay()
                loadDataForBothCharts(seciliTakvimGunu!!)
            }
            .setNegativeButton("İptal") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun setInitialSelectedDateAndLoadCharts() {
        seciliTakvimGunu = Calendar.getInstance().apply { normalizeCalendarTime() }

        if (calendarDatesWithEvents.isEmpty()){
            if (::textViewSelectedDateGelisim.isInitialized) {
                textViewSelectedDateGelisim.text = "Etkinlik olan tarih bulunamadı"
            }
        }

        updateSelectedDateTextViewDisplay()
        seciliTakvimGunu?.let { loadDataForBothCharts(it) }
    }

    private fun loadDataForBothCharts(selectedCal: Calendar) {
        Log.d("Gelisim_Debug", "loadDataForBothCharts çağrıldı. userEventsRef null mu?: ${userEventsRef == null}")
        if (userEventsRef == null) {
            Toast.makeText(this, "Firebase referansı null!", Toast.LENGTH_LONG).show()
            updateAveragePieChart(ArrayList(), selectedCal)
            updateIndividualStackedBarChart(ArrayList(), selectedCal)
            return
        }

        val sdfQuery = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val selectedDateString = sdfQuery.format(selectedCal.time)
        Log.d("Gelisim_DateDebug", "loadDataForBothCharts Firebase tarihi: $selectedDateString")

        textViewNoAverageChartData.visibility = View.GONE
        pieChartAverageProgress.visibility = View.INVISIBLE
        textViewNoIndividualChartData.visibility = View.GONE
        barChartIndividualProgress.visibility = View.INVISIBLE
        textViewIndividualEventDetail.visibility = View.GONE

        userEventsRef!!.orderByChild("date").equalTo(selectedDateString)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val averageEntries = ArrayList<PieEntry>()
                    val eventsForBarChart = ArrayList<Event>()
                    var totalProgress = 0
                    var eventCount = 0

                    if (!snapshot.exists() || snapshot.childrenCount == 0L) {
                        updateAveragePieChart(ArrayList(), selectedCal)
                        updateIndividualStackedBarChart(ArrayList(), selectedCal)
                        return
                    }

                    for (eventSnapshot in snapshot.children) {
                        val event = eventSnapshot.getValue(Event::class.java)
                        if (event == null) {
                            Log.e("Gelisim_FirebaseDebug", "Event parse edilemedi: ${eventSnapshot.value}")
                            continue
                        }
                        eventsForBarChart.add(event)
                        totalProgress += event.progress.coerceIn(0, 100)
                        eventCount++
                    }

                    if (eventCount > 0) {
                        val averageProgressVal = (totalProgress.toFloat() / eventCount).coerceIn(0f, 100f)
                        averageEntries.add(PieEntry(averageProgressVal, "Tamamlanan Oran"))
                        if (averageProgressVal < 100f) {
                            averageEntries.add(PieEntry(100f - averageProgressVal, "Kalan Oran"))
                        }
                    }

                    updateAveragePieChart(averageEntries, selectedCal)
                    updateIndividualStackedBarChart(eventsForBarChart, selectedCal)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e("GelisimPieChart", "Firebase hata: ${error.message}", error.toException())
                    Toast.makeText(this@GelisimActivity, "Veriler yüklenemedi: ${error.message}", Toast.LENGTH_LONG).show()
                    updateAveragePieChart(ArrayList(), selectedCal)
                    updateIndividualStackedBarChart(ArrayList(), selectedCal)
                }
            })
    }
    private fun updateAveragePieChart(entries: ArrayList<PieEntry>, forDate: Calendar) {
        val sdfDisplaySimple = SimpleDateFormat("dd MMMM", Locale("tr", "TR"))
        val dateTextForMessage = sdfDisplaySimple.format(forDate.time)

        if (entries.isEmpty()) {
            pieChartAverageProgress.visibility = View.GONE
            textViewNoAverageChartData.visibility = View.VISIBLE
            textViewNoAverageChartData.text = "$dateTextForMessage ortalama hesaplanacak veri yok."
            pieChartAverageProgress.data?.clearValues()
            pieChartAverageProgress.clear()
            pieChartAverageProgress.invalidate()
            pieChartAverageProgress.centerText = "Veri Yok"
            return
        }

        pieChartAverageProgress.visibility = View.VISIBLE
        textViewNoAverageChartData.visibility = View.GONE

        val dataSet = PieDataSet(entries, "Ortalama Durum")
        dataSet.sliceSpace = 2f
        dataSet.selectionShift = 5f
        val colors = ArrayList<Int>()
        entries.forEach { entry ->
            if (entry.label.equals("Tamamlanan Oran", ignoreCase = true)) {
                colors.add(ColorTemplate.rgb("#66BB6A"))
            } else if (entry.label.equals("Kalan Oran", ignoreCase = true)) {
                colors.add(ColorTemplate.rgb("#E0E0E0"))
            } else { colors.add(Color.LTGRAY) }
        }
        if (entries.size == 1 && entries[0].label.equals("Tamamlanan Oran", ignoreCase = true) && entries[0].y == 100f) {
            dataSet.color = ColorTemplate.rgb("#66BB6A")
        } else { dataSet.colors = colors }

        val pieData = PieData(dataSet)
        pieData.setValueFormatter(object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                if (value < 0.1f && value > -0.1f && entries.size > 1) return ""
                return "${value.toInt()}%"
            }
        })
        pieData.setValueTextSize(14f)
        pieData.setValueTextColor(Color.DKGRAY)

        pieChartAverageProgress.data = pieData
        val averageValue = entries.find { it.label.equals("Tamamlanan Oran", ignoreCase = true) }?.y ?: 0f
        pieChartAverageProgress.centerText = "Ortalama\n${averageValue.toInt()}%"
        pieChartAverageProgress.invalidate()
        pieChartAverageProgress.animateY(1000)
    }

    private fun updateIndividualStackedBarChart(events: List<Event>, forDate: Calendar) {
        val sdfDisplaySimple = SimpleDateFormat("dd MMMM", Locale("tr", "TR"))
        val dateTextForMessage = sdfDisplaySimple.format(forDate.time)

        if (events.isEmpty()) {
            barChartIndividualProgress.visibility = View.GONE
            textViewNoIndividualChartData.visibility = View.VISIBLE
            textViewNoIndividualChartData.text = "$dateTextForMessage için bireysel etkinlik bulunamadı."
            barChartIndividualProgress.data?.clearValues()
            barChartIndividualProgress.clear()
            barChartIndividualProgress.invalidate()
            textViewIndividualEventDetail.visibility = View.GONE
            return
        }

        val allZeroProgress = events.all { it.progress == 0 }
        if (allZeroProgress && events.isNotEmpty()) {
            barChartIndividualProgress.visibility = View.GONE
            textViewNoIndividualChartData.visibility = View.VISIBLE
            textViewNoIndividualChartData.text = "$dateTextForMessage için tüm etkinlikler %0 ilerlemede."
            barChartIndividualProgress.data?.clearValues()
            barChartIndividualProgress.clear()
            barChartIndividualProgress.invalidate()
            textViewIndividualEventDetail.visibility = View.GONE
            return
        }

        barChartIndividualProgress.visibility = View.VISIBLE
        textViewNoIndividualChartData.visibility = View.GONE

        val barEntries = ArrayList<BarEntry>()
        val xLabels = ArrayList<String>()
        events.forEachIndexed { index, event ->
            val yapilanYuzde = event.progress.toFloat().coerceIn(0f, 100f)
            val yapilmayanYuzde = (100f - yapilanYuzde).coerceAtLeast(0f)
            barEntries.add(BarEntry(index.toFloat(), floatArrayOf(yapilanYuzde, yapilmayanYuzde), event))
            xLabels.add(event.title ?: "Etkinlik ${index + 1}")
        }

        val dataSet = BarDataSet(barEntries, "")
        dataSet.stackLabels = arrayOf("Yapılan", "Kalan")
        dataSet.setColors(
            ColorTemplate.rgb("#66BB6A"),
            ColorTemplate.rgb("#EF5350")
        )

        dataSet.setDrawValues(true)
        dataSet.valueTextColor = Color.BLACK
        dataSet.valueTextSize = 10f
        dataSet.valueFormatter = object : ValueFormatter() {
            override fun getFormattedValue(value: Float): String {
                if (value > 0.1f) {
                    return "${value.toInt()}%"
                }
                return ""
            }
        }

        val barData = BarData(dataSet)
        barData.barWidth = 0.2f

        barChartIndividualProgress.xAxis.valueFormatter = IndexAxisValueFormatter(xLabels)
        barChartIndividualProgress.xAxis.labelCount = xLabels.size
        barChartIndividualProgress.xAxis.granularity = 1f
        barChartIndividualProgress.xAxis.isGranularityEnabled = true

        barChartIndividualProgress.data = barData
        barChartIndividualProgress.setFitBars(false)
        barChartIndividualProgress.invalidate()
        barChartIndividualProgress.animateY(1000)
    }

    private fun Calendar.normalizeCalendarTime() {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    private fun cikisYap() {
        auth.signOut()
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun updateDateTime() {
        val runnable = object : Runnable {
            override fun run() {
                val currentDate = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
                val currentTime = SimpleDateFormat("HH:mm:ss", Locale("tr", "TR"))

                if(::dateTextView.isInitialized) dateTextView.text = currentDate.format(Date())
                if(::timeTextView.isInitialized) timeTextView.text = currentTime.format(Date())

                handler.postDelayed(this, 1000)
            }
        }
        handler.post(runnable)
    }
    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }
}