package com.example.tasarimcalismasimobil
import android.content.Context
import java.util.*

class QuestionTestTarihi {
    private val PREFS_NAME = "test_preferences"
    private val KEY_LAST_TEST_DATE = "last_test_date"
    private val KEY_TEST_COMPLETED = "test_completed"
    fun saveLastTestDate(context: Context, dateInMillis: Long) {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        editor.putLong(KEY_LAST_TEST_DATE, dateInMillis)
        editor.putLong(KEY_LAST_TEST_DATE, dateInMillis)
        editor.apply()
    }

    fun getLastTestDate(context: Context): Long {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return sharedPreferences.getLong(KEY_LAST_TEST_DATE, 0L)
    }
    fun setTestCompleted(context: Context) {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = sharedPreferences.edit()
        editor.putBoolean(KEY_TEST_COMPLETED, true)
        editor.apply()
    }

    fun isTestCompleted(context: Context): Boolean {
        val sharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return sharedPreferences.getBoolean(KEY_TEST_COMPLETED, false)
    }
}

