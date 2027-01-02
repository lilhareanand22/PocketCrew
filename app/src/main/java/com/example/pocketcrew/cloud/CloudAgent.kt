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
            The app asks the user to approve a deletion, so do not ask for permission yourself.
            If the user declines, keep the task and say so.
            Reply in one or two short sentences.
            """.trimIndent(),
        ),
    tools = TaskTools(taskStore).generatedTools(),
)
