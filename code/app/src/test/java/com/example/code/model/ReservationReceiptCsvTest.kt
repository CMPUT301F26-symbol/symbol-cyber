package com.example.code.model

import org.junit.Assert.assertTrue
import org.junit.Test

class ReservationReceiptCsvTest {
    @Test
    fun escapesCampsiteNamesAndRecordsCancellation() {
        val csv = reservationReceiptCsv(
            Reservation(
                id = "stay-1",
                campsiteName = "Lake, \"North\"",
                status = Reservation.STATUS_CANCELLED,
            ),
        )
        assertTrue(csv.startsWith("Reservation ID,Campsite,Start date,End date,Status\r\n"))
        assertTrue(csv.contains("\"stay-1\",\"Lake, \"\"North\"\"\""))
        assertTrue(csv.endsWith(",\"CANCELLED\"\r\n"))
    }

    @Test
    fun protectsSpreadsheetCellsAndRecordsActiveStatus() {
        val csv = reservationReceiptCsv(Reservation(campsiteName = "=1+1"))
        assertTrue(csv.contains("\"'=1+1\""))
        assertTrue(csv.endsWith(",\"ACTIVE\"\r\n"))
    }
}
