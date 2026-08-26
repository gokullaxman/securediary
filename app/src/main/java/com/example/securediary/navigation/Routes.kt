package com.example.securediary.navigation

import java.time.LocalDate

object Routes {
    const val SETUP_PIN = "setup_pin"
    const val LOCK = "lock"
    const val CALENDAR = "calendar"
    const val ENTRY = "entry/{date}"
    const val SEARCH = "search"
    const val SETTINGS = "settings"

    fun entryRoute(date: LocalDate): String = "entry/${date}"
}
