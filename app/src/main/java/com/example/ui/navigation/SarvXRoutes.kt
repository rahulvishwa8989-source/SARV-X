package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {
    @Serializable data object Splash : AppRoute
    @Serializable data object LoginSelection : AppRoute
    @Serializable data object EmployeeLogin : AppRoute
    @Serializable data object AdminLogin : AppRoute

    // Employee Shell & Destinations
    @Serializable data object EmployeeShell : AppRoute
    @Serializable data object EmployeeOrder : AppRoute
    @Serializable data object EmployeeAttendance : AppRoute
    @Serializable data object EmployeeOffers : AppRoute
    @Serializable data object EmployeeNotifications : AppRoute
    @Serializable data object EmployeeEditProfile : AppRoute
    @Serializable data object EmployeeMyInfo : AppRoute
    @Serializable data object EmployeeAttendanceHistory : AppRoute
    @Serializable data object EmployeeVisitHistory : AppRoute
    @Serializable data object EmployeeOrderHistory : AppRoute
    @Serializable data object EmployeeDocuments : AppRoute
    @Serializable data object EmployeeChangePassword : AppRoute
    @Serializable data object EmployeeSettings : AppRoute

    // Admin Shell
    @Serializable data object AdminShell : AppRoute
}

enum class EmployeeTab(val label: String) {
    HOME("Home"),
    VISIT("Visit"),
    TASKS("Tasks"),
    PERFORMANCE("Performance"),
    PROFILE("Profile")
}

enum class AdminSection(val label: String) {
    DASHBOARD("Dashboard"),
    EMPLOYEES("Employee Management"),
    LIVE_TRACKING("Live Employee Tracking"),
    ATTENDANCE("Attendance Management"),
    VISITS("Visits Management"),
    ORDERS("Orders Management"),
    TASKS("Task Management"),
    PERFORMANCE("Performance"),
    LEAVES("Leave Management"),
    SERVICES("Services Management"),
    TARGETS("Targets Management"),
    OFFERS("Offers / Banners"),
    NOTIFICATIONS("Notifications"),
    REPORTS("Reports"),
    DOCUMENTS("Documents"),
    SETTINGS("Settings"),
    AUDIT_LOGS("Audit Logs"),
    LOGOUT("Logout")
}
