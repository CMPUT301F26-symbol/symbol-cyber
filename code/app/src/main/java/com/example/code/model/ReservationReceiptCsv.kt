package com.example.code.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Produces a receipt with dates in the device's local time zone, as shown in the app. */
internal fun reservationReceiptCsv(reservation: Reservation): String {
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val fields = listOf(
        reservation.id,
        reservation.campsiteName,
        date.format(Date(reservation.startDate)),
        date.format(Date(reservation.endDate)),
        reservation.status,
    )
    return "Reservation ID,Campsite,Start date,End date,Status\r\n" +
        fields.joinToString(",", transform = ::receiptCell) + "\r\n"
}

private fun receiptCell(value: String): String {
    // Keep spreadsheet apps from treating a campsite name or ID as a formula.
    val first = value.trimStart().firstOrNull()
    val text = if (first in listOf('=', '+', '-', '@') ||
        value.startsWith('\t') || value.startsWith('\r') || value.startsWith('\n')
    ) "'$value" else value
    return "\"${text.replace("\"", "\"\"")}\""
}
