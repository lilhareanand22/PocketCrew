package com.example.pocketcrew.data

data class Task(
    val id: Int,
    val title: String,
)

/**
 * The saved task list, shared by every agent that manages tasks.
 *
 * It is saved as text: the next free id on the first line, then one "id<tab>title" line per task.
 * Ids are never used twice, so an old id cannot point at a newer task.
 */
class TaskStore(
    private val load: () -> String,
    private val save: (String) -> Unit,
) {
    @Synchronized
    fun list(): List<Task> =
        load().lines().drop(1).mapNotNull { line ->
            val (id, title) = line.split('\t', limit = 2).takeIf { it.size == 2 } ?: return@mapNotNull null
            Task(id.toInt(), title)
        }

    @Synchronized
    fun find(id: Int): Task? = list().find { it.id == id }

    @Synchronized
    fun add(title: String): Task {
        // Tabs and line breaks separate the saved fields, so a title cannot contain them.
        val task = Task(nextId(), title.replace(Regex("\\s+"), " ").trim())
        write(task.id + 1, list() + task)
        return task
    }

    /** Returns the deleted task, or null if there is no task with this id. */
    @Synchronized
    fun delete(id: Int): Task? {
        val task = find(id) ?: return null
        write(nextId(), list() - task)
        return task
    }

    private fun nextId(): Int = load().lineSequence().first().toIntOrNull() ?: 1

    private fun write(
        nextId: Int,
        tasks: List<Task>,
    ) {
        save((listOf("$nextId") + tasks.map { "${it.id}\t${it.title}" }).joinToString("\n"))
    }
}
