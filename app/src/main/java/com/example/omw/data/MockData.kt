package com.example.omw.data

import com.example.omw.model.*

// Tüm sahte veriler burada
object MockData {
    const val CODE = "482915"
    const val ELIF = "elif.kaya@std.yeditepe.edu.tr"
    const val MERT = "mert@std.yeditepe.edu.tr"

    val users = listOf(
        User("Elif Kaya", ELIF, "12345678", verified = true),
        User("Mert A.", MERT, "12345678", verified = true)
    )

    val requests = listOf(
        DeliveryRequest(1, Category.MARKET, "2 packs of instant noodles, 1 iced tea",
            "Dormitory B entrance", "Tomorrow, 10:00", Speed.STANDARD, MERT),
        DeliveryRequest(2, Category.STATIONERY, "1 A3 sketch pad, 2 pencils, 1 eraser",
            "Fine Arts Faculty entrance", "ASAP", Speed.URGENT, MERT)
    )
}
