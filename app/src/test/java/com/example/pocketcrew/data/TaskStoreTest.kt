package com.example.pocketcrew.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TaskStoreTest {

    private var saved = ""
    private val store = TaskStore(load = { saved }, save = { saved = it })

    @Test
    fun `tasks survive a restart`() {
        store.add("Buy milk")

        val restarted = TaskStore(load = { saved }, save = { saved = it })
        assertEquals(listOf(Task(1, "Buy milk")), restarted.list())
    }

    @Test
    fun `delete removes only that task`() {
        store.add("Buy milk")
        store.add("Call Sam")

        assertEquals(Task(1, "Buy milk"), store.delete(1))
        assertEquals(listOf(Task(2, "Call Sam")), store.list())
        assertNull(store.delete(1))
    }

    @Test
    fun `an id is never used twice`() {
        store.add("Buy milk")
        store.delete(1)

        assertEquals(Task(2, "Call Sam"), store.add("Call Sam"))
    }

    @Test
    fun `line breaks and tabs cannot break the saved list`() {
        store.add("Buy\nmilk\tand bread")

        assertEquals(listOf(Task(1, "Buy milk and bread")), store.list())
    }
}
