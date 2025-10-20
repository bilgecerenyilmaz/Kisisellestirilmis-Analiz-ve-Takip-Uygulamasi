
package com.example.tasarimcalismasimobil

data class Event(
    val id: String? = null,
    val userId: String? = null,
    val date: String? = null,
    val time: String? = null,
    val title: String? = null,
    val description: String? = null,
    var progress: Int = 0,
    val timestamp: Long? = null
)