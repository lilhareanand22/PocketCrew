package com.example.pocketcrew.cloud

import com.example.pocketcrew.data.TaskStore
import com.example.pocketcrew.data.TaskTools
import com.example.pocketcrew.data.generatedTools
import com.google.adk.kt.agents.Instruction
import com.google.adk.kt.agents.LlmAgent
import com.google.adk.kt.models.Model

fun cloudAgent(
    model: Model,
    taskStore: TaskStore,
) = LlmAgent(
    name = "task_assistant",
    model = model,
    instruction =
        Instruction(
            """
            You manage the user's task list. Use the tools for every change and every question about tasks.
            Call listTasks to find a task's id before you delete it.
            When the user asks you to delete, call deleteTask at once, one call for each task.
            Never ask in chat whether you may delete. Calling deleteTask is how the user is asked:
            the app then shows an approval dialog, and nothing is deleted unless the user approves.
            If the user declines, keep the task and say so.
            Reply in one or two short sentences.
            """.trimIndent(),
        ),
    tools = TaskTools(taskStore).generatedTools(),
)
