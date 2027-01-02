package com.example.pocketcrew.data

import com.google.adk.kt.annotations.Param
import com.google.adk.kt.annotations.Tool

/** The task list as agent tools. KSP turns these functions into ADK tools. */
class TaskTools(
    private val store: TaskStore,
) {
    @Tool(description = "Adds a task to the user's task list.")
    fun addTask(
        @Param("What needs doing") title: String,
    ): Map<String, Any> {
        if (title.isBlank()) return mapOf("error" to "A task needs a title.")
        return store.add(title).toMap()
    }

    @Tool(description = "Lists all of the user's tasks with their ids.")
    fun listTasks(): Map<String, Any> = mapOf("tasks" to store.list().map { it.toMap() })

    @Tool(description = "Deletes one task.", requireConfirmation = true)
    fun deleteTask(
        @Param("The task's id, as given by listTasks") id: Int,
    ): Map<String, Any> {
        val task = store.delete(id) ?: return mapOf("error" to "There is no task with id $id.")
        return mapOf("deleted" to task.toMap())
    }

    private fun Task.toMap(): Map<String, Any> = mapOf("id" to id, "title" to title)
}
