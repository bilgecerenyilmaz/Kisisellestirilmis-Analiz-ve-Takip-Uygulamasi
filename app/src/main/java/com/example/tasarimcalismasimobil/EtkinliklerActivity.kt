package com.example.tasarimcalismasimobil

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.collections.ArrayList

class EtkinliklerActivity : AppCompatActivity() {
    private lateinit var profileImage: ImageView
    private lateinit var dateTextView: TextView
    private lateinit var timeTextView: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val auth = FirebaseAuth.getInstance()
    private val userId: String? by lazy { auth.currentUser?.uid }

    private lateinit var recyclerViewEtkinlikler: RecyclerView
    private lateinit var etkinlikAdapter: EtkinlikAdapter

    private lateinit var textViewSelectedDateFilter: TextView
    private lateinit var buttonShowEventDatesList: Button
    private var seciliFiltreTarihi: String? = null

    private lateinit var databaseRef: DatabaseReference
    private var userEventsRef: DatabaseReference? = null
    private var eventListener: ValueEventListener? = null

    private val calendarDatesWithEvents = mutableSetOf<Calendar>()
    private var allEventDatesFetched = false
    private lateinit var database: FirebaseDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_etkinlikler)

        if (userId == null) {
            Toast.makeText(this, "Kullanıcı girişi yapılmamış. Lütfen tekrar giriş yapın.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        database = FirebaseDatabase.getInstance()
        databaseRef = FirebaseDatabase.getInstance().getReference("etkinlikler")
        userEventsRef = databaseRef.child(userId!!)

        dateTextView = findViewById(R.id.date_text)
        timeTextView = findViewById(R.id.time_text)
        profileImage = findViewById(R.id.profile_image)

        textViewSelectedDateFilter = findViewById(R.id.textViewSelectedDateFilter)
        buttonShowEventDatesList = findViewById(R.id.buttonShowEventDatesList)
        buttonShowEventDatesList.isEnabled = false

        val passedDate = intent.getStringExtra("SELECTED_DATE")
        if (passedDate != null) {
            seciliFiltreTarihi = passedDate
            Log.d("EtkinliklerActivity", "Intent'ten gelen tarih: $seciliFiltreTarihi")
        } else {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            seciliFiltreTarihi = sdf.format(Date())
            Log.d("EtkinliklerActivity", "Varsayılan filtre tarihi (bugün): $seciliFiltreTarihi")
        }

        recyclerViewEtkinlikler = findViewById(R.id.recyclerViewEtkinlikler)
        recyclerViewEtkinlikler.layoutManager = LinearLayoutManager(this)
        etkinlikAdapter = EtkinlikAdapter(mutableListOf(), databaseRef, userId!!)
        recyclerViewEtkinlikler.adapter = etkinlikAdapter

        buttonShowEventDatesList.setOnClickListener {
            showEventDatesDialog()
        }

        profileImage.setOnClickListener { view ->
            val popupMenu = PopupMenu(this@EtkinliklerActivity, view, Gravity.END)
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
        updateDateTime()

        val button1 = findViewById<Button>(R.id.button1)
        val button2 = findViewById<Button>(R.id.button2)
        val button3 = findViewById<Button>(R.id.button3)
        val button4 = findViewById<Button>(R.id.button4)
        button1.setOnClickListener { startActivity(Intent(this, RuhHaliActivity::class.java)) }
        button2.setOnClickListener { startActivity(Intent(this, GelisimActivity::class.java)) }
        button3.setOnClickListener { startActivity(Intent(this, RuyaActivity::class.java)) }
        button4.setOnClickListener {
            val intent = Intent(this, TakvimActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }

        updateFilterTextView()
        loadKullaniciEtkinlikleri()
        prepareEventDateListForDialog()
    }

    private fun updateFilterTextView() {
        if (seciliFiltreTarihi == null) {
            textViewSelectedDateFilter.text = "Tüm Etkinlikler"
        } else {
            try {
                val sdfParse = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val date = sdfParse.parse(seciliFiltreTarihi!!)
                val sdfDisplay = SimpleDateFormat("dd MMMM yyyy, EEEE", Locale("tr", "TR"))
                textViewSelectedDateFilter.text = sdfDisplay.format(date!!)
            } catch (e: Exception) {
                textViewSelectedDateFilter.text = "Hatalı Tarih"
                Log.e("UpdateFilterText", "Tarih formatlama hatası: $seciliFiltreTarihi", e)
            }
        }
    }

    private fun prepareEventDateListForDialog() {

        Toast.makeText(this, "Etkinlik tarih listesi hazırlanıyor...", Toast.LENGTH_SHORT).show()
        userEventsRef?.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                calendarDatesWithEvents.clear()
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                snapshot.children.forEach { eventSnapshot ->
                    eventSnapshot.child("date").getValue(String::class.java)?.let { dateString ->
                        try {
                            sdf.parse(dateString)?.let { date ->
                                val cal = Calendar.getInstance().apply { time = date; normalizeCalendarTime() }
                                calendarDatesWithEvents.add(cal)
                            }
                        } catch (e: Exception) {
                            Log.e("EventDateDialog", "Tarih parse edilemedi: $dateString", e)
                        }
                    }
                }
                allEventDatesFetched = true
                if (calendarDatesWithEvents.isNotEmpty()) {
                    buttonShowEventDatesList.isEnabled = true
                    Log.d("EventDateDialog", "${calendarDatesWithEvents.size} adet etkinlik tarihi bulundu ve buton aktif edildi.")
                } else {
                    buttonShowEventDatesList.isEnabled = false
                    Log.d("EventDateDialog", "Etkinlik tarihi bulunamadı, buton pasif kaldı.")
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("EventDateDialog", "Etkinlik tarihleri alınamadı: ${error.message}", error.toException())
                buttonShowEventDatesList.isEnabled = false
                allEventDatesFetched = false
            }
        })
    }

    private fun showEventDatesDialog() {
        if (!allEventDatesFetched) {
            Toast.makeText(this, "Tarih listesi henüz yükleniyor, lütfen bekleyin.", Toast.LENGTH_SHORT).show()
            prepareEventDateListForDialog()
            return
        }
        if (calendarDatesWithEvents.isEmpty()) {
            Toast.makeText(this, "Listelenecek etkinlik tarihi yok.", Toast.LENGTH_SHORT).show()
            return
        }

        val sortedDatesList = calendarDatesWithEvents.toList().sorted()
        val sdfDialogDisplay = SimpleDateFormat("dd MMMM yyyy, EEEE", Locale("tr", "TR"))
        val dateStrings = sortedDatesList.map { sdfDialogDisplay.format(it.time) }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Etkinlik Tarihi Seçin")
            .setItems(dateStrings) { dialog, which ->
                val selectedCalendar = sortedDatesList[which]
                val sdfQuery = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                seciliFiltreTarihi = sdfQuery.format(selectedCalendar.time)
                updateFilterTextView()
                loadKullaniciEtkinlikleri()
            }
            .setNeutralButton("Tümünü Göster") { dialog, _ ->
                seciliFiltreTarihi = null
                updateFilterTextView()
                loadKullaniciEtkinlikleri()
                dialog.dismiss()
            }
            .setNegativeButton("İptal", null)
            .show()
    }

    private fun loadKullaniciEtkinlikleri() {
        Log.d("EtkinliklerActivity", "loadKullaniciEtkinlikleri çağrıldı. Filtre: $seciliFiltreTarihi")
        if (userEventsRef == null) {
            Log.e("EtkinliklerActivity", "userEventsRef null.")
            Toast.makeText(this, "Veritabanı bağlantısı kurulamadı.", Toast.LENGTH_SHORT).show()
            etkinlikAdapter.submitList(emptyList())
            return
        }

        eventListener?.let { userEventsRef!!.removeEventListener(it) }

        val query: Query = if (seciliFiltreTarihi != null) {
            userEventsRef!!.orderByChild("date").equalTo(seciliFiltreTarihi)
        } else {
            userEventsRef!!.orderByChild("timestamp")
        }

        eventListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val tempList = mutableListOf<Event>()
                for (eventSnapshot in snapshot.children) {
                    val event = eventSnapshot.getValue(Event::class.java)
                    event?.let { tempList.add(it) }
                }

                if (seciliFiltreTarihi == null) {
                    tempList.sortByDescending { it.timestamp }
                } else {
                    tempList.sortBy { it.time }
                }
                etkinlikAdapter.submitList(tempList.toList())
                Log.d("EtkinliklerActivity", "${tempList.size} etkinlik yüklendi. Filtre: $seciliFiltreTarihi")

                if (tempList.isEmpty() && snapshot.exists() && snapshot.hasChildren()) {
                    val message = if (seciliFiltreTarihi != null) "Seçilen tarihte etkinlik bulunamadı." else "Gösterilecek etkinlik bulunamadı."
                    Toast.makeText(this@EtkinliklerActivity, message, Toast.LENGTH_SHORT).show()
                } else if (tempList.isEmpty() && !snapshot.hasChildren() && seciliFiltreTarihi != null) {
                    Toast.makeText(this@EtkinliklerActivity, "Seçilen tarihte kayıtlı etkinlik bulunamadı.", Toast.LENGTH_SHORT).show()
                } else if (tempList.isEmpty() && !snapshot.hasChildren() && seciliFiltreTarihi == null) {
                    Toast.makeText(this@EtkinliklerActivity, "Hiç etkinlik kaydınız bulunmamaktadır.", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e("EtkinliklerActivity", "Firebase veritabanı hatası: ${error.message}", error.toException())
                etkinlikAdapter.submitList(emptyList())
            }
        }
        query.addValueEventListener(eventListener!!)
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
        eventListener?.let { userEventsRef?.removeEventListener(it) }
    }

}