package com.example.btt4.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.btt4.model.ListTask
import com.example.btt4.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TaskUiState(
    val tasks: List<ListTask> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

/** Owns task screen state and sends all task operations through TaskRepository. */
class TaskViewModel : ViewModel() {
    private val repository = TaskRepository()
    private val _uiState = MutableStateFlow(TaskUiState())
    val uiState = _uiState.asStateFlow()

    init {
        refreshTasks()
    }

    fun refreshTasks() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.getTasks()
                .onSuccess { tasks -> _uiState.update { it.copy(tasks = tasks, isLoading = false) } }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.message ?: "Không tải được công việc") }
                }
        }
    }

    fun loadTask(id: Int, onLoaded: (ListTask) -> Unit) {
        viewModelScope.launch {
            repository.getTask(id)
                .onSuccess { task ->
                    replaceTask(task)
                    onLoaded(task)
                }
                .onFailure { error ->
                    _uiState.update { it.copy(errorMessage = error.message ?: "Không tải được chi tiết công việc") }
                }
        }
    }

    fun saveTask(task: ListTask, onSaved: (ListTask) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            repository.saveTask(task)
                .onSuccess { saved ->
                    replaceTask(saved)
                    _uiState.update { it.copy(isLoading = false) }
                    onSaved(saved)
                }
                .onFailure { error ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.message ?: "Không lưu được công việc") }
                }
        }
    }

    fun updateTask(task: ListTask, onUpdated: (ListTask) -> Unit = {}) {
        viewModelScope.launch {
            repository.updateTask(task)
                .onSuccess { updated ->
                    replaceTask(updated)
                    onUpdated(updated)
                }
                .onFailure { error ->
                    _uiState.update { it.copy(errorMessage = error.message ?: "Không đồng bộ được công việc") }
                }
        }
    }

    fun deleteTask(id: Int, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteTask(id)
                .onSuccess { deletedId ->
                    _uiState.update { state -> state.copy(tasks = state.tasks.filterNot { it.id == deletedId }) }
                    onDeleted()
                }
                .onFailure { error ->
                    _uiState.update { it.copy(errorMessage = error.message ?: "Không xóa được công việc") }
                }
        }
    }

    fun toggleTask(id: Int) {
        val task = _uiState.value.tasks.firstOrNull { it.id == id } ?: return
        updateTask(task.copy(isDone = !task.isDone))
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun replaceTask(task: ListTask) {
        _uiState.update { state ->
            val index = state.tasks.indexOfFirst { it.id == task.id }
            if (index < 0) state.copy(tasks = state.tasks + task)
            else state.copy(tasks = state.tasks.toMutableList().also { it[index] = task })
        }
    }
}
