package com.example.code.admin

import com.example.code.controller.MessageController
import com.example.code.data.messageFromMap
import com.example.code.data.messageToMap
import com.example.code.fakes.FakeMessageRepository
import com.example.code.fakes.TestData
import com.example.code.model.Message
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class ReservationMessageLogTest {
    @Test
    fun storedOwnerMessageIdentifiesTheReservationAndBothParticipants() = runBlocking {
        val reservation = TestData.priyaReservation
        val controller = MessageController(FakeMessageRepository()) { 1234L }
        val sent = controller.send(reservation, reservation.ownerId, "Owner", "Arrive after 3.")
        val stored = messageToMap(sent)

        assertEquals(true, stored["fromOwner"])
        assertEquals(
            AdminLogEntry(
                id = "message-1",
                title = reservation.campsiteName,
                body = "Arrive after 3.",
                sender = reservation.ownerId,
                recipient = reservation.entrantId,
                context = "Reservation: ${reservation.id}",
                sentAt = 1234L,
            ),
            messageFromMap("message-1", stored).toAdminLogEntry(),
        )
    }

    @Test
    fun missingDisplayMetadataStillShowsTheMessageAndParticipantIds() {
        val message = Message(id = "message-2", senderId = "owner", recipientId = "entrant", text = "Welcome.")

        val row = message.toAdminLogEntry()

        assertEquals(AdminLogEntry("message-2", "Reservation message", "Welcome.", "owner", "entrant", "", null), row)
    }
}
