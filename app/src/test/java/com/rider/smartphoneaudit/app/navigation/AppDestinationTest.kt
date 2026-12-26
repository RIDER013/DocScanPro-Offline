package com.rider.smartphoneaudit.app.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDestinationTest {
    @Test
    fun allNavigationRoutesAreUnique() {
        val routes = AppDestination.entries.map { it.route }
        assertEquals(routes.size, routes.toSet().size)
        assertEquals(AppDestination.entries.size, AppDestination.routes.size)
    }

    @Test
    fun dashboardIsTheRegisteredStartDestination() {
        assertTrue(AppDestination.routes.contains(AppDestination.startRoute))
        assertEquals(AppDestination.DASHBOARD.route, AppDestination.startRoute)
    }

    @Test
    fun unknownNavigationRequestsFallBackToDashboard() {
        assertEquals(AppDestination.startRoute, AppDestination.resolve("missing_route"))
        assertEquals(AppDestination.REPAIR_SHOP.route, AppDestination.resolve("repair_shop"))
    }
}
