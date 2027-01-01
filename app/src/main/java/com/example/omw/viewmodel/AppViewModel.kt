package com.example.omw.viewmodel


import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import com.example.omw.data.MockData
import com.example.omw.data.Repository
import com.example.omw.model.*

class AppViewModel : ViewModel() {
    var currentUser by mutableStateOf<User?>(null)
        private set
    var requests by mutableStateOf(Repository.getRequests())
        private set
    var messages by mutableStateOf(Repository.getMessages())
        private set
    var notifications by mutableStateOf(Repository.getNotifications())
        private set
    var darkMode by mutableStateOf(false)
    private var pendingEmail: String? = null

    // Kayıt ve giriş
    private fun clean(email: String) = email.trim().lowercase()

    fun register(name: String, email: String, password: String): Boolean {
        val mail = clean(email)
        val ok = Repository.addUser(User(name.trim(), mail, password))
        if (ok) pendingEmail = mail
        return ok
    }

    fun verify(code: String): Boolean {
        val mail = pendingEmail ?: return false
        if (code != MockData.CODE) return false
        Repository.updateUser(mail) { it.copy(verified = true) }
        return true
    }

    fun login(email: String, password: String): Boolean {
        currentUser = Repository.findUser(clean(email), password)?.takeIf { it.verified }
        return currentUser != null
    }

    fun logout() { currentUser = null }

    fun changePassword(old: String, new: String): Boolean {
        val user = currentUser ?: return false
        if (user.password != old || new.isBlank()) return false
        Repository.updateUser(user.email) { it.copy(password = new) }
        currentUser = user.copy(password = new)
        return true
    }

    // Listeler
    fun available() = requests.filter {
        it.status == Status.WAITING && it.requesterEmail != currentUser?.email
    }
    fun myRequests() = requests.filter { it.requesterEmail == currentUser?.email }
    fun myDeliveries() = requests.filter {
        currentUser != null && it.delivererEmail == currentUser?.email
    }

    // İstek oluşturan
    fun createRequest(category: Category, items: String, dropOff: String, time: String, speed: Speed): Boolean {
        val user = currentUser ?: return false
        if (items.isBlank() || dropOff.isBlank() || time.isBlank()) return false
        Repository.add(category, items, dropOff, time, speed, user.email)
        refresh()
        return true
    }

    fun cancel(id: Int) = change(id) {
        if (isRequester(it) && it.status == Status.WAITING) it.copy(status = Status.CANCELLED) else it
    }

    // Teslim eden
    fun accept(id: Int) {
        val email = currentUser?.email ?: return
        change(id) {
            if (it.status == Status.WAITING && it.requesterEmail != email)
                it.copy(delivererEmail = email, status = Status.ACCEPTED)
            else it
        }
    }

    // Ödeme (sahte) ve fiş
    fun setProductTotal(id: Int, total: Int) = change(id) {
        if (isDeliverer(it) && it.status == Status.ACCEPTED &&
            it.paymentStatus == PaymentStatus.UNPAID && total > 0)
            it.copy(productTotal = total) else it
    }

    fun sendPayment(id: Int) = change(id) {
        if (isRequester(it) && it.status == Status.ACCEPTED && it.productTotal != null &&
            it.paymentStatus == PaymentStatus.UNPAID)
            it.copy(paymentStatus = PaymentStatus.SENT) else it
    }

    fun confirmPayment(id: Int) = change(id) {
        if (isDeliverer(it) && it.paymentStatus == PaymentStatus.SENT)
            it.copy(paymentStatus = PaymentStatus.CONFIRMED) else it
    }

    fun addReceipt(id: Int) = change(id) {
        if (isDeliverer(it) && it.status == Status.ACCEPTED &&
            it.paymentStatus == PaymentStatus.CONFIRMED)
            it.copy(receiptAdded = true) else it
    }

    fun nextStatus(id: Int) = change(id) {
        if (!isDeliverer(it)) it
        else when (it.status) {
            Status.ACCEPTED ->
                if (it.receiptAdded) it.copy(status = Status.PICKED_UP) else it
            Status.PICKED_UP -> it.copy(status = Status.ON_THE_WAY)
            Status.ON_THE_WAY -> it.copy(status = Status.AWAITING_HANDOFF)
            else -> it
        }
    }

    fun confirmHandoff(id: Int) = change(id) {
        if (isRequester(it) && it.status == Status.AWAITING_HANDOFF)
            it.copy(status = Status.COMPLETED) else it
    }

    // Puanlama: iki taraf da bir kez puan verir
    fun rate(id: Int, stars: Int, tags: List<String> = emptyList(), comment: String = "") = change(id) {
        val rating = Rating(stars, tags, comment)
        when {
            it.status != Status.COMPLETED || stars !in 1..5 -> it
            isRequester(it) && it.delivererRating == null -> it.copy(delivererRating = rating)
            isDeliverer(it) && it.requesterRating == null -> it.copy(requesterRating = rating)
            else -> it
        }
    }

    // Profil
    fun averageRating(email: String): Double? {
        val stars = requests.mapNotNull {
            when (email) {
                it.delivererEmail -> it.delivererRating?.stars
                it.requesterEmail -> it.requesterRating?.stars
                else -> null
            }
        }
        return if (stars.isEmpty()) null else stars.average()
    }

    fun earned() = myDeliveries().filter { it.status == Status.COMPLETED }.sumOf { it.speed.fee }

    // Mesajlar
    fun chat(id: Int) = messages.filter { it.requestId == id }

    fun sendMessage(id: Int, text: String) {
        val request = requests.find { it.id == id } ?: return
        if (text.isBlank() || !(isRequester(request) || isDeliverer(request))) return
        val other = (if (isRequester(request)) request.delivererEmail else request.requesterEmail) ?: return
        val me = currentUser?.email ?: return
        Repository.addMessage(Message(id, me, text.trim()))
        Repository.notify(other, "New message on request #$id")
        refresh()
    }

    // Bildirimler ve sorun bildirme
    fun myNotifications() = notifications.filter { it.toEmail == currentUser?.email }

    fun markAllRead() {
        currentUser?.let { Repository.markAllRead(it.email) }
        refresh()
    }

    fun report(id: Int, reason: String): Boolean {
        val request = requests.find { it.id == id } ?: return false
        val me = currentUser?.email ?: return false
        if (reason.isBlank() || !(isRequester(request) || isDeliverer(request))) return false
        Repository.addReport(id, me, reason.trim())
        return true
    }

    // Yardımcılar
    private fun isRequester(r: DeliveryRequest) =
        currentUser != null && r.requesterEmail == currentUser?.email

    private fun isDeliverer(r: DeliveryRequest) =
        currentUser != null && r.delivererEmail == currentUser?.email

    // Bir şey değiştiyse karşı tarafa bildirim gönderir
    private fun change(id: Int, f: (DeliveryRequest) -> DeliveryRequest) {
        Repository.update(id) { old ->
            val new = f(old)
            if (new != old) {
                val other = if (currentUser?.email == new.requesterEmail) new.delivererEmail
                else new.requesterEmail
                other?.let { Repository.notify(it, "Request #$id was updated") }
            }
            new
        }
        refresh()
    }

    private fun refresh() {
        requests = Repository.getRequests()
        messages = Repository.getMessages()
        notifications = Repository.getNotifications()
    }
    // Teslim eden, ödeme gelmeden işi bırakabilir
    fun release(id: Int) = change(id) {
        if (isDeliverer(it) && it.status == Status.ACCEPTED && it.paymentStatus == PaymentStatus.UNPAID)
            it.copy(delivererEmail = null, status = Status.WAITING, productTotal = null)
        else it
    }

    // Doğrulanmamış hesap için kodu tekrar isteme
    fun resendCode(email: String, password: String): Boolean {
        val user = Repository.findUser(clean(email), password) ?: return false
        if (user.verified) return false
        pendingEmail = user.email
        return true
    }

    // Devam eden işi yoksa hesabı siler
    fun deleteAccount(): Boolean {
        val user = currentUser ?: return false
        val busy = (myRequests() + myDeliveries()).any {
            it.status !in listOf(Status.WAITING, Status.COMPLETED, Status.CANCELLED)
        }
        if (busy) return false
        myRequests().forEach { cancel(it.id) }
        Repository.removeUser(user.email)
        logout()
        return true
    }
}