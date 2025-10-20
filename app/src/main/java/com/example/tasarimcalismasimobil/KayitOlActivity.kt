package com.example.tasarimcalismasimobil

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.database.FirebaseDatabase

class KayitOlActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var database: FirebaseDatabase

    private lateinit var fullNameInput: EditText
    private lateinit var dobInput: EditText
    private lateinit var usernameInputForRegister: EditText
    private lateinit var emailInputForRegister: EditText
    private lateinit var passwordInputForRegister: EditText
    private lateinit var registerBtn: Button

    data class UserProfile(
        val fullName: String? = null,
        val email: String? = null,
        val dateOfBirth: String? = null,
        val username: String? = null
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_kayitol)

        val geriButonu = findViewById<ImageButton>(R.id.imageButtonGeriKayitOl)
        geriButonu.setOnClickListener {
            finish()

        }


        auth = FirebaseAuth.getInstance()
        database = FirebaseDatabase.getInstance()

        fullNameInput = findViewById(R.id.full_name_input)
        dobInput = findViewById(R.id.dob_input)
        usernameInputForRegister = findViewById(R.id.username_input_register)
        emailInputForRegister = findViewById(R.id.email_input_register)
        passwordInputForRegister = findViewById(R.id.password_input_register)
        registerBtn = findViewById(R.id.register_btn)

        registerBtn.setOnClickListener {
            val fullName = fullNameInput.text.toString().trim()
            val dateOfBirth = dobInput.text.toString().trim()
            val username = usernameInputForRegister.text.toString().trim()
            val email = emailInputForRegister.text.toString().trim()
            val password = passwordInputForRegister.text.toString().trim()

            if (fullName.isEmpty() || dateOfBirth.isEmpty() || username.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Lütfen tüm alanları doldurun", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        Log.d("Register", "Kullanıcı e-posta ile başarıyla oluşturuldu: $email")
                        val firebaseUser = auth.currentUser

                        val profileUpdates = UserProfileChangeRequest.Builder()
                            .setDisplayName(fullName)
                            .build()

                        firebaseUser?.updateProfile(profileUpdates)
                            ?.addOnCompleteListener { profileTask ->
                                if (profileTask.isSuccessful) {
                                    Log.d("Register", "Auth profili displayName ile güncellendi: $fullName")
                                } else {
                                    Log.w("Register", "Auth profili güncellenemedi.", profileTask.exception)
                                }
                                saveUserToDatabase(firebaseUser, fullName, email, dateOfBirth, username)
                            }
                    } else {
                        Log.w("Register", "Kayıt başarısız", task.exception)
                        Toast.makeText(this, "Kayıt başarısız: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                    }
                }
        }
    }

    private fun saveUserToDatabase(firebaseUser: FirebaseUser?, fullName: String, email: String, dateOfBirth: String, username: String) {
        firebaseUser?.uid?.let { userId ->
            val userProfile = UserProfile(
                fullName = fullName,
                email = email,
                dateOfBirth = dateOfBirth,
                username = username
            )

            database.getReference("kullanicilar").child(userId).setValue(userProfile)
                .addOnSuccessListener {
                    Log.d("Register", "Kullanıcı bilgileri Realtime Database'e başarıyla kaydedildi.")
                    Toast.makeText(this, "Kayıt başarılı!", Toast.LENGTH_SHORT).show()

                    val intent = Intent(this, WelcomeActivity::class.java)
                    intent.putExtra("USER_DISPLAY_NAME", fullName)
                    startActivity(intent)
                    finishAffinity()
                }
                .addOnFailureListener { e ->
                    Log.e("Register", "Kullanıcı bilgileri Realtime Database'e kaydedilemedi.", e)
                    Toast.makeText(this, "Kayıt başarılı, ancak ek bilgiler kaydedilemedi.", Toast.LENGTH_LONG).show()
                    val intent = Intent(this, WelcomeActivity::class.java)
                    intent.putExtra("USER_DISPLAY_NAME", fullName)
                    startActivity(intent)
                    finishAffinity()
                }
        } ?: run {
            Log.e("Register", "Kullanıcı UID alınamadı, veritabanına kayıt yapılamadı.")
            Toast.makeText(this, "Kayıt sırasında bir sorun oluştu (UID alınamadı).", Toast.LENGTH_LONG).show()
        }
    }
}