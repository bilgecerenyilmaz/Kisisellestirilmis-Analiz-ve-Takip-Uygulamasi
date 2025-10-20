package com.example.tasarimcalismasimobil

import android.app.AlertDialog
import android.content.Context
import android.util.Log
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener



object ProfilAyari {


    fun showProfilDuzenleDialog(context: Context, auth: FirebaseAuth, database: FirebaseDatabase) {
        val builder = AlertDialog.Builder(context)
        val inflater = LayoutInflater.from(context)
        val dialogView = inflater.inflate(R.layout.activity_profil_duzenle, null)
        builder.setView(dialogView)

        val editTextFullName = dialogView.findViewById<EditText>(R.id.editTextFullNameDialog)
        val editTextUsername = dialogView.findViewById<EditText>(R.id.editTextUsernameDialog)
        val editTextDateOfBirth = dialogView.findViewById<EditText>(R.id.editTextDateOfBirthDialog)

        val currentUser = auth.currentUser
        val userId = currentUser?.uid

        currentUser?.let { user ->
            editTextFullName.setText(user.displayName)
            if (userId != null) {
                val userDbRef = database.getReference("kullanicilar").child(userId)
                userDbRef.addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {

                        val userProfile = snapshot.getValue(KayitOlActivity.UserProfile::class.java)
                        userProfile?.let {
                            editTextUsername.setText(it.username ?: user.email)
                            editTextDateOfBirth.setText(it.dateOfBirth)
                        } ?: run {
                            editTextUsername.setText(user.email)
                            Log.w("ProfileUtils", "Realtime DB'de kullanıcı profili bulunamadı.")
                        }
                    }

                    override fun onCancelled(error: DatabaseError) {
                        Log.w("ProfileUtils", "Kullanıcı bilgileri çekilemedi.", error.toException())
                        Toast.makeText(context, "Kullanıcı bilgileri yüklenirken hata oluştu.", Toast.LENGTH_SHORT).show()
                        editTextUsername.setText(user.email)
                    }
                })
            } else {
                editTextUsername.setText(user.email)
            }
        }

        builder.setPositiveButton("Kaydet") { dialog, _ ->
            val yeniFullName = editTextFullName.text.toString().trim()
            val yeniDateOfBirth = editTextDateOfBirth.text.toString().trim()

            if (yeniFullName.isEmpty() || yeniDateOfBirth.isEmpty()) {
                Toast.makeText(context, "Ad Soyad ve Doğum Tarihi boş bırakılamaz.", Toast.LENGTH_SHORT).show()
            } else {
                guncelleKullaniciBilgileri(context, database, currentUser, yeniFullName, yeniDateOfBirth)
                dialog.dismiss()
            }
        }

        builder.setNegativeButton("İptal") { dialog, _ ->
            dialog.dismiss()
        }

        val alertDialog = builder.create()
        alertDialog.show()
    }

    private fun guncelleKullaniciBilgileri(
        context: Context,
        database: FirebaseDatabase,
        firebaseUser: FirebaseUser?,
        yeniFullName: String,
        yeniDateOfBirth: String
    ) {
        if (firebaseUser == null) {
            Toast.makeText(context, "Kullanıcı bilgileri güncellenemedi (oturum hatası).", Toast.LENGTH_SHORT).show()
            return
        }
        val userId = firebaseUser.uid

        val profileUpdates = UserProfileChangeRequest.Builder()
            .setDisplayName(yeniFullName)
            .build()

        firebaseUser.updateProfile(profileUpdates)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d("ProfileUtils", "Auth displayName güncellendi.")
                } else {
                    Log.w("ProfileUtils", "Auth displayName güncellenemedi.", task.exception)
                    Toast.makeText(context, "Ad Soyad güncellenirken bir hata oluştu.", Toast.LENGTH_SHORT).show()
                }
            }

        val userProfileData = HashMap<String, Any?>()
        userProfileData["fullName"] = yeniFullName
        userProfileData["dateOfBirth"] = yeniDateOfBirth

        val dbRefKullanicilar = database.getReference("kullanicilar")
        dbRefKullanicilar.child(userId).updateChildren(userProfileData)
            .addOnSuccessListener {
                Log.d("ProfileUtils", "Realtime DB güncellendi.")
                Toast.makeText(context, "Profil bilgileri başarıyla güncellendi.", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Log.e("ProfileUtils", "Realtime DB güncellenemedi.", e)
                Toast.makeText(context, "Ek profil bilgileri güncellenirken bir hata oluştu.", Toast.LENGTH_SHORT).show()
            }
    }
}