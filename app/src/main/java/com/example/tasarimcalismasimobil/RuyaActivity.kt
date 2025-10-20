package com.example.tasarimcalismasimobil

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import com.example.tasarimcalismasimobil.BuildConfig
class RuyaActivity : AppCompatActivity() {
    private lateinit var profileImage: ImageView
    private val auth = FirebaseAuth.getInstance()
    private val userId: String? by lazy { auth.currentUser?.uid }
    private lateinit var recyclerView: RecyclerView
    private lateinit var messageAdapter: MessageAdapter
    private val messages = mutableListOf<Message>()
    private lateinit var dateTextView: TextView
    private lateinit var timeTextView: TextView
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var database: FirebaseDatabase
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ruya)
        database = FirebaseDatabase.getInstance()

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.activity_ruya)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        dateTextView = findViewById(R.id.date_text)
        timeTextView = findViewById(R.id.time_text)
        val eTPrompt = findViewById<EditText>(R.id.eTPrompt)
        val btnSubmit = findViewById<Button>(R.id.btnSubmit)
        profileImage = findViewById(R.id.profile_image)

        recyclerView = findViewById(R.id.rvMessages)
        messageAdapter = MessageAdapter(messages)

        val linearLayoutManager = LinearLayoutManager(this)
        linearLayoutManager.stackFromEnd = true
        recyclerView.layoutManager = linearLayoutManager
        recyclerView.adapter = messageAdapter


        profileImage.setOnClickListener { view ->
            val popupMenu = PopupMenu(this@RuyaActivity, view, Gravity.END)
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

        val generativeModel = GenerativeModel(
            modelName = "gemini-2.5-flash",
            apiKey = BuildConfig.GEMINI_API_KEY
        )

        btnSubmit.setOnClickListener {
            val prompt = eTPrompt.text.toString()
            if (prompt.isNotBlank()) {
                messages.add(Message(prompt, true))
                messageAdapter.notifyItemInserted(messages.size - 1)
                recyclerView.scrollToPosition(messages.size - 1)
                eTPrompt.text.clear()

                CoroutineScope(Dispatchers.Main).launch {
                    val response = try {
                        withContext(Dispatchers.IO) {
                            generativeModel.generateContent(
                                content {
                                    text(prompt)
                                }
                            )
                        }
                    } catch (e: Exception) {
                        Log.e("GeminiError", "API çağrısı hatası:", e)
                        null
                    }


                    messages.add(Message(response?.text ?: "Yanıt alınamadı veya bir hata oluştu.", false))
                    messageAdapter.notifyItemInserted(messages.size - 1)
                    recyclerView.scrollToPosition(messages.size - 1)
                }
            }
        }

        val button1 = findViewById<Button>(R.id.button1)
        val button2 = findViewById<Button>(R.id.button2)
        val button3 = findViewById<Button>(R.id.button3)
        val button4 = findViewById<Button>(R.id.button4)

        button1.setOnClickListener { startActivity(Intent(this, RuhHaliActivity::class.java)) }
        button2.setOnClickListener { startActivity(Intent(this, GelisimActivity::class.java)) }
        button3.setOnClickListener { startActivity(Intent(this, TakvimActivity::class.java)) }
        button4.setOnClickListener { startActivity(Intent(this, EtkinliklerActivity::class.java)) }
    }

    private fun updateDateTime() {
        val runnable = object : Runnable {
            override fun run() {
                val currentDate = SimpleDateFormat("dd MMMM yyyy", Locale("tr", "TR"))
                val currentTime = SimpleDateFormat("HH:mm:ss", Locale("tr", "TR"))

                try {
                    if (::dateTextView.isInitialized) dateTextView.text = currentDate.format(Date())
                    if (::timeTextView.isInitialized) timeTextView.text = currentTime.format(Date())
                } catch (e: Exception) {

                }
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
    }


}