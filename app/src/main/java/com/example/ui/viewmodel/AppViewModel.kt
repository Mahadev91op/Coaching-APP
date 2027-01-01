package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppTab
import com.example.data.BatchItem
import com.example.data.CheckoutItem
import com.example.data.CoachingRepository
import com.example.data.Course
import com.example.data.Enrollment
import com.example.data.LegalTopic
import com.example.data.NoteBookmark
import com.example.data.OrderRecord
import com.example.data.StandaloneNote
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(
    private val repository: CoachingRepository,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedMedium = MutableStateFlow("All")
    val selectedMedium: StateFlow<String> = _selectedMedium.asStateFlow()

    private val _selectedNoteSubject = MutableStateFlow("All")
    val selectedNoteSubject: StateFlow<String> = _selectedNoteSubject.asStateFlow()

    private val _courseSearch = MutableStateFlow("")
    val courseSearch: StateFlow<String> = _courseSearch.asStateFlow()

    private val _noteSearch = MutableStateFlow("")
    val noteSearch: StateFlow<String> = _noteSearch.asStateFlow()

    private val _activeCourseDetail = MutableStateFlow<Course?>(null)
    val activeCourseDetail: StateFlow<Course?> = _activeCourseDetail.asStateFlow()

    private val _activeSampleNote = MutableStateFlow<StandaloneNote?>(null)
    val activeSampleNote: StateFlow<StandaloneNote?> = _activeSampleNote.asStateFlow()

    private val _activeCheckoutItem = MutableStateFlow<CheckoutItem?>(null)
    val activeCheckoutItem: StateFlow<CheckoutItem?> = _activeCheckoutItem.asStateFlow()

    private val _activeLegalTopic = MutableStateFlow<LegalTopic?>(null)
    val activeLegalTopic: StateFlow<LegalTopic?> = _activeLegalTopic.asStateFlow()

    private val _showReferralSheet = MutableStateFlow(false)
    val showReferralSheet: StateFlow<Boolean> = _showReferralSheet.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _isSubmittingOrder = MutableStateFlow(false)
    val isSubmittingOrder: StateFlow<Boolean> = _isSubmittingOrder.asStateFlow()

    // Live Firestore streams with real error + retry states (zero offline seed fallbacks)
    private val _catalogRetryTrigger = MutableStateFlow(0)

    private val _coursesError = MutableStateFlow<String?>(null)
    val coursesError: StateFlow<String?> = _coursesError.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val courses: StateFlow<List<Course>> = _catalogRetryTrigger
        .flatMapLatest {
            _coursesError.value = null
            repository.observeCourses()
                .onEach { _coursesError.value = null }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    _coursesError.value = (fsErr ?: error).message ?: "Could not load courses from database."
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _isNotesLoading = MutableStateFlow(true)
    val isNotesLoading: StateFlow<Boolean> = _isNotesLoading.asStateFlow()

    private val _notesError = MutableStateFlow<String?>(null)
    val notesError: StateFlow<String?> = _notesError.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val standaloneNotes: StateFlow<List<StandaloneNote>> = _catalogRetryTrigger
        .flatMapLatest {
            _isNotesLoading.value = true
            _notesError.value = null
            repository.observeStandaloneNotes()
                .onEach {
                    _isNotesLoading.value = false
                    _notesError.value = null
                }
                .catch { error ->
                    _isNotesLoading.value = false
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    _notesError.value = (fsErr ?: error).message ?: "Could not load notes from database."
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun retryCatalog() {
        _catalogRetryTrigger.value += 1
    }

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile()
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Could not load student profile."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val enrollmentsState: StateFlow<UiState<List<Enrollment>>> = repository.observeEnrollments()
        .map<List<Enrollment>, UiState<List<Enrollment>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Could not load class progress."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val bookmarks: StateFlow<List<NoteBookmark>> = repository.observeBookmarks()
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val ordersState: StateFlow<UiState<List<OrderRecord>>> = repository.observeOrders()
        .map<List<OrderRecord>, UiState<List<OrderRecord>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Could not load orders."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val filteredCourses: StateFlow<List<Course>> = combine(
        courses, _selectedCategory, _selectedMedium, _courseSearch
    ) { list, cat, medium, query ->
        val q = query.trim().lowercase()
        list.filter { course ->
            (cat == "All" || course.category == cat) &&
                (medium == "All" || course.medium == medium) &&
                (q.isEmpty() || course.title.lowercase().contains(q) ||
                    course.instructorName.lowercase().contains(q) ||
                    course.subtitle.lowercase().contains(q))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val filteredNotes: StateFlow<List<StandaloneNote>> = combine(
        standaloneNotes, _selectedCategory, _selectedNoteSubject, _selectedMedium, _noteSearch
    ) { list, cat, subj, medium, query ->
        val q = query.trim().lowercase()
        list.filter { note ->
            (cat == "All" || note.category == cat) &&
                (subj == "All" || note.subject == subj) &&
                (medium == "All" || note.medium == medium) &&
                (q.isEmpty() || note.title.lowercase().contains(q) ||
                    note.subject.lowercase().contains(q))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
    }

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
        viewModelScope.launch {
            repository.updateSelectedCategory(category)
        }
    }

    fun selectMedium(medium: String) {
        _selectedMedium.value = medium
    }

    fun selectNoteSubject(subject: String) {
        _selectedNoteSubject.value = subject
    }

    fun updateCourseSearch(query: String) {
        _courseSearch.value = query
    }

    fun updateNoteSearch(query: String) {
        _noteSearch.value = query
    }

    fun openCourseDetail(course: Course) {
        _activeCourseDetail.value = course
    }

    fun closeCourseDetail() {
        _activeCourseDetail.value = null
    }

    fun openSampleNote(note: StandaloneNote) {
        _activeSampleNote.value = note
    }

    fun closeSampleNote() {
        _activeSampleNote.value = null
    }

    fun openCheckoutForCourse(course: Course) {
        _activeCourseDetail.value = null
        _activeCheckoutItem.value = CheckoutItem(
            itemId = course.id,
            itemType = "COURSE",
            title = course.title,
            subtitle = "${course.category} · ${course.durationLabel}",
            medium = course.medium,
            mrpInr = course.mrpInr,
            salePriceInr = course.priceInr,
        )
    }

    fun openCheckoutForNote(note: StandaloneNote) {
        _activeSampleNote.value = null
        _activeCheckoutItem.value = CheckoutItem(
            itemId = note.id,
            itemType = "NOTE",
            title = note.title,
            subtitle = "${note.subject} · ${note.pageCount} pages PDF",
            medium = note.medium,
            mrpInr = note.mrpInr,
            salePriceInr = note.priceInr,
        )
    }

    fun closeCheckout() {
        _activeCheckoutItem.value = null
    }

    fun openLegal(topic: LegalTopic) {
        _activeLegalTopic.value = topic
    }

    fun closeLegal() {
        _activeLegalTopic.value = null
    }

    fun setReferralSheetVisible(visible: Boolean) {
        _showReferralSheet.value = visible
    }

    fun notify(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun refreshDailyIstStreak() {
        viewModelScope.launch {
            repository.recordDailyIstCheckIn()
        }
    }

    fun toggleBookmark(note: StandaloneNote) {
        val exists = bookmarks.value.any { it.itemId == note.id }
        viewModelScope.launch {
            repository.toggleBookmark(note, exists)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (exists) "Removed from Saved" else "Saved note to Classroom"
                    )
                }
                .onFailure {
                    _snackbarEvents.tryEmit("Couldn't update saved note: ${it.localizedMessage ?: "error"}")
                }
        }
    }

    fun toggleBatchBookmark(batch: BatchItem) {
        val exists = bookmarks.value.any { it.itemId == batch.id }
        viewModelScope.launch {
            repository.toggleBatchBookmark(batch, exists)
                .onSuccess {
                    _snackbarEvents.tryEmit(
                        if (exists) "Removed batch from Saved" else "Saved batch to Classroom"
                    )
                }
                .onFailure {
                    _snackbarEvents.tryEmit("Couldn't update saved batch: ${it.localizedMessage ?: "error"}")
                }
        }
    }

    fun removeBookmarkById(itemId: String) {
        viewModelScope.launch {
            repository.removeBookmarkById(itemId)
                .onSuccess {
                    _snackbarEvents.tryEmit("Removed from Saved")
                }
                .onFailure {
                    _snackbarEvents.tryEmit("Couldn't remove saved item: ${it.localizedMessage ?: "error"}")
                }
        }
    }

    fun startFreePreviewLesson(course: Course) {
        val firstLesson = course.lessons.firstOrNull() ?: return
        val currentEnrollments = (enrollmentsState.value as? UiState.Success)?.data.orEmpty()
        val existing = currentEnrollments.find { it.itemId == course.id }
        viewModelScope.launch {
            val lessons = existing?.completedLessonIds.orEmpty()
            val dpps = existing?.completedDppIds.orEmpty()
            repository.upsertLessonProgress(course, firstLesson.id, lessons, dpps, existing?.quizScore?.toInt())
                .onSuccess {
                    _activeCourseDetail.value = null
                    _selectedTab.value = AppTab.CLASSES
                    _snackbarEvents.tryEmit("Added preview lesson to My Classes")
                }
                .onFailure {
                    _snackbarEvents.tryEmit("Could not open preview: ${it.localizedMessage ?: "error"}")
                }
        }
    }

    fun toggleLessonComplete(course: Course, lessonId: String) {
        val current = (enrollmentsState.value as? UiState.Success)?.data.orEmpty()
            .find { it.itemId == course.id }
        val updatedLessons = current?.completedLessonIds.orEmpty().toMutableList().apply {
            if (contains(lessonId)) remove(lessonId) else add(lessonId)
        }
        viewModelScope.launch {
            repository.upsertLessonProgress(
                course = course,
                lessonId = lessonId,
                completedLessonIds = updatedLessons,
                completedDppIds = current?.completedDppIds.orEmpty(),
                quizScore = current?.quizScore?.toInt(),
            ).onSuccess {
                _snackbarEvents.tryEmit("Progress synced")
            }.onFailure {
                _snackbarEvents.tryEmit("Sync failed: ${it.localizedMessage ?: "error"}")
            }
        }
    }

    fun toggleDppComplete(course: Course, lessonId: String, dppKey: String) {
        val current = (enrollmentsState.value as? UiState.Success)?.data.orEmpty()
            .find { it.itemId == course.id }
        val updatedDpps = current?.completedDppIds.orEmpty().toMutableList().apply {
            if (contains(dppKey)) remove(dppKey) else add(dppKey)
        }
        viewModelScope.launch {
            repository.upsertLessonProgress(
                course = course,
                lessonId = lessonId,
                completedLessonIds = current?.completedLessonIds.orEmpty(),
                completedDppIds = updatedDpps,
                quizScore = current?.quizScore?.toInt(),
            ).onFailure {
                _snackbarEvents.tryEmit("Could not save DPP: ${it.localizedMessage ?: "error"}")
            }
        }
    }

    fun saveQuizScore(course: Course, lessonId: String, scorePercent: Int) {
        val current = (enrollmentsState.value as? UiState.Success)?.data.orEmpty()
            .find { it.itemId == course.id }
        val completed = current?.completedLessonIds.orEmpty().toMutableList().apply {
            if (!contains(lessonId)) add(lessonId)
        }
        viewModelScope.launch {
            repository.upsertLessonProgress(
                course = course,
                lessonId = lessonId,
                completedLessonIds = completed,
                completedDppIds = current?.completedDppIds.orEmpty(),
                quizScore = scorePercent,
            ).onSuccess {
                _snackbarEvents.tryEmit("Quiz score saved ($scorePercent%)")
            }.onFailure {
                _snackbarEvents.tryEmit("Could not save score: ${it.localizedMessage ?: "error"}")
            }
        }
    }

    suspend fun verifyReferralCode(code: String): Result<Int> =
        repository.lookupReferralCode(code)

    private fun Throwable.unwrapFirestoreException(): FirebaseFirestoreException? =
        generateSequence(this) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
}
