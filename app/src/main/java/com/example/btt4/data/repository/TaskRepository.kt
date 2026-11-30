package com.example.btt4.data.repository

import com.example.btt4.BuildConfig
import com.example.btt4.data.remote.TaskApi
import com.example.btt4.model.ListTask
import com.example.btt4.model.toListTask

/** Data access for tasks. The ViewModel depends on this class instead of calling HTTP directly. */
class TaskRepository(
    private val token: String = BuildConfig.MOCK_API_TOKEN
) {
    suspend fun getTasks(): Result<List<ListTask>> = runCatching {
        check(token.isNotBlank()) { "Thiếu MOCK_API_TOKEN trong local.properties" }
        TaskApi.getTasks(token).map { it.toListTask() }
    }

    suspend fun getTask(id: Int): Result<ListTask> = runCatching {
        check(token.isNotBlank()) { "Thiếu MOCK_API_TOKEN trong local.properties" }
        TaskApi.getTask(token, id).toListTask()
    }

    suspend fun saveTask(task: ListTask): Result<ListTask> = runCatching {
        check(token.isNotBlank()) { "Thiếu MOCK_API_TOKEN trong local.properties" }
        if (task.id == 0) {
            val created = TaskApi.createTask(token, task)
            task.copy(id = created.id)
        } else {
            TaskApi.updateTask(token, task)
            task
        }
    }

    suspend fun updateTask(task: ListTask): Result<ListTask> = runCatching {
        check(token.isNotBlank()) { "Thiếu MOCK_API_TOKEN trong local.properties" }
        TaskApi.updateTask(token, task)
        task
    }

    suspend fun deleteTask(id: Int): Result<Int> = runCatching {
        check(token.isNotBlank()) { "Thiếu MOCK_API_TOKEN trong local.properties" }
        TaskApi.deleteTask(token, id)
        id
    }
}
