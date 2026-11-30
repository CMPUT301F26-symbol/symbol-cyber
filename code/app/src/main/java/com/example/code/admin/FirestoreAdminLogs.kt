/* Maps notification and reservation-message documents into the admin log without changing delivery. */
package com.example.code.admin

import com.example.code.data.FirestoreMessageRepository
import com.example.code.data.FirestoreNotificationRepository
import com.example.code.data.awaitResult
import com.example.code.data.messageFromMap
import com.example.code.model.Message
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source

/** Protected reads use the server so an old, cached result is never shown after access is denied. */
class FirestoreAdminLogs(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
    suspend fun notifications(): List<AdminLogEntry> =
        db.collection(FirestoreNotificationRepository.NOTIFICATIONS).get(Source.SERVER)
            .awaitResult().documents.map { document ->
                AdminLogEntry(
                    id = document.id,
                    title = document.getString("title").orEmpty().ifBlank { "Notification" },
                    body = document.getString("message").orEmpty(),
                    sender = document.getString("senderId").orEmpty().ifBlank { "System" },
                    recipient = document.getString("recipientId").orEmpty(),
                    context = listOfNotNull(
                        document.getString("type"),
                        document.getString("campsiteName")?.takeIf { it.isNotBlank() },
                        document.getString("lotteryId")?.takeIf { it.isNotBlank() }?.let { "Lottery: ${it}" },
                    ).joinToString(" · "),
                    sentAt = document.getLong("createdAt")?.takeIf { it > 0 },
                )
            }
    /** Reads owner messages stored by the reservation messaging feature (US 02.12.01). */
    suspend fun reservationMessages(): List<AdminLogEntry> =
        db.collection(FirestoreMessageRepository.MESSAGES)
            .whereEqualTo("fromOwner", true)
            .get(Source.SERVER).awaitResult().documents.mapNotNull { document ->
                document.data?.let { messageFromMap(document.id, it).toAdminLogEntry() }
            }
}

/** Maps an owner message into the audit row shown in the Reservation messages tab. */
internal fun Message.toAdminLogEntry(): AdminLogEntry = AdminLogEntry(
    id = id,
    title = campsiteName.ifBlank { "Reservation message" },
    body = text,
    sender = senderId,
    recipient = recipientId,
    context = reservationId.takeIf { it.isNotBlank() }?.let { "Reservation: $it" }.orEmpty(),
    sentAt = sentAt.takeIf { it > 0 },
)
