package com.example.tasarimcalismasimobil

import android.app.AlertDialog
import android.content.Context
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.database.DatabaseReference
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class EtkinlikAdapter(
    private val etkinlikListesi: MutableList<Event>,
    private val databaseRef: DatabaseReference,
    private val userId: String
) : RecyclerView.Adapter<EtkinlikAdapter.EtkinlikViewHolder>() {

    private lateinit var context: Context

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EtkinlikViewHolder {
        context = parent.context
        val itemView = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_etkinlik, parent, false)
        return EtkinlikViewHolder(itemView)
    }

    override fun onBindViewHolder(holder: EtkinlikViewHolder, position: Int) {
        val guncelEtkinlik = etkinlikListesi[position]
        holder.bind(guncelEtkinlik)
    }

    override fun getItemCount() = etkinlikListesi.size

    fun submitList(newEvents: List<Event>) {
        etkinlikListesi.clear()
        etkinlikListesi.addAll(newEvents)
        notifyDataSetChanged()
    }

    inner class EtkinlikViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val titleTextView: TextView = itemView.findViewById(R.id.textViewEventItemTitle)
        private val dateTextView: TextView = itemView.findViewById(R.id.textViewEventItemDate)
        private val timeTextView: TextView = itemView.findViewById(R.id.textViewEventItemTime)
        private val descriptionTextView: TextView = itemView.findViewById(R.id.textViewEventItemDescription)
        private val progressSeekBar: SeekBar = itemView.findViewById(R.id.seekBarEventProgress)
        private val progressPercentageTextView: TextView = itemView.findViewById(R.id.textViewProgressPercentage)
        private val deleteButton: ImageButton = itemView.findViewById(R.id.imageButtonDeleteEvent)

        fun bind(event: Event) {
            titleTextView.text = event.title ?: "Başlık Yok"
            dateTextView.text = "Tarih: ${event.date ?: "Bilinmiyor"}"
            timeTextView.text = "Saat: ${event.time ?: "Bilinmiyor"}"

            if (!event.description.isNullOrEmpty()) {
                descriptionTextView.text = event.description
                descriptionTextView.visibility = View.VISIBLE
            } else {
                descriptionTextView.visibility = View.GONE
            }

            progressSeekBar.progress = event.progress
            progressPercentageTextView.text = "${event.progress}%"

            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val bugununTarihiString = sdf.format(Date())

            val todayCal = Calendar.getInstance().apply {
                time = sdf.parse(bugununTarihiString)!!
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            var eventCal: Calendar? = null
            event.date?.let { dateString ->
                try {
                    sdf.parse(dateString)?.let { parsedDate ->
                        eventCal = Calendar.getInstance().apply {
                            time = parsedDate
                            set(Calendar.HOUR_OF_DAY, 0)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                    }
                } catch (e: Exception) {
                    Log.e("EtkinlikAdapter_Bind", "Tarih parse edilemedi: $dateString", e)
                }
            }

            Log.d("EtkinlikAdapter_Bind", "Etkinlik ID: ${event.id}, Etkinlik Tarihi: ${event.date}, Bugün: $bugununTarihiString")

            if (event.date == bugununTarihiString) {
                progressSeekBar.isEnabled = true
                Log.d("EtkinlikAdapter_Bind", "SeekBar ETKİNLEŞTİRİLDİ - Etkinlik: ${event.title}")
            } else {
                progressSeekBar.isEnabled = false
                Log.d("EtkinlikAdapter_Bind", "SeekBar DEVRE DIŞI BIRAKILDI - Etkinlik: ${event.title}")
            }

            if (eventCal != null && eventCal!!.after(todayCal)) {
                deleteButton.visibility = View.VISIBLE
                deleteButton.isEnabled = true
                deleteButton.alpha = 1.0f
                Log.d("EtkinlikAdapter_Bind", "Silme Butonu GÖRÜNÜR VE ETKİN (Gelecek) - Etkinlik: ${event.title}")
            } else {
                deleteButton.visibility = View.GONE
                Log.d("EtkinlikAdapter_Bind", "Silme Butonu GİZLENDİ/DEVRE DIŞI (Bugün/Geçmiş/Hata) - Etkinlik: ${event.title}")
            }

            progressSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser && progressSeekBar.isEnabled) {
                        progressPercentageTextView.text = "$progress%"
                    }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    if (progressSeekBar.isEnabled) {
                        val newProgress = seekBar?.progress ?: event.progress
                        event.id?.let { eventId ->
                            Log.d("EtkinlikAdapter_Bind", "Firebase'e yazılıyor: Kullanıcı: $userId, Etkinlik ID: $eventId, Yeni Progress: $newProgress")
                            databaseRef.child(userId).child(eventId).child("progress").setValue(newProgress)
                                .addOnSuccessListener {
                                    Log.d("EtkinlikAdapter_Bind", "Progress başarıyla güncellendi.")
                                }
                                .addOnFailureListener { e ->
                                    Log.e("EtkinlikAdapter_Bind", "Firebase progress güncelleme hatası: ${e.message}")
                                }
                        }
                    } else {
                        Log.d("EtkinlikAdapter_Bind", "SeekBar devre dışı, Firebase'e yazılmadı. Etkinlik: ${event.title}")
                    }
                }
            })

            deleteButton.setOnClickListener {
                if (deleteButton.isEnabled) {
                    showDeleteConfirmationDialog(event)
                }
            }
        }

        private fun showDeleteConfirmationDialog(event: Event) {
            AlertDialog.Builder(context)
                .setTitle("Etkinliği Sil")
                .setMessage("'${event.title ?: "Bu etkinlik"}' silinsin mi?")
                .setPositiveButton("Sil") { dialog, _ ->
                    deleteEventFromFirebase(event)
                    dialog.dismiss()
                }
                .setNegativeButton("İptal", null)
                .setIcon(android.R.drawable.ic_dialog_alert)
                .show()
        }

        private fun deleteEventFromFirebase(event: Event) {
            event.id?.let { eventId ->
                if (userId.isNotEmpty()) {
                    Log.d("EtkinlikAdapter_Delete", "Firebase'den siliniyor: Kullanıcı: $userId, Etkinlik ID: $eventId")
                    databaseRef.child(userId).child(eventId).removeValue()
                        .addOnSuccessListener {
                            Toast.makeText(context, "'${event.title ?: "Etkinlik"}' silindi.", Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(context, "Silme hatası: ${e.message}", Toast.LENGTH_LONG).show()
                            Log.e("EtkinlikAdapter_Delete", "Firebase silme hatası: ${e.message}", e)
                        }
                } else {
                    Toast.makeText(context, "Kullanıcı ID bulunamadı, silinemiyor.", Toast.LENGTH_SHORT).show()
                    Log.e("EtkinlikAdapter_Delete", "Kullanıcı ID boş, etkinlik silinemiyor: $eventId")
                }
            } ?: run {
                Toast.makeText(context, "Etkinlik ID bulunamadı, silinemiyor.", Toast.LENGTH_SHORT).show()
                Log.e("EtkinlikAdapter_Delete", "Etkinlik ID null, silinemiyor.")
            }
        }
    }
}