package com.hairconsultant.app.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

/** Which way screens slide: only between side-by-side ones, following the tab bar's order. */
class SlideDirectionTest {

    @Test
    fun tabsSlideInTabBarOrder() {
        assertEquals(1, slideDirection(Screen.Home.route, Screen.ImageUpload.route))
        assertEquals(1, slideDirection(Screen.Home.route, Screen.Profile.route))
        assertEquals(-1, slideDirection(Screen.Profile.route, Screen.ImageUpload.route))
        assertEquals(-1, slideDirection(Screen.ImageUpload.route, Screen.Home.route))
    }

    @Test
    fun signUpIsRightOfLogIn() {
        assertEquals(1, slideDirection(Screen.Login.route, Screen.Register.route))
        assertEquals(-1, slideDirection(Screen.Register.route, Screen.Login.route))
    }

    @Test
    fun everythingElseFadesWithoutSliding() {
        assertEquals(0, slideDirection(Screen.Home.route, Screen.FaceScan.route))
        assertEquals(0, slideDirection(Screen.Home.route, Screen.ColorStudio.route))
        assertEquals(0, slideDirection(Screen.Login.route, Screen.Home.route))
        assertEquals(0, slideDirection(Screen.Intro.route, Screen.Home.route))
        assertEquals(0, slideDirection(null, Screen.Home.route))
        assertEquals(0, slideDirection(Screen.Home.route, Screen.Home.route))
    }
}
