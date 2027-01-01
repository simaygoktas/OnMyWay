package com.example.omw.data

import com.example.omw.model.*

// Sahte veritabanı: uygulama kapanınca sıfırlanır
object Repository {
    private val users = MockData.users.toMutableList()
    private val requests = MockData.requests.toMutableList()
    private val messages = mutableListOf<Message>()
    private val notifications = mutableListOf<AppNotification>()
    private val reports = mutableListOf<Report>()

    // Kullanıcılar
    fun findUser(email: String, password: String) =
        users.find { it.email == email && it.password == password }

    fun addUser(user: User): Boolean {
        if (user.name.isBlank() || user.password.isBlank()) return false
        val domain = "@std.yeditepe.edu.tr"
        if (!user.email.endsWith(domain) || user.email.length == domain.length) return false
        if (users.any { it.email == user.email }) return false
        users.add(user)
        return true
    }

    fun updateUser(email: String, change: (User) -> User) {
        val i = users.indexOfFirst { it.email == email }
        if (i != -1) users[i] = change(users[i])
    }

    // İstekler
    fun getRequests() = requests.toList()

    fun add(category: Category, items: String, dropOff: String, time: String, speed: Speed, email: String) {
        requests.add(DeliveryRequest(requests.size + 1, category, items, dropOff, time, speed, email))
    }

    fun update(id: Int, change: (DeliveryRequest) -> DeliveryRequest) {
        val i = requests.indexOfFirst { it.id == id }
        if (i != -1) requests[i] = change(requests[i])
    }

    // Mesajlar, bildirimler, raporlar
    fun getMessages() = messages.toList()
    fun addMessage(message: Message) { messages.add(message) }

    fun getNotifications() = notifications.toList()
    fun notify(toEmail: String, text: String) {
        notifications.add(AppNotification(notifications.size + 1, toEmail, text))
    }
    fun markAllRead(email: String) {
        notifications.replaceAll { if (it.toEmail == email) it.copy(read = true) else it }
    }

    fun addReport(requestId: Int, email: String, reason: String) {
        reports.add(Report(reports.size + 1, requestId, email, reason))
    }
    fun removeUser(email: String) { users.removeAll { it.email == email } }
}