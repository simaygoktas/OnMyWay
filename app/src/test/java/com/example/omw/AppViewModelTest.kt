package com.example.omw

import com.example.omw.data.MockData
import com.example.omw.model.*
import com.example.omw.viewmodel.AppViewModel
import org.junit.Assert.*
import org.junit.Test

class AppViewModelTest {
    private val vm = AppViewModel()

    private fun loginAs(email: String) = assertTrue(vm.login(email, "12345678"))
    private fun request(id: Int) = vm.requests.first { it.id == id }

    @Test
    fun fullDeliveryFlow() {
        // Elif teslim eden, Mert isteyen
        loginAs(MockData.ELIF)
        vm.accept(1)
        vm.nextStatus(1)  // ödeme ve fiş yok, ilerlememeli
        assertEquals(Status.ACCEPTED, request(1).status)
        vm.setProductTotal(1, 112)

        loginAs(MockData.MERT)
        vm.sendPayment(1)

        loginAs(MockData.ELIF)
        vm.confirmPayment(1)
        vm.addReceipt(1)
        repeat(3) { vm.nextStatus(1) }
        assertEquals(Status.AWAITING_HANDOFF, request(1).status)

        loginAs(MockData.MERT)
        vm.confirmHandoff(1)
        vm.rate(1, 5)
        vm.rate(1, 1)  // ikinci puan sayılmamalı
        assertEquals(Status.COMPLETED, request(1).status)
        assertEquals(5, request(1).delivererRating?.stars)
    }

    @Test
    fun cannotAcceptOwnRequest() {
        loginAs(MockData.MERT)
        vm.accept(2)
        assertEquals(Status.WAITING, request(2).status)
    }
}
