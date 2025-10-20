package com.example.tasarimcalismasimobil

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class WelcomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_hosgeldiniz)

        val welcomeMessageTextView = findViewById<TextView>(R.id.welcomeMessageTextView)
        val usernameTextView = findViewById<TextView>(R.id.usernameTextView)

        var displayNameToShow: String? = null

        val passedName = intent.getStringExtra("USER_DISPLAY_NAME")
        if (!passedName.isNullOrEmpty()) {
            displayNameToShow = passedName
        } else {
            val currentUser = FirebaseAuth.getInstance().currentUser
            if (!currentUser?.displayName.isNullOrEmpty()) {
                displayNameToShow = currentUser?.displayName
            } else if (!currentUser?.email.isNullOrEmpty()) {
                displayNameToShow = currentUser?.email
            }
        }

        if (!displayNameToShow.isNullOrEmpty()) {
            usernameTextView.text = displayNameToShow
        } else {
            welcomeMessageTextView.text = "Hoş Geldiniz!"
            usernameTextView.text = "Değerli Kullanıcımız"
        }

        Handler(Looper.getMainLooper()).postDelayed({
            val nextIntent = Intent(this, TakvimActivity::class.java)

            nextIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(nextIntent)
            finish()
        }, 4000)
    }
}