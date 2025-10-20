package com.example.tasarimcalismasimobil

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import kotlinx.coroutines.Dispatchers
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.FieldValue
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.PopupMenu
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import com.example.tasarimcalismasimobil.BuildConfig

class RuhHaliTestActivity : AppCompatActivity() {
    private lateinit var dateTextView: TextView
    private lateinit var timeTextView: TextView
    private fun getTestIdSuffix(testIndex: Int) = "test_${testIndex + 1}"
    private lateinit var questionTextView: TextView
    private lateinit var answerButtons: List<Button>
    private lateinit var questionContainer: View
    private lateinit var profileImage: ImageView
    private val userAnswers = mutableListOf<Int>()
    private val db = FirebaseFirestore.getInstance()
    private var currentQuestionIndex = 0
    private lateinit var currentTestTitle: String
    private var currentTestIndex = -1
    private lateinit var currentQuestions: List<Question>
    private val testsCollection = db.collection("testResults")
    private val auth = FirebaseAuth.getInstance()
    private val userId = auth.currentUser?.uid
    private var testNumberFromIntent: Int = -1
    private var totalScore: Int = 0
    private val handler = Handler(Looper.getMainLooper())
    private val generativeModel = GenerativeModel(

        modelName = "gemini-2.5-flash",
        apiKey = BuildConfig.GEMINI_API_KEY
    )

    private val mainScope = CoroutineScope(Dispatchers.Main)
    private suspend fun getAIComment(testAdi: String, sonucYorumu: String): String? {
        return withContext(Dispatchers.IO) {
            try {
                val prompt = "Kullanıcının $testAdi testi sonucu: $sonucYorumu. Bu sonucu 1-2 cümle ile kısa ve olumlu bir şekilde yorumla."
                val response = generativeModel.generateContent(
                    content {
                        text(prompt)
                    }
                )
                return@withContext response.text
            } catch (e: Exception) {
                e.printStackTrace()
                return@withContext "Yapay zeka yorumu alınamadı."
            }
        }
    }
    private val anksiyeteSorulari = listOf(
        Question("Lütfen her maddeyi dikkatle okuyunuz. Daha sonra, her maddedeki belirtinin bugün dahil son bir (1) haftadır sizi ne kadar rahatsız ettiğini uygun cevabı işaretleyerek doldurunuz. ", listOf(
            "Devam Et",
        ), listOf(0)),
        Question("Soru 1:Bedeninizin herhangi bir yerinde uyuşma veya karıncalanma", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question( "Soru 2: Sıcak/ ateş basmaları", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question("Soru 3: Bacaklarda halsizlik, titreme", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question( "Soru 4: Gevşeyememe", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question(  "Soru 5: Çok kötü şeyler olacak korkusu", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question(  "Soru 6: Baş dönmesi veya sersemlik", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question(  "Soru 7: Kalp çarpıntısı", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question( "Soru 8: Dengeyi kaybetme duygusu", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question( "Soru 9: Dehşete kapılma", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question(  "Soru 10: Sinirlilik", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question( "Soru 11: Boğuluyormuş gibi olma duygusu", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question( "Soru 12: Ellerde titreme", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question( "Soru 13: Titreklik", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question( "Soru 14: Kontrolü kaybetme korkusu", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question( "Soru 15: Nefes almada güçlük", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question( "Soru 16: Ölüm korkusu", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question( "Soru 17: Korkuya kapılma", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question( "Soru 18: Midede hazımsızlık ya da rahatsızlık hissi", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question( "Soru 19: Baygınlık", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question("Soru 20: Yüzün kızarması", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),
        Question( "Soru 21: Terleme (sıcaklığa bağlı olmayan)", listOf(
            "Hiç",
            "Hafif Düzeyde (Beni etkilemedi)",
            "Orta Düzeyde (Hoş değildi ama katlanabildim)",
            "Ciddi Düzeyde (Dayanmakta zorlandım)"
        ), listOf(0, 1, 2, 3)),

        )

    private val okbSorulari = listOf(
        Question("Soru 1:Bana bir hastalık bulaşır korkusuyla herkesin kullandığı telefonları kullanmaktan kaçınırım. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),

        Question("Soru 2:Sık sık hoşa gitmeyen şeyler düşünür, onları zihnimden uzaklaştırmakta güçlük çekerim. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 3:Dürüstlüğe herkesten çok önem veririm",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 4:İşleri zamanında bitiremediğim için çoğu kez geç kalırım.",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 5:Bir hayvana dokununca hastalık bulaşır diye kaygılanırım.  ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 6:Sık sık havagazını, su musluklarını ve kapıları birkaç kez kontrol ederim. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 7:Değişmez kurallarım vardır. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 8:Aklıma takılan nahoş düşünceler hemen her gün beni rahatsız eder.  ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 9:Kaza ile bir başkasına çarptığımda rahatsız olurum. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 10:Her gün yaptığım basit günlük işlerden bile emin olamam.  ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 11:Çocukken annem de babam da beni fazla sıkmazlardı. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 12:Bazı şeyleri tekrar tekrar yaptığım için işimde geri kaldığım oluyor. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 13:Çok fazla sabun kullanırım. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 14:Bana göre bazı sayılar son derece uğursuzdur. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 15:Mektupları postalamadan önce onları tekrar tekrar kontrol ederim.  ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 16:Sabahları giyinmek için uzun zaman harcarım.  ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 17:Temizliğe aşırı düşkünüm. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 18:Ayrıntılara gereğinden fazla dikkat ederim. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 19:Pis tuvaletlere giremem. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 20:Esas sorunum bazı şeyleri tekrar tekrar kontrol etmemdir. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 21:Mikrop kapmaktan ve hastalanmaktan korkar ve kaygılanırım. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 22:Bazı şeyleri birden fazla kontrol ederim.",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 23:Günlük işlerimi belirli bir programa göre yaparım. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 24:Paraya dokunduktan sonra ellerimi kirli hissederim. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 25:Alıştığım işi yaparken bile kaç kere yaptığımı sayrım.",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 26:Sabahları elimi yüzümü yıkamak çok zamanımı alır.  ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 27:Çok miktarda mikrop öldürücü ilaç kullanırım. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 28:Her gün bazı şeyleri tekrar tekrar kontrol etmek bana zaman kaybettirir.  ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 29:Geceleri giyeceklerimi katlayıp asmak uzun zamanımı alır. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 30:Dikkatle yaptığım bir işin bile tam doğru olup olmadığına emin olamam.  ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 31:Kendimi toparlayamadığım için günler, haftalar, hatta aylarca hiçbir şeye el sürmediğim olur.  ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 32:En büyük mücadelelerimi kendimle yaparım. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 33:Çoğu zaman büyük bir hata ya da kötülük yaptığım duygusuna kapılırım.  ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 34:Sık sık kendime birşeyleri dert edinirim. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 35:Önemsiz ufak şeylerde bile karar verip işe girişmeden önce durup düşünürüm.  ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 36:Reklamlardaki ampuller gibi önemsiz şeyleri sayma alışkanlığım vardır.  ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),
        Question("Soru 37:Bazen önemsiz düşünceler aklıma takılır ve beni günlerce rahatsız eder. ",
            listOf("Hayır", "Evet"),
            listOf(0, 1)),

        )

    private val duygusalYemeSorulari = listOf(
        Question("Soru 1: Zor zamanlarda, sağlıksız davranışlara daha eğilimli oluyorum. ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),

        Question("Soru 2:Kendimi baskı altında hissedersem daha çok yerim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 3:Stresli olduğum zamanlarda daha çok yerim. ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 4: Kendimi çaresiz hissedersem yemek yemek isterim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 5: İş tempom yoğunlaşırsa daha çok yerim. ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 6: Yemeği abarttığımda suçlu hissederim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 7: Yiyecekleri, ödül ve zevk kaynağı olarak kullanırım.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 8: Aç olmadığımda yerim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 9: Bir şeyler beklediğim gibi gitmezse yemek yemek isterim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 10: Bir şeylerden rahatsız olduğumda daha fazla yemek isterim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 11: Bir konuda depresif ya da üzgünsem yemek yemek isterim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 12: Bir konuda endişeli ya da kaygılı hissediyorsam yemek yemek isterim. ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 13: Canımın sıkkın olduğu zamanlarda yemek yemek isterim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 14: Yalnız hissettiğimde yemek yemek isterim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 15: Biri beni üzdüğünde yemek yemek isterim. ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 16: Bana acı veren bir deneyimimi hatırlatan benzer durumlarda yemek yemek isterim. ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 17: Korktuğum zaman yemek yemek isterim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 18: Sinirlerimin bozuk olduğu zamanlarda yemek yemek isterim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 19: Yaptığım bir şeyden dolayı kötü ya da suçlu hissedersem yemek yemek isterim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 20: Kendimi incinmiş hissedersem yemek yemek isterim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 21: Heyecanlı olduğum zamanlarda yemek yemek isterim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 22: Sorunlarımla baş edebilmek için yemek yerim. ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 23: Yememin kontrolümün dışında olduğunu hissediyorum.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 24: Lezzetli bir şey görüp kokusunu alırsam onu yemek isterim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 25: Başkalarını yemek yerken görürsem ben de yemek yemek isterim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 26: Diyet söz konusu olduğunda irademe hakimim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 27: Kilo kontrolünde diyette istikrarı sağlayamıyorum. ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 28: Lezzetli yiyeceklere karşı koyabilirim.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 29: Yemek için ısrar edilirse hayır diyebilirim. ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
        Question("Soru 30: Yiyecekler duygularımla baş etmede bana yardım ediyor.  ",
            listOf(
                "Hiçbir zaman",
                "Nadiren",
                "Bazen",
                "Sık sık",
                "Her zaman"),
            listOf(1, 2, 3, 4,5)),
    )

    private val sosyalFobiSorulari = listOf(
        Question("Belirtilen durumların sizde ne derece kaygı yarattığına uygun cevabı işaretleyiniz",
            listOf(
                "Devam Et",
                ), listOf(0)),
        Question("Soru 1: Önceden hazırlanmaksızın bir toplantıda kalkıp konuşmak ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),
        Question("Soru 2: Seyirci önünde hareket, gösteri ya da konuşma yapmak",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),
        Question("Soru 3: Dikkatleri üzerinde toplamak",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),
        Question("Soru 4: Romantik bir ilişki kurmak amacıyla birisiyle tanışmaya çalışmak  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),
        Question("Soru 5: Bir gruba önceden hazırlanmış sözlü bilgi sunmak ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"),listOf(1, 2, 3, 4)),
        Question("Soru 6: Başkaları içerdeyken bir odaya girmek  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),
        Question("Soru 7: Kendisinden daha yetkili biriyle konuşmak ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"),listOf(1, 2, 3, 4)),
        Question("Soru 8: Satın aldığı bir malı ödediği parayı geri almak üzere mağazaya iade etmek  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),
        Question("Soru 9: Çok iyi tanımadığı birisine fikir ayrılığı veya hoşnutsuzluğun ifade edilmesi ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),
        Question("Soru 10: Gözlendiği sırada çalışmak  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),
        Question("Soru 11: Çok iyi tanımadığı bir kişiyle yüz yüze konuşmak  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),
        Question("Soru 12: Bir eğlenceye gitmek  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),
        Question("Soru 13: Çok iyi tanımadığı birisinin gözlerinin içine doğrudan bakmak  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"),listOf(1, 2, 3, 4)),
        Question("Soru 14: Yetenek, beceri ya da bilginin sınanması  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),
        Question("Soru 15: Gözlendiği sırada yazı yazmak  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),
        Question("Soru 16: Çok iyi tanımadığı bir kişiyle telefonla konuşmak  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"),listOf(1, 2, 3, 4)),
        Question("Soru 17: Umumi yerlerde yemek yemek  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"),listOf(1, 2, 3, 4)),
        Question("Soru 18: Evde misafir ağırlamak  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),
        Question("Soru 19: Küçük bir grup faaliyetine katılmak  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"),listOf(1, 2, 3, 4)),
        Question("Soru 20: Umumi yerlerde bir şeyler içmek  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),
        Question("Soru 21: Umumi telefonları kullanmak ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"),listOf(1, 2, 3, 4)),
        Question("Soru 22: Yabancılarla konuşmak  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),
        Question("Soru 23: Satış elemanının yoğun baskısına karşı koymak  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),


        Question("Soru 24: Umumi tuvalette idrar yapmak  ",
            listOf(
                "Yok ya da çok hafif",
                "Hafif",
                "Orta derecede",
                "Şiddetli"), listOf(1, 2, 3, 4)),

        Question("Dikkat! Bu maddeden itibaren soruları kaçınmalarınızı düşünerek cevaplayınız.  ",
            listOf(
                "Devam Et",
            ), listOf(0)),

        Question("Soru 25: Önceden hazırlanmaksızın bir toplantıda kalkıp konuşmak ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"),listOf(1, 2, 3, 4)),
        Question("Soru 26: Seyirci önünde hareket, gösteri ya da konuşma yapmak  ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"),listOf(1, 2, 3, 4)),
        Question("Soru 27: Dikkatleri üzerinde toplamak  ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"),listOf(1, 2, 3, 4)),
        Question("Soru 28: Romantik bir ilişki kurmak amacıyla birisiyle tanışmaya çalışmak  ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"), listOf(1, 2, 3, 4)),
        Question("Soru 29: Bir gruba önceden hazırlanmış sözlü bilgi sunmak ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"), listOf(1, 2, 3, 4)),
        Question("Soru 30: Başkaları içerdeyken bir odaya girmek ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"), listOf(1, 2, 3, 4)),
        Question("Soru 31: Kendisinden daha yetkili biriyle konuşmak  ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"), listOf(1, 2, 3, 4)),
        Question("Soru 32: Satın aldığı bir malı ödediği parayı geri almak üzere mağazaya iade etmek ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"),listOf(1, 2, 3, 4)),
        Question("Soru 33: Çok iyi tanımadığı birisine fikir ayrılığı veya hoşnutsuzluğun ifade edilmesi  ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"),listOf(1, 2, 3, 4)),
        Question("Soru 34: Gözlendiği sırada çalışmak ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"), listOf(1, 2, 3, 4)),
        Question("Soru 35: Çok iyi tanımadığı bir kişiyle yüz yüze konuşmak  ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"), listOf(1, 2, 3, 4)),
        Question("Soru 36: Bir eğlenceye gitmek  ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"), listOf(1, 2, 3, 4)),
        Question("Soru 37: Çok iyi tanımadığı birisinin gözlerinin içine doğrudan bakmak  ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"),listOf(1, 2, 3, 4)),
        Question("Soru 38: Yetenek, beceri ya da bilginin sınanması ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"),listOf(1, 2, 3, 4)),
        Question("Soru 39: Gözlendiği sırada yazı yazmak ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"), listOf(1, 2, 3, 4)),
        Question("Soru 40: Çok iyi tanımadığı bir kişiyle telefonla konuşmak  ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"), listOf(1, 2, 3, 4)),
        Question("Soru 41: Umumi yerlerde yemek yemek  ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"), listOf(1, 2, 3, 4)),
        Question("Soru 42: Evde misafir ağırlamak ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"), listOf(1, 2, 3, 4)),
        Question("Soru 43: Küçük bir grup faaliyetine katılmak  ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"), listOf(1, 2, 3, 4)),
        Question("Soru 44: Umumi yerlerde bir şeyler içmek ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"),listOf(1, 2, 3, 4)),
        Question("Soru 45: Umumi telefonları kullanmak  ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"),listOf(1, 2, 3, 4)),
        Question("Soru 46: Yabancılarla konuşmak  ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"), listOf(1, 2, 3, 4)),
        Question("Soru 47: Satış elemanının yoğun baskısına karşı koymak  ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"),listOf(1, 2, 3, 4)),
        Question("Soru 48:Umumi tuvalette idrar yapmak  ",
            listOf(
                "Kaçınma yok ya da çok ender",
                "Zaman zaman kaçınırım",
                "Çoğunlukla kaçınırım",
                "Her zaman kaçınırım"),listOf(1, 2, 3, 4)),

        )
    private val ozguvenSorulari = listOf(
        Question("Soru 1: Kendimi başarılı bir insan olarak görürüm. ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 2: Başkalarının yanında heyecanımı kontrol edebilirim.  ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 3: Seçimlerimde başkalarına bağımlı değilimdir.  ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 4: Yaşamdaki zorluklarla baş edebilirim.  ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 5: Benim için aşılamayacak sorun yoktur. ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 6: Başkalarının görüşlerine saygı gösteririm. ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 7: Problemlerimin üstesinden gelebileceğime inanırım. ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),            listOf(1, 2, 3, 4,5)),

        Question("Soru 8: Sosyal etkinliklere katılmaktan çekinmem. ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 9: Verdiğim kararların arkasında dururum.",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),            listOf(1, 2, 3, 4,5)),

        Question("Soru 10: Kendi kendime yetebileceğime inanırım.",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 11: Aktif birisi olduğumu düşünürüm. ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 12: Öz-eleştiri yapabilirim ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 13: Anlamadığım konularda başkalarına soru sorabilirim ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 14: Yeni girdiğim ortamlara uyum sağlarım.",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 15: Kendimle barışık bir insanım.",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 16: Gerektiğinde sonuna kadar hakkımı savunurum.",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),            listOf(1, 2, 3, 4,5)),

        Question("Soru 17: İstediğim şeyleri elde etmek için mücadele edebilirim.",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),            listOf(1, 2, 3, 4,5)),

        Question("Soru 18: Kendimi rahat bir şekilde ifade edebilirim ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 19: Kendimi ve başkalarını olduğu gibi kabul ederim. ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 20: Çevremde yeteri kadar güvenebileceğim insan vardır.",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),            listOf(1, 2, 3, 4,5)),

        Question("Soru 21: Sorumluluk almaktan çekinmem.",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 22: Diğer insanların eleştirilerini anlayışla karşılayabilirim",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 23: Sıkıntılı anlarımda bile olumlu düşünmeye çalışırım. ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 24: Ön plana çıkmaktan korkmam. ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),            listOf(1, 2, 3, 4,5)),

        Question("Soru 25: Başarısız olduğumda hemen pes etmem.",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),            listOf(1, 2, 3, 4,5)),

        Question("Soru 26: Başka insanlarla kolaylıkla iletişim kurabilirim.",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 27: Değerli birisi olduğuma inanırım.",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 28: Kolay arkadaş edinebilirim.",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),            listOf(1, 2, 3, 4,5)),

        Question("Soru 29: Düşüncelerimi ifade ederken başkalarından çekinmem.",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 30: Kolay karar verebilirim.",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),            listOf(1, 2, 3, 4,5)),

        Question("Soru 31: Sosyal bir insan olduğuma inanırım ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),

        Question("Soru 32: Kendimi severim.",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),            listOf(1, 2, 3, 4,5)),

        Question("Soru 33: Başka insanların övgülerini hak ettiğime inanırım. ",
            listOf("Hiçbir zaman",
                "Nadiren",
                "Genellikle",
                "Sık sık",
                "Her zaman"),             listOf(1, 2, 3, 4,5)),



        )
    private lateinit var database: FirebaseDatabase
    private val allTests = listOf(anksiyeteSorulari, okbSorulari, duygusalYemeSorulari, sosyalFobiSorulari, ozguvenSorulari)
    private val testTitles = listOf("Anksiyete Testi ", "OKB Testi", "Duygusal Yeme Testi", "Sosyal Fobi Testi", "Özgüven Testi")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ruhhalitest)

        dateTextView = findViewById(R.id.date_text)
        timeTextView = findViewById(R.id.time_text)
        questionTextView = findViewById(R.id.questionText)
        answerButtons = listOf(
            findViewById(R.id.answer1), findViewById(R.id.answer2),
            findViewById(R.id.answer3), findViewById(R.id.answer4)
        )
        questionContainer = findViewById(R.id.questionKutucugu)
        profileImage = findViewById(R.id.profile_image)
        database = FirebaseDatabase.getInstance()
        profileImage.setOnClickListener { view ->
            val popupMenu = PopupMenu(this@RuhHaliTestActivity, view, Gravity.END)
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


        val testNumberFromIntent = intent.getIntExtra("testNumber", -1)
        currentTestTitle = intent.getStringExtra("testTitle") ?: "Ruh Hali Testi"


        if (testNumberFromIntent != -1 && (testNumberFromIntent - 1) in allTests.indices) {
            currentTestIndex = testNumberFromIntent - 1
            startTestInternal()
        } else {
            Toast.makeText(this, "Geçersiz test numarası.", Toast.LENGTH_SHORT).show()
            Log.e("RuhHaliTest", "Geçersiz test numarası alındı: $testNumberFromIntent")
            finish()
        }
        updateDateTime()
    }

    private fun startTestInternal() {
        Log.d("RuhHaliTest", "${testTitles[currentTestIndex]} başlıyor...")
        currentQuestions = allTests[currentTestIndex]
        currentQuestionIndex = 0
        totalScore = 0
        userAnswers.clear()

        questionContainer.visibility = View.VISIBLE
        showQuestion(currentQuestionIndex)
        setupAnswerButtons()
    }


    private fun setupAnswerButtons() {
        answerButtons.forEach { button ->
            button.setOnClickListener {
                val answerIndex = answerButtons.indexOf(button)
                if (currentQuestionIndex < currentQuestions.size &&
                    answerIndex < currentQuestions[currentQuestionIndex].points.size) {

                    val pointsForAnswer = currentQuestions[currentQuestionIndex].points[answerIndex]
                    totalScore += pointsForAnswer
                    userAnswers.add(answerIndex)
                    Log.d("RuhHaliTest", "Soru ${currentQuestionIndex + 1}, Cevap Index: $answerIndex, Puan: $pointsForAnswer, Toplam Skor: $totalScore")

                    currentQuestionIndex++
                    if (currentQuestionIndex < currentQuestions.size) {
                        showQuestion(currentQuestionIndex)
                    } else {
                        Log.d("RuhHaliTest", "Test ${testTitles[currentTestIndex]} bitti. Toplam Skor: $totalScore")
                        finishSurvey(currentTestIndex, totalScore)
                    }
                } else {
                    Log.e("RuhHaliTest", "Geçersiz cevap indeksi veya soru dizini dışı. Soru: $currentQuestionIndex, Cevap: $answerIndex")
                    Toast.makeText(this, "Bir hata oluştu, lütfen tekrar deneyin.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun showQuestion(index: Int) {
        if (index < currentQuestions.size) {
            val question = currentQuestions[index]
            questionTextView.text = question.text
            answerButtons.forEachIndexed { i, button ->
                if (i < question.answers.size) {
                    button.text = question.answers[i]
                    button.visibility = View.VISIBLE
                } else {
                    button.visibility = View.GONE
                }
            }
        } else {
            Log.e("RuhHaliTest", "Soru indeksi dizi sınırları dışında: $index")
        }
    }

    private fun cikisYap() {
        auth.signOut()
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    private fun finishSurvey(testIndex: Int, finalScore: Int) {
        Log.i("RuhHaliTest", "finishSurvey çağrıldı. Test Index: $testIndex, Final Skor: $finalScore")
        if (userId == null) {
            Toast.makeText(this, "Sonuçlar kaydedilemedi: Kullanıcı ID'si yok.", Toast.LENGTH_LONG).show()
            Log.e("RuhHaliTest", "userId null, sonuçlar kaydedilemiyor.")
            finish()
            return
        }

        val testAdi = testTitles[testIndex]
        val testSonucuFirestore = hashMapOf<String, Any>(
            "score" to finalScore,
            "timestamp" to FieldValue.serverTimestamp()
        )

        var korkuKaygiSkoruForSave = -1
        var kacinmaSkoruForSave = -1
        var sosyalFobiToplamSkorForSave = finalScore

        if (testIndex == 3) {

            var calculatedKorkuKaygi = 0
            var calculatedKacinma = 0
            val sosyalFobiQuestions = allTests[3]


            if (userAnswers.size == sosyalFobiQuestions.size - 2) {
                for (i in 0..22) {
                    if (i < userAnswers.size && (i+1) < sosyalFobiQuestions.size && userAnswers[i] < sosyalFobiQuestions[i+1].points.size) {
                        calculatedKorkuKaygi += sosyalFobiQuestions[i+1].points[userAnswers[i]]
                    }
                }
                for (i in 23..45) {

                    if (i < userAnswers.size && (i+2) < sosyalFobiQuestions.size && userAnswers[i] < sosyalFobiQuestions[i+2].points.size) {
                        calculatedKacinma += sosyalFobiQuestions[i+2].points[userAnswers[i]]
                    }
                }
                korkuKaygiSkoruForSave = calculatedKorkuKaygi
                kacinmaSkoruForSave = calculatedKacinma

            } else {
                Log.e("RuhHaliTest", "Sosyal fobi için cevap sayısı (${userAnswers.size}) soru sayısıyla (${sosyalFobiQuestions.size-2}) eşleşmiyor!")
            }

            testSonucuFirestore["korkuKaygiSkoru"] = korkuKaygiSkoruForSave
            testSonucuFirestore["kacinmaSkoru"] = kacinmaSkoruForSave

        }

        val testsCollection = db.collection("testResults")
        testsCollection.document(userId)
            .collection(testAdi)
            .add(testSonucuFirestore)
            .addOnSuccessListener {
                Log.i("RuhHaliTest", "$testAdi sonucu Firestore'a başarıyla kaydedildi.")
                saveTestCompletionToSharedPreferences(testIndex, finalScore, korkuKaygiSkoruForSave, kacinmaSkoruForSave)
                showResultDialogAfterSave(testIndex, finalScore, testSonucuFirestore)
            }
            .addOnFailureListener { e ->
                Log.e("RuhHaliTest", "Sonuç Firestore'a kaydedilirken hata: ${e.message}", e)
                Toast.makeText(this, "Sonuç kaydedilemedi: ${e.message}", Toast.LENGTH_LONG).show()
                finish()
            }
    }

    private fun saveTestCompletionToSharedPreferences(testIndex: Int, score: Int, korkuSkor: Int, kacinmaSkor: Int) {
        if (userId == null) return

        val calendar = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
        }
        val currentYear = calendar.get(Calendar.YEAR)
        val currentWeek = calendar.get(Calendar.WEEK_OF_YEAR)
        val sharedPref = getSharedPreferences("WeeklyCheck_$userId", MODE_PRIVATE)
        val editor = sharedPref.edit()
        val testIdSuffix = getTestIdSuffix(testIndex)

        Log.i("RuhHaliSave", "SharedPreferences'e kaydediliyor: Test=$testIdSuffix, Yıl=$currentYear, Hafta=$currentWeek, Skor=$score")

        editor.putInt("last_taken_year_$testIdSuffix", currentYear)
        editor.putInt("last_taken_week_$testIdSuffix", currentWeek)
        editor.putInt("last_score_$testIdSuffix", score)

        if (testIndex == 3) {
            editor.putInt("last_score_sosyal_fobi_korku", korkuSkor)
            editor.putInt("last_score_sosyal_fobi_kacinma", kacinmaSkor)

            Log.i("RuhHaliSave", "Sosyal Fobi alt skorları: Korku=$korkuSkor, Kaçınma=$kacinmaSkor")
        }
        editor.apply()
    }

    private fun showResultDialogAfterSave(testIndex: Int, score: Int, firestoreResultData: Map<String, Any>) {
        val testAdi = testTitles[testIndex]
        lifecycleScope.launch {
            val sonucYorumu: String
            var displayMessageDetails = ""

            if (testIndex == 3) {
                val korkuKaygiSkoru = (firestoreResultData["korkuKaygiSkoru"] as? Number)?.toInt() ?: -1
                val kacinmaSkoru = (firestoreResultData["kacinmaSkoru"] as? Number)?.toInt() ?: -1

                val korkuKaygiYorumu = when (korkuKaygiSkoru) {
                    -1 -> "Değerlendirilmedi"; in 0..23 -> "Düşük düzeyde korku/kaygı.";
                    in 24..47 -> "Orta düzeyde korku/kaygı."; else -> "Yüksek düzeyde korku/kaygı."
                }
                val kacinmaYorumu = when (kacinmaSkoru) {
                    -1 -> "Değerlendirilmedi"; in 0..23 -> "Düşük düzeyde kaçınma.";
                    in 24..47 -> "Orta düzeyde kaçınma."; else -> "Yüksek düzeyde kaçınma."
                }
                val toplamYorum = when (score) {
                    -1 -> "Değerlendirilmedi"; in 0..54 -> "Sosyal kaygı yok veya çok düşük.";
                    in 55..65 -> "Hafif düzeyde sosyal kaygı."; in 66..80 -> "Belirgin düzeyde sosyal kaygı.";
                    in 81..95 -> "Yüksek düzeyde sosyal kaygı."; else -> "Çok şiddetli düzeyde sosyal kaygı."
                }
                sonucYorumu = "Toplam: $toplamYorum, Korku/Kaygı: $korkuKaygiYorumu, Kaçınma: $kacinmaYorumu"
                displayMessageDetails = "Toplam Puan: $score ($toplamYorum)\n" +
                        "Korku/Kaygı Düzeyi: ${if(korkuKaygiSkoru != -1) korkuKaygiSkoru else "N/A"} ($korkuKaygiYorumu)\n" +
                        "Kaçınma Düzeyi: ${if(kacinmaSkoru != -1) kacinmaSkoru else "N/A"} ($kacinmaYorumu)"
            } else {
                sonucYorumu = getResultCommentForOtherTests(testIndex, score)
                displayMessageDetails = "Sonuç: $score\nDeğerlendirme: $sonucYorumu"
            }

            val aiYorumu = getAIComment(testAdi, sonucYorumu)
            val finalMessage = "$displayMessageDetails\n\nYapay Zeka Yorumu:\n$aiYorumu"

            AlertDialog.Builder(this@RuhHaliTestActivity).apply {
                setTitle("$testAdi Sonucunuz")
                setMessage(finalMessage)
                setPositiveButton("Tamam") { dialog, _ ->
                    dialog.dismiss()
                    val intent = Intent(this@RuhHaliTestActivity, RuhHaliActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    startActivity(intent)
                    finish()
                }
                setCancelable(false)
                show()
            }
        }
    }

    private fun getResultCommentForOtherTests(testIndex: Int, score: Int): String {
        return when (testIndex) {
            0 -> when (score) { in 0..8 -> "Anksiyete Düzeyiniz Yok"; in 9..15 -> "Hafif Anksiyete"; in 16..25 -> "Orta Anksiyete"; else -> "Yüksek Anksiyete" }
            1 -> when (score) { in 0..12 -> "Düşük Olasılık"; in 13..17 -> "Hafif Düzeyde Olasılık"; in 18..22 -> "Orta Düzeyde Olasılık"; else -> "Yüksek Olasılık" }
            2 -> when (score) { in 30..59 -> "Düşük Olasılık"; in 60..89 -> "Orta Düzeyde Olasılık"; in 90..119 -> "Yüksek Düzeyde Olasılık"; else -> "Çok Yüksek Olasılık" }
            4 -> when (score) { in 33..66 -> "Düşük Olasılık"; in 67..99 -> "Orta az Düzeyde Olasılık"; in 100..132 -> "Orta Düzeyde Olasılık"; else -> "Yüksek Olasılık" }
            else -> "Sonuç değerlendirmesi bulunmuyor"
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