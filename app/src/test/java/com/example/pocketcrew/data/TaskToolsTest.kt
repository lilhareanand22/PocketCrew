package com.example.pocketcrew.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskToolsTest {

    private var saved = ""
    private val store = TaskStore(load = { saved }, save = { saved = it })
    private val tools = TaskTools(store)

    private val milk = mapOf("id" to 1, "title" to "Buy milk")

    @Test
    fun `add, list and delete`() {
        assertEquals(milk, tools.addTask("Buy milk"))
        assertEquals(mapOf("tasks" to listOf(milk)), tools.listTasks())
        assertEquals(mapOf("deleted" to milk), tools.deleteTask(1))
        assertEquals(mapOf("tasks" to emptyList<Any>()), tools.listTasks())
    }

    @Test
    fun `a blank title is not saved`() {
        assertTrue("error" in tools.addTask("  "))
        assertTrue(store.list().isEmpty())
    }

    @Test
    fun `deleting a missing task reports an error`() {
        assertTrue("error" in tools.deleteTask(7))
    }
}
