package com.example.tasarimcalismasimobil

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.lifecycle.lifecycleScope
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import com.example.tasarimcalismasimobil.BuildConfig
class RuhHaliActivity : AppCompatActivity() {

    private lateinit var dateTextView: TextView
    private lateinit var timeTextView: TextView
    private lateinit var profileImage: ImageView
    private val handler = Handler(Looper.getMainLooper())
    private val auth = FirebaseAuth.getInstance()
    private val userId: String? by lazy { auth.currentUser?.uid }
    private lateinit var database: FirebaseDatabase
    private val testTitles = listOf(
        "Anksiyete Testi", "OKB Testi", "Duygusal Yeme Testi",
        "Sosyal Fobi Testi", "Özgüven Testi"
    )

    private val generativeModel = GenerativeModel(
        modelName = "gemini-2.5-flash",
        apiKey = BuildConfig.GEMINI_API_KEY
    )

    private fun getTestIdSuffix(testIndex: Int) = "test_${testIndex + 1}"

    private suspend fun getAIComment(testAdi: String, sonucYorumu: String): String {
        return withContext(Dispatchers.IO) {
            try {
                val prompt = "Kullanıcının $testAdi testi sonucu: $sonucYorumu. Bu sonucu 1-2 cümle ile kısa ve olumlu bir şekilde yorumla."
                val response = generativeModel.generateContent(content { text(prompt) })
                response.text ?: "Yapay zeka şu anda bir yorum üretemedi."
            } catch (e: Exception) {
                Log.e("AICommentError", "Yapay zeka yorumu alınırken hata: ${e.message}", e)
                "Yapay zeka yorumu alınırken bir sorun oluştu."
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ruhhali)

        dateTextView = findViewById(R.id.date_text)
        timeTextView = findViewById(R.id.time_text)
        profileImage = findViewById(R.id.profile_image)
        database = FirebaseDatabase.getInstance()

        dateTextView = findViewById(R.id.date_text)
        timeTextView = findViewById(R.id.time_text)
        profileImage = findViewById(R.id.profile_image)

        profileImage.setOnClickListener { view ->
            val popupMenu = PopupMenu(this@RuhHaliActivity, view, Gravity.END)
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

        findViewById<Button>(R.id.button1).setOnClickListener { startActivity(Intent(this, TakvimActivity::class.java)) }
        findViewById<Button>(R.id.button2).setOnClickListener { startActivity(Intent(this, GelisimActivity::class.java)) }
        findViewById<Button>(R.id.button3).setOnClickListener { startActivity(Intent(this, RuyaActivity::class.java)) }
        findViewById<Button>(R.id.button4).setOnClickListener { startActivity(Intent(this, EtkinliklerActivity::class.java)) }

        findViewById<Button>(R.id.anksiyete_test_basla).setOnClickListener { baslaButonuTiklandiginda(0) }
        findViewById<Button>(R.id.okb_test_basla).setOnClickListener { baslaButonuTiklandiginda(1) }
        findViewById<Button>(R.id.duygusal_yeme_basla).setOnClickListener { baslaButonuTiklandiginda(2) }
        findViewById<Button>(R.id.sosyal_fobi_basla).setOnClickListener { baslaButonuTiklandiginda(3) }
        findViewById<Button>(R.id.ozguven_test_basla).setOnClickListener { baslaButonuTiklandiginda(4) }

        updateDateTime()
    }

    private fun cikisYap() {
        auth.signOut()
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    private fun startTestActivity(testIndex: Int) {
        val testIdSuffix = getTestIdSuffix(testIndex)
        Log.i("RuhHaliLogic", "Test $testIdSuffix başlatılıyor.")
        val intent = Intent(this, RuhHaliTestActivity::class.java)
        intent.putExtra("testNumber", testIndex + 1)
        intent.putExtra("testTitle", testTitles[testIndex])
        startActivity(intent)
    }

    private fun showResultPopup(testIndex: Int, mainScore: Int, sharedPref: SharedPreferences) {
        val testAdi = testTitles[testIndex]

        lifecycleScope.launch {
            var displayMessage: String
            var aiPromptComment: String

            if (testIndex == 3) {
                val korkuKaygiSkoru = sharedPref.getInt("last_score_sosyal_fobi_korku", -1)
                val kacinmaSkoru = sharedPref.getInt("last_score_sosyal_fobi_kacinma", -1)
                Log.d("RuhHaliPopup", "Sosyal Fobi Pop-up - Ana Skor: $mainScore, Korku: $korkuKaygiSkoru, Kaçınma: $kacinmaSkoru")

                val korkuKaygiYorumu = when (korkuKaygiSkoru) {
                    -1 -> "Değerlendirilmedi"; in 0..23 -> "Düşük düzeyde korku/kaygı.";
                    in 24..47 -> "Orta düzeyde korku/kaygı."; else -> "Yüksek düzeyde korku/kaygı."
                }
                val kacinmaYorumu = when (kacinmaSkoru) {
                    -1 -> "Değerlendirilmedi"; in 0..23 -> "Düşük düzeyde kaçınma.";
                    in 24..47 -> "Orta düzeyde kaçınma."; else -> "Yüksek düzeyde kaçınma."
                }
                val toplamYorum = when (mainScore) {
                    -1 -> "Değerlendirilmedi"; in 0..54 -> "Sosyal kaygı yok veya çok düşük.";
                    in 55..65 -> "Hafif düzeyde sosyal kaygı.";
                    in 66..80 -> "Belirgin düzeyde sosyal kaygı.";
                    in 81..95 -> "Yüksek düzeyde sosyal kaygı.";
                    else -> "Çok şiddetli düzeyde sosyal kaygı."
                }
                displayMessage = "Bu hafta bu testi zaten çözdünüz.\n" +
                        "Toplam Puan: $mainScore ($toplamYorum)\n" +
                        "Korku/Kaygı Düzeyi: ${if(korkuKaygiSkoru != -1) korkuKaygiSkoru else "N/A"} ($korkuKaygiYorumu)\n" +
                        "Kaçınma Düzeyi: ${if(kacinmaSkoru != -1) kacinmaSkoru else "N/A"} ($kacinmaYorumu)"
                aiPromptComment = "Korku/Kaygı: $korkuKaygiYorumu, Kaçınma: $kacinmaYorumu, Toplam Değerlendirme: $toplamYorum"
            } else {
                val sonucYorumu = when (testIndex) {
                    0 -> when (mainScore) { in 0..8 -> "Anksiyete Düzeyiniz Yok"; in 9..15 -> "Hafif Anksiyete"; in 16..25 -> "Orta Anksiyete"; else -> "Yüksek Anksiyete" }
                    1 -> when (mainScore) { in 0..12 -> "Düşük Olasılık"; in 13..17 -> "Hafif Düzeyde Olasılık"; in 18..22 -> "Orta Düzeyde Olasılık"; else -> "Yüksek Olasılık" }
                    2 -> when (mainScore) { in 30..59 -> "Düşük Olasılık"; in 60..89 -> "Orta Düzeyde Olasılık"; in 90..119 -> "Yüksek Düzeyde Olasılık"; else -> "Çok Yüksek Olasılık" }
                    4 -> when (mainScore) { in 33..66 -> "Düşük Olasılık"; in 67..99 -> "Orta az Düzeyde Olasılık"; in 100..132 -> "Orta Düzeyde Olasılık"; else -> "Yüksek Olasılık" }
                    else -> "Sonuç değerlendirmesi bulunmuyor"
                }
                displayMessage = "Bu hafta bu testi zaten çözdünüz.\nSonuç: $mainScore\nDeğerlendirme: $sonucYorumu"
                aiPromptComment = sonucYorumu
            }

            val aiYorumu = getAIComment(testAdi, aiPromptComment)
            val finalMessage = "$displayMessage\n\nYapay Zeka Yorumu:\n$aiYorumu"

            AlertDialog.Builder(this@RuhHaliActivity).apply {
                setTitle("$testAdi Zaten Çözüldü")
                setMessage(finalMessage)
                setPositiveButton("Tamam") { dialog, _ -> dialog.dismiss() }
                setCancelable(false)
                show()
            }
        }
    }

    private fun baslaButonuTiklandiginda(testIndex: Int) {
        val testIdSuffix = getTestIdSuffix(testIndex)
        val sharedPref = getSharedPreferences("WeeklyCheck_$userId", MODE_PRIVATE)

        val lastTakenYear = sharedPref.getInt("last_taken_year_$testIdSuffix", -1)
        val lastTakenWeek = sharedPref.getInt("last_taken_week_$testIdSuffix", -1)

        val calendar = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
        }
        val currentYear = calendar.get(Calendar.YEAR)
        val currentWeek = calendar.get(Calendar.WEEK_OF_YEAR)

        Log.d("RuhHaliLogic", "Test: $testIdSuffix, Mevcut: Y$currentYear-W$currentWeek, Kayıtlı (önceki): Y$lastTakenYear-W$lastTakenWeek, Kayıtlı Skor (önceki): ${sharedPref.getInt("last_score_$testIdSuffix", -1)}")

        val isNewWeekToTakeTest =
            if (lastTakenYear == -1 || lastTakenWeek == -1) { true }
            else if (currentYear > lastTakenYear) { true }
            else if (currentYear == lastTakenYear && currentWeek > lastTakenWeek) { true }
            else { false }

        if (isNewWeekToTakeTest) {
            Log.i("RuhHaliLogic", "Test $testIdSuffix için yeni hafta ($currentWeek/$currentYear). Önceki skorlar (varsa) sıfırlanıyor.")
            with(sharedPref.edit()) {
                remove("last_score_$testIdSuffix")
                if (testIndex == 3) {
                    Log.i("RuhHaliLogic", "Sosyal Fobi alt skorları sıfırlanıyor (last_score_sosyal_fobi_korku, last_score_sosyal_fobi_kacinma, last_score_sosyal_fobi_toplam).")
                    remove("last_score_sosyal_fobi_korku")
                    remove("last_score_sosyal_fobi_kacinma")
                    remove("last_score_sosyal_fobi_toplam")
                }
                apply()
            }
            startTestActivity(testIndex)
        } else {
            val scoreForThisWeek = sharedPref.getInt("last_score_$testIdSuffix", -1)
            if (scoreForThisWeek != -1) {
                Log.i("RuhHaliLogic", "Test $testIdSuffix bu hafta ($currentWeek/$currentYear) zaten çözülmüş (Skor: $scoreForThisWeek). Sonuç gösteriliyor.")
                showResultPopup(testIndex, scoreForThisWeek, sharedPref)
            } else {
                Log.i("RuhHaliLogic", "Test $testIdSuffix bu hafta ($currentWeek/$currentYear) için skor kayıtlı değil veya yeni sıfırlandı. Test başlatılıyor.")
                startTestActivity(testIndex)
            }
        }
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