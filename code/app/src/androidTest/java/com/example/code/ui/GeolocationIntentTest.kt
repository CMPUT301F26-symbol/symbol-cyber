/*
 * GeolocationIntentTest.kt
 * UI tests for campsite geolocation: owners pick the location on a map and
 * entrants see the location on a map.
 * AI use: Claude (Anthropic) helped write these tests.
 */
package com.example.code.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.code.model.Campsite
import com.example.code.ui.entrant.CampsiteDetailsScreen
import com.example.code.ui.owner.RegisterCampsiteScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GeolocationIntentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun campsite(latitude: Double, longitude: Double) = Campsite(
        id = "site-0",
        ownerId = "owner-1",
        name = "Lake Louise Site 12",
        location = "Banff, AB",
        description = "Fire pit",
        maxOccupancy = 6,
        latitude = latitude,
        longitude = longitude,
    )

    @Test
    fun entrantSeesCampsiteOnMap() {
        composeRule.setContent { CampsiteDetailsScreen(campsite(51.4254, -116.1773), onBack = {}) }
        composeRule.onNodeWithTag("campsiteMap").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Open in Maps").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("51.4254, -116.1773").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun noMapForImpossibleLocation() {
        composeRule.setContent { CampsiteDetailsScreen(campsite(200.0, 0.0), onBack = {}) }
        composeRule.onNodeWithTag("campsiteMap").assertDoesNotExist()
        composeRule.onNodeWithTag("openInMapsButton").assertDoesNotExist()
    }

    @Test
    fun ownerPicksLocationOnMapAndItFillsTheForm() {
        composeRule.setContent { RegisterCampsiteScreen(onRegister = { _, _ -> }, onBack = {}) }
        composeRule.onNodeWithTag("pickOnMapButton").performScrollTo().performClick()
        composeRule.onNodeWithText("Pick campsite location").assertIsDisplayed()
        composeRule.onNodeWithTag("locationPickerMap").assertIsDisplayed()
        // dialog buttons may sit below a small test screen, so click through semantics
        composeRule.onNodeWithTag("useLocationButton").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("Pick campsite location").assertDoesNotExist()
        composeRule.onNodeWithTag("latitudeInput").assertTextContains("53.5461")
        composeRule.onNodeWithTag("longitudeInput").assertTextContains("-113.4938")
    }

    @Test
    fun pickerStartsAtTypedLocationAndCancelKeepsIt() {
        composeRule.setContent { RegisterCampsiteScreen(onRegister = { _, _ -> }, onBack = {}) }
        composeRule.onNodeWithTag("latitudeInput").performTextInput("51.4254")
        composeRule.onNodeWithTag("longitudeInput").performTextInput("-116.1773")
        composeRule.onNodeWithTag("pickOnMapButton").performScrollTo().performClick()
        composeRule.onNodeWithTag("pickedCoordinates").assertTextContains("51.4254, -116.1773")
        composeRule.onNodeWithText("Cancel").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.onNodeWithText("Pick campsite location").assertDoesNotExist()
        composeRule.onNodeWithTag("latitudeInput").assertTextContains("51.4254")
    }

    @Test
    fun oldCampsiteWithoutLocationShowsNoMap() {
        composeRule.setContent { CampsiteDetailsScreen(campsite(0.0, 0.0), onBack = {}) }
        composeRule.onNodeWithTag("campsiteMap").assertDoesNotExist()
        composeRule.onNodeWithText("Not provided").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun editingOldCampsiteWithoutLocationStartsBlankAtDefault() {
        composeRule.setContent { RegisterCampsiteScreen(campsite = campsite(0.0, 0.0), onRegister = { _, _ -> }, onBack = {}) }
        composeRule.onNodeWithTag("pickOnMapButton").performScrollTo().performClick()
        composeRule.onNodeWithTag("pickedCoordinates").assertTextContains("53.5461, -113.4938")
    }
}
