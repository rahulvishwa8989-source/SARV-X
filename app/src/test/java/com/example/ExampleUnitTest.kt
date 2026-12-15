package com.example

import com.example.data.model.*
import com.example.util.PasswordHasher
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `role parsing enforces admin and employee boundaries`() {
        assertEquals(UserRole.ADMIN, UserRole.fromString("ADMIN"))
        assertEquals(UserRole.ADMIN, UserRole.fromString("Administrator"))
        assertEquals(UserRole.EMPLOYEE, UserRole.fromString("employee"))
        assertEquals(UserRole.EMPLOYEE, UserRole.fromString(null))
    }

    @Test
    fun `session authentication requires both token and userId`() {
        assertFalse(UserSession().isAuthenticated)
        assertFalse(UserSession(token = "abc", userId = "").isAuthenticated)
        assertFalse(UserSession(token = "", userId = "EMP01").isAuthenticated)
        assertTrue(UserSession(token = "abc", userId = "EMP01").isAuthenticated)
    }

    @Test
    fun `task priority and status parsing map backend strings accurately`() {
        assertEquals(TaskStatus.IN_PROGRESS, TaskStatus.fromString("in progress"))
        assertEquals(TaskStatus.COMPLETED, TaskStatus.fromString("done"))
        assertEquals(TaskStatus.PENDING, TaskStatus.fromString("unknown"))
        assertEquals(TaskPriority.HIGH, TaskPriority.fromString("urgent"))
        assertEquals(TaskPriority.LOW, TaskPriority.fromString("low"))
    }

    @Test
    fun `password hasher verifies salted PBKDF2 hashes securely`() {
        val salt = PasswordHasher.generateSaltHex()
        val hash = PasswordHasher.hashPassword("SarvPass@2026", salt)
        assertTrue(PasswordHasher.verifyPassword("SarvPass@2026", salt, hash))
        assertFalse(PasswordHasher.verifyPassword("WrongPass", salt, hash))
    }
}
