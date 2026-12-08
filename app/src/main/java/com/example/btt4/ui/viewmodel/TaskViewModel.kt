package com.example.btt4.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.btt4.model.ListTask
import com.example.btt4.model.sampleListTasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TaskUiState(
    val tasks: List<ListTask> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

/** Reads and writes each signed-in user's tasks in Cloud Firestore. */
class TaskViewModel : ViewModel() {
    private val firestore = FirebaseFirestore.getInstance()
    private val _uiState = MutableStateFlow(TaskUiState())
    val uiState = _uiState.asStateFlow()

    private var listenerRegistration: ListenerRegistration? = null
    private var activeUid: String? = null
    private val seedingUids = mutableSetOf<String>()
    private val failedSeedUids = mutableSetOf<String>()
    private val cleaningSampleDuplicatesUids = mutableSetOf<String>()
    private val pendingTaskOverrides = mutableMapOf<String, ListTask>()

    private companion object {
        const val SEED_MARKER_ID = "sample_seed_initialized"
    }

    fun listenTasks(uid: String) {
        if (uid.isBlank()) {
            clearTasks()
            _uiState.update { it.copy(errorMessage = "Không tìm thấy tài khoản Firebase") }
            return
        }
        if (activeUid == uid && listenerRegistration != null) return

        listenerRegistration?.remove()
        if (activeUid != uid) pendingTaskOverrides.clear()
        activeUid = uid
        _uiState.value = TaskUiState(isLoading = true)
        listenerRegistration = tasksCollection(uid).addSnapshotListener { snapshot, error ->
            if (activeUid != uid) return@addSnapshotListener
            if (error != null) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = error.localizedMessage ?: "Không tải được công việc từ Firestore")
                }
                return@addSnapshotListener
            }

            val documents = snapshot?.documents ?: return@addSnapshotListener
            val markerExists = documents.any { it.id == SEED_MARKER_ID }
            val taskDocuments = documents.filterNot { it.id == SEED_MARKER_ID }

            val tasks = taskDocuments
                .mapNotNull { document ->
                    val remoteTask = document.toObject(ListTask::class.java) ?: return@mapNotNull null
                    val localTask = pendingTaskOverrides[document.id]
                    val isConfirmedServerValue = !snapshot.metadata.isFromCache && !document.metadata.hasPendingWrites()
                    if (localTask != null && !isConfirmedServerValue) {
                        localTask
                    } else {
                        if (localTask != null) pendingTaskOverrides.remove(document.id)
                        remoteTask
                    }
                }
                .sortedBy { it.id }
                .withoutDuplicateSamples()

            if (!snapshot.metadata.isFromCache && !snapshot.metadata.hasPendingWrites()) {
                deleteDuplicateSampleDocuments(uid, taskDocuments)
            }

            if (!markerExists && !snapshot.metadata.isFromCache) {
                seedSampleTasks(uid, tasks)
                return@addSnapshotListener
            }
            _uiState.update { it.copy(tasks = tasks, isLoading = false, errorMessage = null) }
        }
    }

    private fun seedSampleTasks(uid: String, existingTasks: List<ListTask>) {
        if (uid in failedSeedUids) return
        if (!seedingUids.add(uid)) return

        val collection = tasksCollection(uid)
        val batch = firestore.batch()
        val firstNewId = (existingTasks.maxOfOrNull { it.id } ?: 0) + 1
        val existingSampleKeys = existingTasks.mapNotNull { it.sampleKeyOrNull() }.toSet()
        val missingSamples = sampleListTasks.filter { task ->
            task.sampleKeyOrNull()?.let { it !in existingSampleKeys } == true
        }
        val newSampleTasks = missingSamples.mapIndexed { index, task ->
            task.copy(id = firstNewId + index)
        }
        newSampleTasks.forEach { task ->
            batch.set(collection.document(task.id.toString()), task)
        }
        batch.set(collection.document(SEED_MARKER_ID), mapOf("seeded" to true))
        batch.commit()
            .addOnSuccessListener {
                seedingUids.remove(uid)
                if (activeUid == uid) {
                    _uiState.update {
                        it.copy(
                            tasks = (existingTasks + newSampleTasks)
                                .sortedBy { task -> task.id }
                                .withoutDuplicateSamples(),
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
            }
            .addOnFailureListener { error ->
                seedingUids.remove(uid)
                failedSeedUids.add(uid)
                if (activeUid == uid) {
                    setError(error.localizedMessage ?: "Không thể thêm task mẫu vào Firestore")
                }
            }
    }

    /** Remove stale copies of only the six built-in examples, keeping the same copy shown in the UI. */
    private fun deleteDuplicateSampleDocuments(
        uid: String,
        documents: List<com.google.firebase.firestore.DocumentSnapshot>
    ) {
        if (uid in cleaningSampleDuplicatesUids) return

        val duplicateGroups = documents.mapNotNull { document ->
            document.toObject(ListTask::class.java)?.let { task ->
                task.sampleKeyOrNull()?.let { key -> Triple(document, task, key) }
            }
        }.groupBy { it.third }
            .values
            .filter { it.size > 1 }

        if (duplicateGroups.isEmpty()) return
        cleaningSampleDuplicatesUids.add(uid)
        val batch = firestore.batch()
        duplicateGroups.forEach { copies ->
            val keeper = copies.minWithOrNull(
                compareBy<Triple<com.google.firebase.firestore.DocumentSnapshot, ListTask, String>> { it.second.id }
                    .thenBy { it.first.id }
            ) ?: return@forEach
            batch.set(keeper.first.reference, keeper.second)
            copies.filterNot { it.first.id == keeper.first.id }
                .forEach { batch.delete(it.first.reference) }
        }
        batch.commit()
            .addOnCompleteListener {
                cleaningSampleDuplicatesUids.remove(uid)
            }
    }

    fun loadTask(id: Int, onLoaded: (ListTask) -> Unit) {
        val uid = activeUid ?: FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            setError("Hãy đăng nhập Firebase trước khi mở công việc")
            return
        }

        val existing = _uiState.value.tasks.firstOrNull { it.id == id }
        if (existing != null) {
            onLoaded(existing)
            return
        }

        tasksCollection(uid).document(id.toString()).get()
            .addOnSuccessListener { document ->
                val task = document.toObject(ListTask::class.java)
                if (task != null) {
                    replaceTask(task)
                    onLoaded(task)
                } else {
                    setError("Không tìm thấy công việc")
                }
            }
            .addOnFailureListener { error ->
                setError(error.localizedMessage ?: "Không tải được chi tiết công việc")
            }
    }

    fun saveTask(task: ListTask, onSaved: (ListTask) -> Unit) {
        val uid = activeUid ?: FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            setError("Hãy đăng nhập Firebase trước khi lưu công việc")
            return
        }

        val saved = if (task.id == 0) {
            task.copy(id = (_uiState.value.tasks.maxOfOrNull { it.id } ?: 0) + 1)
        } else task

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        replaceTask(saved)
        _uiState.update { it.copy(isLoading = false) }
        onSaved(saved)
        persistCurrentTasks(uid, "Không lưu được công việc vào Firestore")
    }

    fun updateTask(task: ListTask, onUpdated: (ListTask) -> Unit = {}) {
        val uid = activeUid ?: FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            setError("Hãy đăng nhập Firebase trước khi cập nhật công việc")
            return
        }

        replaceTask(task)
        persistCurrentTasks(uid, "Không đồng bộ được công việc với Firestore")
        onUpdated(task)
    }

    fun deleteTask(id: Int, onDeleted: () -> Unit) {
        val uid = activeUid ?: FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            setError("Hãy đăng nhập Firebase trước khi xóa công việc")
            return
        }

        val delete = tasksCollection(uid).document(id.toString()).delete()
        pendingTaskOverrides.remove(id.toString())
        _uiState.update { state -> state.copy(tasks = state.tasks.filterNot { it.id == id }) }
        onDeleted()
        delete
            .addOnFailureListener { error ->
                setError(error.localizedMessage ?: "Không xóa được công việc khỏi Firestore")
            }
    }

    fun toggleTask(id: Int) {
        val task = _uiState.value.tasks.firstOrNull { it.id == id } ?: return
        updateTask(task.copy(isDone = !task.isDone))
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearTasks() {
        listenerRegistration?.remove()
        listenerRegistration = null
        activeUid = null
        pendingTaskOverrides.clear()
        _uiState.value = TaskUiState()
    }

    private fun tasksCollection(uid: String): CollectionReference =
        firestore.collection("users").document(uid).collection("tasks")

    /** Save the current snapshot as one batch so a tap cannot persist a partial task state. */
    private fun persistCurrentTasks(uid: String, failureMessage: String) {
        val tasks = _uiState.value.tasks.distinctBy { it.id }
        val collection = tasksCollection(uid)
        val batch = firestore.batch()
        tasks.forEach { task ->
            val documentId = task.id.toString()
            pendingTaskOverrides[documentId] = task
            batch.set(collection.document(documentId), task)
        }
        batch.commit().addOnFailureListener { error ->
            tasks.forEach { task ->
                val documentId = task.id.toString()
                if (pendingTaskOverrides[documentId] == task) pendingTaskOverrides.remove(documentId)
            }
            if (activeUid == uid) setError(error.localizedMessage ?: failureMessage)
        }
    }

    private fun replaceTask(task: ListTask) {
        _uiState.update { state ->
            val tasks = state.tasks.filterNot { existing ->
                existing.id == task.id ||
                    (task.sampleKeyOrNull() != null && existing.sampleKeyOrNull() == task.sampleKeyOrNull())
            } + task
            state.copy(tasks = tasks.sortedBy { it.id })
        }
    }

    /** Hide only repeated copies of the built-in examples; keep user-created tasks intact. */
    private fun List<ListTask>.withoutDuplicateSamples(): List<ListTask> {
        val seenSampleKeys = mutableSetOf<String>()
        return filter { task ->
            val sampleKey = task.sampleKeyOrNull()
            sampleKey == null || seenSampleKeys.add(sampleKey)
        }
    }

    private fun ListTask.sampleKeyOrNull(): String? {
        val isSample = sampleListTasks.any {
            it.title == title && it.category == category && it.dueText == dueText
        }
        return if (isSample) "$title|$category|$dueText" else null
    }

    private fun setError(message: String) {
        _uiState.update { it.copy(isLoading = false, errorMessage = message) }
    }

    override fun onCleared() {
        listenerRegistration?.remove()
        super.onCleared()
    }
}
