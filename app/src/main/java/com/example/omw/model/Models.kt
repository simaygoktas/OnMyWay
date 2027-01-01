package com.example.omw.model

enum class Category { MARKET, STATIONERY, CARGO }

enum class Speed(val fee: Int) { STANDARD(50), URGENT(80) }

enum class Status { WAITING, ACCEPTED, PICKED_UP, ON_THE_WAY, AWAITING_HANDOFF, COMPLETED, CANCELLED }

enum class PaymentStatus { UNPAID, SENT, CONFIRMED }

val dropOffPoints = listOf(
    "Dormitory A entrance", "Dormitory B entrance", "Fine Arts Faculty entrance",
    "Engineering Faculty entrance", "Library entrance", "Main gate security point"
)

data class User(val name: String, val email: String, val password: String, val verified: Boolean = false)

data class Rating(val stars: Int, val tags: List<String> = emptyList(), val comment: String = "")

data class DeliveryRequest(
    val id: Int,
    val category: Category,
    val items: String,
    val dropOff: String,
    val time: String,
    val speed: Speed,
    val requesterEmail: String,
    val delivererEmail: String? = null,
    val status: Status = Status.WAITING,
    val paymentStatus: PaymentStatus = PaymentStatus.UNPAID,
    val productTotal: Int? = null,
    val receiptAdded: Boolean = false,
    val delivererRating: Rating? = null,  // isteyenin teslim edene verdiği puan
    val requesterRating: Rating? = null   // teslim edenin isteyene verdiği puan
)

data class Message(val requestId: Int, val senderEmail: String, val text: String)

data class AppNotification(val id: Int, val toEmail: String, val text: String, val read: Boolean = false)

data class Report(val id: Int, val requestId: Int, val reporterEmail: String, val reason: String)

