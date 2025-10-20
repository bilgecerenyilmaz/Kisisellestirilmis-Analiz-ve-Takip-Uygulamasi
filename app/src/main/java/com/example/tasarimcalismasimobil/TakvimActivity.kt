package com.example.tasarimcalismasimobil

import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import com.applandeo.materialcalendarview.CalendarView
import com.applandeo.materialcalendarview.EventDay
import com.applandeo.materialcalendarview.listeners.OnDayClickListener
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*

class TakvimActivity : AppCompatActivity() {
    private lateinit var profileImage: ImageView
    private lateinit var dateTextView: TextView
    private lateinit var timeTextView: TextView
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var database: FirebaseDatabase
    private val auth = FirebaseAuth.getInstance()
    private val userId: String? by lazy { auth.currentUser?.uid }
    private lateinit var etkinliklerDbRef: DatabaseReference
    private var kullaniciEtkinlikleriRef: DatabaseReference? = null
    private var firebaseEventsListener: ValueEventListener? = null

    private lateinit var materialCalendarView: CalendarView
    private val calendarEventDays = mutableListOf<EventDay>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_takvim)

        dateTextView = findViewById(R.id.date_text)
        timeTextView = findViewById(R.id.time_text)
        profileImage = findViewById(R.id.profile_image)


        materialCalendarView = findViewById(R.id.calendar_view)
        database = FirebaseDatabase.getInstance()
        etkinliklerDbRef = FirebaseDatabase.getInstance().getReference("etkinlikler")

        updateDateTime()

        profileImage.setOnClickListener { view ->
            val popupMenu = PopupMenu(this@TakvimActivity, view, Gravity.END)
            popupMenu.menuInflater.inflate(R.menu.profile_menu, popupMenu.menu)
            popupMenu.setOnMenuItemClickListener { item ->
                when (item.itemId) {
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

        materialCalendarView.setOnDayClickListener(object : OnDayClickListener {
            override fun onDayClick(eventDay: EventDay) {
                val clickedDayCalendar = eventDay.calendar
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale("tr", "TR"))
                val selectedDateString = sdf.format(clickedDayCalendar.time)
                showAddEventDialog(selectedDateString)
            }
        })

        if (userId != null) {
            kullaniciEtkinlikleriRef = etkinliklerDbRef.child(userId!!)
            loadEventDatesAndMarkCalendar()
        } else {
            Toast.makeText(this, "Etkinlikleri ve işaretli günleri görmek için giriş yapmalısınız.", Toast.LENGTH_LONG).show()
        }

        val button1 = findViewById<Button>(R.id.button1)
        val button2 = findViewById<Button>(R.id.button2)
        val button3 = findViewById<Button>(R.id.button3)
        val button4 = findViewById<Button>(R.id.button4)

        button1.setOnClickListener { startActivity(Intent(this, RuhHaliActivity::class.java)) }
        button2.setOnClickListener { startActivity(Intent(this, GelisimActivity::class.java)) }
        button3.setOnClickListener { startActivity(Intent(this, RuyaActivity::class.java)) }
        button4.setOnClickListener { startActivity(Intent(this, EtkinliklerActivity::class.java)) }
    }

    private fun loadEventDatesAndMarkCalendar() {
        if (kullaniciEtkinlikleriRef == null) {
            Log.e("TakvimActivity", "kullaniciEtkinlikleriRef null, etkinlik tarihleri yüklenemiyor.")
            return
        }
        Log.d("TakvimActivity", "loadEventDatesAndMarkCalendar çağrıldı. Path: ${kullaniciEtkinlikleriRef?.toString()?.substringAfterLast("/")}")


        firebaseEventsListener?.let {
            kullaniciEtkinlikleriRef!!.removeEventListener(it)
            Log.d("TakvimActivity", "Önceki firebaseEventsListener kaldırıldı.")
        }
        calendarEventDays.clear()

        firebaseEventsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                calendarEventDays.clear()
                if (snapshot.exists()) {
                    for (eventSnapshot in snapshot.children) {
                        val event = eventSnapshot.getValue(Event::class.java)
                        event?.date?.let { dateString ->
                            try {
                                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                                val date = sdf.parse(dateString)
                                if (date != null) {
                                    val calendar = Calendar.getInstance()
                                    calendar.time = date
                                    calendarEventDays.add(EventDay(calendar, R.drawable.takvim_isareti))
                                } else {
                                    Log.w("TakvimActivity", "Tarih parse edilemedi veya null geldi: $dateString")
                                }
                            } catch (e: Exception) {
                                Log.e("TakvimActivity", "Tarih parse etme hatası: $dateString", e)
                            }
                        }
                    }
                }
                materialCalendarView.setEvents(calendarEventDays)
                Log.d("TakvimActivity", "Takvimdeki etkinlik günleri güncellendi. İşaretlenen gün sayısı: ${calendarEventDays.size}")
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("TakvimActivity", "Firebase etkinlik tarihleri okuma hatası: ${error.message}")
                Toast.makeText(this@TakvimActivity, "Etkinlik tarihleri yüklenemedi.", Toast.LENGTH_SHORT).show()
            }
        }
        kullaniciEtkinlikleriRef!!.addValueEventListener(firebaseEventsListener!!)
    }

    private fun showAddEventDialog(selectedDate: String) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_event, null)
        val eventTitleEditText = dialogView.findViewById<EditText>(R.id.editTextEventTitle)
        val eventDescriptionEditText = dialogView.findViewById<EditText>(R.id.editTextEventDescription)
        val eventTimeEditText = dialogView.findViewById<EditText>(R.id.editTextEventTime)

        eventTimeEditText.isFocusable = false
        eventTimeEditText.isClickable = true
        eventTimeEditText.setOnClickListener {
            val calendar = Calendar.getInstance()
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            val minute = calendar.get(Calendar.MINUTE)
            TimePickerDialog(this, { _, selectedHour, selectedMinute ->
                val formattedTime = String.format(Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute)
                eventTimeEditText.setText(formattedTime)
            }, hour, minute, true).show()
        }

        AlertDialog.Builder(this)
            .setView(dialogView)
            .setTitle("Etkinlik Ekle ($selectedDate)")
            .setPositiveButton("Kaydet") { dialog, _ ->
                val title = eventTitleEditText.text.toString().trim()
                val description = eventDescriptionEditText.text.toString().trim()
                val time = eventTimeEditText.text.toString().trim()

                if (title.isNotEmpty() && time.isNotEmpty()) {
                    if (userId != null) {
                        saveEventToFirebase(userId!!, selectedDate, time, title, description)
                    } else {
                        Toast.makeText(this, "Etkinlik kaydı için kullanıcı girişi gerekli.", Toast.LENGTH_LONG).show()
                    }
                } else {
                    Toast.makeText(this, "Lütfen başlık ve saat girin.", Toast.LENGTH_SHORT).show()
                }
                dialog.dismiss()
            }
            .setNegativeButton("İptal") { dialog, _ ->
                dialog.dismiss()
            }
            .create().show()
    }

    private fun saveEventToFirebase(
        currentUserId: String,
        date: String,
        time: String,
        title: String,
        description: String
    ) {
        val eventId = etkinliklerDbRef.child(currentUserId).push().key
        if (eventId == null) {
            Toast.makeText(this, "Etkinlik ID'si oluşturulamadı.", Toast.LENGTH_SHORT).show()
            return
        }
        val event = Event(
            id = eventId, userId = currentUserId, date = date, time = time, title = title,
            description = description, progress = 0, timestamp = System.currentTimeMillis()
        )
        etkinliklerDbRef.child(currentUserId).child(eventId).setValue(event)
            .addOnSuccessListener {
                Toast.makeText(this, "Etkinlik kaydedildi!", Toast.LENGTH_SHORT).show()

            }
            .addOnFailureListener {
                Toast.makeText(this, "Etkinlik kaydedilemedi: ${it.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun updateDateTime() {
        val runnable = object : Runnable {
            override fun run() {
                val currentDate = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
                val currentTime = SimpleDateFormat("HH:mm:ss", Locale("tr", "TR"))
                dateTextView.text = currentDate.format(Date())
                timeTextView.text = currentTime.format(Date())
                handler.postDelayed(this, 1000)
            }
        }
        handler.post(runnable)
    }

    private fun cikisYap() {
        auth.signOut()
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        firebaseEventsListener?.let { listener ->
            kullaniciEtkinlikleriRef?.removeEventListener(listener)
            Log.d("TakvimActivity", "onDestroy: firebaseEventsListener kaldırıldı.")
        }
    }
}