/*
 * GeoLocation.kt
 * Small helpers for campsite coordinates: checking them, writing them in the form,
 * and building links that open the location in a maps app or in a web browser.
 * AI use: Claude (Anthropic) helped write these helpers.
 */
package com.example.code.model

import java.net.URLEncoder
import java.util.Locale

/** Helpers for the latitude and longitude an owner attaches to a campsite. */
object GeoLocation {
    /** Where the location picker starts when the campsite has no location yet (Edmonton, AB). */
    const val DEFAULT_LATITUDE = 53.5461
    const val DEFAULT_LONGITUDE = -113.4938

    /** True when the point is a real place on the map. */
    fun isValid(latitude: Double, longitude: Double): Boolean =
        latitude.isFinite() && longitude.isFinite() &&
                latitude in -90.0..90.0 && longitude in -180.0..180.0

    /**
     * True when a campsite has a saved location. Older campsites have (0, 0)
     * because that is the model's default for missing coordinates.
     */
    fun hasSavedLocation(latitude: Double, longitude: Double): Boolean =
        isValid(latitude, longitude) && !(latitude == 0.0 && longitude == 0.0)

    /** Text for the details screen: the coordinates, or "Not provided" when there are none. */
    fun describe(latitude: Double, longitude: Double): String =
        if (hasSavedLocation(latitude, longitude)) "$latitude, $longitude" else "Not provided"

    /** Reads the form's text boxes, or null if they do not hold a real place. */
    fun parse(latitude: String, longitude: String): Pair<Double, Double>? {
        val lat = latitude.trim().toDoubleOrNull() ?: return null
        val lng = longitude.trim().toDoubleOrNull() ?: return null
        return if (isValid(lat, lng)) lat to lng else null
    }

    /** Six decimal places (about 10 cm), without trailing zeros, always with a dot. */
    fun format(value: Double): String =
        String.format(Locale.US, "%.6f", value).trimEnd('0').trimEnd('.')

    /** Link that opens the point in the phone's maps app, with a labelled pin. */
    fun geoUri(latitude: Double, longitude: Double, label: String): String {
        val lat = format(latitude)
        val lng = format(longitude)
        val name = URLEncoder.encode(label, "UTF-8").replace("+", "%20")
        return "geo:$lat,$lng?q=$lat,$lng($name)"
    }

    /** Web map link, used when the phone has no maps app. */
    fun webUrl(latitude: Double, longitude: Double): String {
        val lat = format(latitude)
        val lng = format(longitude)
        return "https://www.openstreetmap.org/?mlat=$lat&mlon=$lng#map=16/$lat/$lng"
    }
}
