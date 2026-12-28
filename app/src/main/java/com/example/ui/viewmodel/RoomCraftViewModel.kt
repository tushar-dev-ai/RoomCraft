package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppPreferences
import com.example.data.AuditEventType
import com.example.data.AuditLogEntry
import com.example.data.CountryLocale
import com.example.data.CreateRoomDraft
import com.example.data.CuratedCatalog
import com.example.data.DesignInspiration
import com.example.data.DeviceSession
import com.example.data.DraftStore
import com.example.data.FloorFinish
import com.example.data.FurnitureItem
import com.example.data.FurnitureKind
import com.example.data.HeroKey
import com.example.data.RoomCraftRepository
import com.example.data.RoomProject
import com.example.data.RoomType
import com.example.data.SavedIdea
import com.example.data.StylePreset
import com.example.data.UnitSystem
import com.example.data.UserProfile
import com.example.data.WorkspaceSummary
import com.example.reliability.EventStreamHub
import com.example.reliability.JobPriority
import com.example.reliability.PoolMetrics
import com.example.reliability.PriorityTaskScheduler
import com.example.reliability.QuotaLimits
import com.example.reliability.QuotaStatus
import com.example.reliability.QuotaTracker
import com.example.reliability.SingleFlightCache
import com.example.reliability.WorkspaceEvent
import com.example.security.AuditChain
import com.example.security.SignedLinkManager
import com.example.security.SignedLinkVerification
import com.example.security.UrlCheckResult
import com.example.security.UrlSafetyGuard
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.round

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class StudioDraft(
    val projectId: String = "",
    val name: String = "Sunlit Living Room",
    val roomType: RoomType = RoomType.LIVING,
    val stylePreset: StylePreset = StylePreset.JAPANDI,
    val widthMeters: Double = 5.4,
    val lengthMeters: Double = 4.2,
    val floorFinish: FloorFinish = FloorFinish.HERRINGBONE,
    val wallHex: String = "#F7F5F0",
    val heroKey: HeroKey = HeroKey.LIVING,
    val budgetEstimateUsd: Int = 3850,
    val favorite: Boolean = false,
    val archived: Boolean = false,
    val notes: String = "",
    val furniture: List<FurnitureItem> = emptyList(),
    val selectedUid: String? = null,
    val dirty: Boolean = false,
    val saving: Boolean = false,
)

@OptIn(FlowPreview::class)
class RoomCraftViewModel(
    private val repository: RoomCraftRepository,
    private val currentUserId: String,
    private val initialDisplayName: String,
    val currentSessionId: String,
    private val deviceName: String,
    private val platformLabel: String,
    private val appPreferences: AppPreferences,
    private val draftStore: DraftStore,
    private val quotaTracker: QuotaTracker,
) : ViewModel() {

    private val scheduler = PriorityTaskScheduler()
    val poolMetrics: StateFlow<PoolMetrics> = scheduler.metrics

    private val summaryCache = SingleFlightCache<String, WorkspaceSummary>(
        ttlMs = 20_000L,
        onCoalesced = { scheduler.recordCacheCoalesce() },
    )

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val projectsState: StateFlow<UiState<List<RoomProject>>> = repository.observeProjects(currentUserId)
        .map<List<RoomProject>, UiState<List<RoomProject>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing projects", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load room layouts"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val savedIdeasState: StateFlow<UiState<List<SavedIdea>>> = repository.observeSavedIdeas(currentUserId)
        .map<List<SavedIdea>, UiState<List<SavedIdea>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing saved ideas", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load saved ideas"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val sessionsState: StateFlow<UiState<List<DeviceSession>>> = repository.observeSessions(currentUserId)
        .map<List<DeviceSession>, UiState<List<DeviceSession>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing sessions", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load active devices"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val auditLogsState: StateFlow<UiState<List<AuditLogEntry>>> = repository.observeAuditLogs(currentUserId)
        .map<List<AuditLogEntry>, UiState<List<AuditLogEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing audit logs", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load activity log"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val auditChainValid: StateFlow<Boolean> = auditLogsState
        .map { state ->
            when (state) {
                is UiState.Success -> AuditChain.verifyChain(state.data)
                else -> true
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), true)

    val workspaceSummaryState: StateFlow<UiState<WorkspaceSummary?>> = repository.observeWorkspaceSummary(currentUserId)
        .map<WorkspaceSummary?, UiState<WorkspaceSummary?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Success(null))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    private val _dailyWrites = MutableStateFlow(quotaTracker.getDailyWrites(currentUserId))

    val quotaStatus: StateFlow<QuotaStatus> = combine(projectsState, savedIdeasState, _dailyWrites) { proj, ideas, writes ->
        val projectCount = (proj as? UiState.Success)?.data?.size ?: 0
        val ideasCount = (ideas as? UiState.Success)?.data?.size ?: 0
        QuotaStatus(
            usedProjects = projectCount,
            usedIdeas = ideasCount,
            dailyWritesUsed = writes,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), QuotaStatus())

    private val _recentEvents = MutableStateFlow<List<WorkspaceEvent>>(emptyList())
    val recentEvents: StateFlow<List<WorkspaceEvent>> = _recentEvents.asStateFlow()

    private val _countryLocale = MutableStateFlow(appPreferences.getCountryLocale())
    val countryLocale: StateFlow<CountryLocale> = _countryLocale.asStateFlow()

    private val _showOnboarding = MutableStateFlow(!appPreferences.hasCompletedOnboarding(currentUserId))
    val showOnboarding: StateFlow<Boolean> = _showOnboarding.asStateFlow()

    private val _recoverableStudioDraft = MutableStateFlow(draftStore.loadStudioDraft(currentUserId))
    val recoverableStudioDraft: StateFlow<StudioDraft?> = _recoverableStudioDraft.asStateFlow()

    private val _createDraft = MutableStateFlow(draftStore.loadCreateDraft(currentUserId) ?: CreateRoomDraft())
    val createDraft: StateFlow<CreateRoomDraft> = _createDraft.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _adminCheckDone = MutableStateFlow(false)
    val adminCheckDone: StateFlow<Boolean> = _adminCheckDone.asStateFlow()

    private val _studioDraft = MutableStateFlow(StudioDraft())
    val studioDraft: StateFlow<StudioDraft> = _studioDraft.asStateFlow()

    private val undoStack = ArrayDeque<List<FurnitureItem>>()
    private val redoStack = ArrayDeque<List<FurnitureItem>>()
    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()
    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private var autoArchiveChecked = false

    init {
        viewModelScope.launch {
            EventStreamHub.events.collect { event ->
                _recentEvents.value = (listOf(event) + _recentEvents.value).take(30)
            }
        }
        viewModelScope.launch {
            // Autosave dirty Studio drafts locally with debounce
            _studioDraft
                .debounce(450L)
                .distinctUntilChanged()
                .collect { draft ->
                    if (draft.dirty && !draft.saving) {
                        draftStore.saveStudioDraft(currentUserId, draft)
                    }
                }
        }
        viewModelScope.launch {
            combine(projectsState, savedIdeasState) { proj, ideas -> proj to ideas }
                .debounce(600L)
                .collect { (proj, ideas) ->
                    val projectList = (proj as? UiState.Success)?.data ?: return@collect
                    val ideaList = (ideas as? UiState.Success)?.data ?: emptyList()
                    rebuildMaterializedSummary(projectList, ideaList.size)
                    if (!autoArchiveChecked && projectList.isNotEmpty()) {
                        autoArchiveChecked = true
                        archiveStaleProjects(projectList, silentIfNone = true)
                    }
                }
        }
        viewModelScope.launch {
            scheduler.run(JobPriority.HIGH, "Initialize session") {
                repository.ensureUserProfile(initialDisplayName)
                repository.registerCurrentDeviceSession(currentSessionId, deviceName, platformLabel)
                repository.appendAuditLog(AuditEventType.SIGN_IN, "Signed in on $deviceName")
            }
            refreshAdminStatus()
        }
    }

    override fun onCleared() {
        scheduler.shutdown()
        super.onCleared()
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun setCountryLocale(locale: CountryLocale) {
        appPreferences.setCountryLocale(locale)
        _countryLocale.value = locale
        EventStreamHub.emit("Locale", "Switched format to ${locale.countryLabel} (${locale.currencyCode})", JobPriority.LOW)
        _feedbackMessage.value = "Region set to ${locale.countryLabel} (${locale.currencyCode})"
    }

    fun completeOnboarding() {
        appPreferences.setCompletedOnboarding(currentUserId, true)
        _showOnboarding.value = false
        EventStreamHub.emit("Tour", "Completed onboarding tour", JobPriority.LOW)
    }

    fun restartOnboarding() {
        _showOnboarding.value = true
    }

    fun updateCreateDraft(draft: CreateRoomDraft) {
        _createDraft.value = draft
        draftStore.saveCreateDraft(currentUserId, draft)
    }

    fun clearCreateDraft() {
        _createDraft.value = CreateRoomDraft()
        draftStore.clearCreateDraft(currentUserId)
    }

    fun restoreStudioDraft(onRestored: () -> Unit) {
        val draft = _recoverableStudioDraft.value ?: return
        undoStack.clear()
        redoStack.clear()
        _canUndo.value = false
        _canRedo.value = false
        _studioDraft.value = draft
        _recoverableStudioDraft.value = null
        EventStreamHub.emit("Draft", "Restored \"${draft.name}\"", JobPriority.HIGH)
        onRestored()
    }

    fun dismissStudioDraft() {
        draftStore.clearStudioDraft(currentUserId)
        _recoverableStudioDraft.value = null
    }

    private fun consumeWriteQuota(): Boolean {
        if (!quotaTracker.canWrite(currentUserId)) {
            _feedbackMessage.value = "Daily write limit reached (${QuotaLimits.DAILY_WRITE_LIMIT}/day)"
            EventStreamHub.emit("Quota", "Daily write limit reached", JobPriority.HIGH)
            return false
        }
        _dailyWrites.value = quotaTracker.recordWrite(currentUserId)
        return true
    }

    private fun rebuildMaterializedSummary(projects: List<RoomProject>, savedIdeasCount: Int) {
        viewModelScope.launch {
            val active = projects.filterNot { it.archived }
            val archived = projects.filter { it.archived }
            val summary = WorkspaceSummary(
                id = "summary",
                userId = currentUserId,
                activeCount = active.size.toLong(),
                archivedCount = archived.size.toLong(),
                favoriteCount = active.count { it.favorite }.toLong(),
                savedIdeasCount = savedIdeasCount.toLong(),
                totalAreaSqm = active.sumOf { it.widthMeters * it.lengthMeters },
                totalBudgetUsd = active.sumOf { it.budgetEstimateUsd },
            )
            // Single-flight cache prevents duplicate concurrent summary recomputes/writes
            summaryCache.getOrLoad("summary_$currentUserId", forceRefresh = true) {
                scheduler.run(JobPriority.LOW, "Rebuild summary view") {
                    repository.upsertWorkspaceSummary(
                        activeCount = summary.activeCount.toInt(),
                        archivedCount = summary.archivedCount.toInt(),
                        favoriteCount = summary.favoriteCount.toInt(),
                        savedIdeasCount = summary.savedIdeasCount.toInt(),
                        totalAreaSqm = summary.totalAreaSqm,
                        totalBudgetUsd = summary.totalBudgetUsd,
                    )
                    summary
                }
            }
        }
    }

    fun archiveStaleProjects(
        currentProjects: List<RoomProject>? = (projectsState.value as? UiState.Success)?.data,
        silentIfNone: Boolean = false,
    ) {
        val list = currentProjects ?: return
        val cutoffMs = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(QuotaLimits.ARCHIVE_AFTER_DAYS)
        val staleIds = list
            .filter { !it.archived && (it.updatedAt?.toDate()?.time ?: System.currentTimeMillis()) < cutoffMs }
            .map { it.id }
            .toSet()
        if (staleIds.isEmpty()) {
            if (!silentIfNone) _feedbackMessage.value = "No layouts older than ${QuotaLimits.ARCHIVE_AFTER_DAYS} days"
            return
        }
        viewModelScope.launch {
            scheduler.run(JobPriority.LOW, "Auto-archive stale rooms") {
                repository.bulkSetArchived(staleIds, archived = true)
            }.onSuccess {
                _feedbackMessage.value = "Archived ${staleIds.size} inactive layout(s)"
            }
        }
    }

    fun refreshAdminStatus() {
        viewModelScope.launch {
            _isAdmin.value = scheduler.run(JobPriority.LOW, "Verify admin gateway") {
                repository.checkAdminAccess(currentUserId)
            }
            _adminCheckDone.value = true
        }
    }

    fun revokeSession(session: DeviceSession) {
        viewModelScope.launch {
            scheduler.run(JobPriority.HIGH, "Revoke ${session.deviceName}") {
                repository.revokeDeviceSession(session.id, session.deviceName)
            }
                .onSuccess { _feedbackMessage.value = "Signed out ${session.deviceName}" }
                .onFailure { _feedbackMessage.value = "Could not revoke device session" }
        }
    }

    fun recordSignOutEvent(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                scheduler.run(JobPriority.HIGH, "Log sign-out") {
                    repository.appendAuditLog(AuditEventType.SIGN_OUT, "Signed out from $deviceName")
                }
            } finally {
                onComplete()
            }
        }
    }

    fun validateExternalLink(rawUrl: String): UrlCheckResult {
        val result = UrlSafetyGuard.validate(rawUrl)
        if (result is UrlCheckResult.Blocked) {
            viewModelScope.launch {
                repository.appendAuditLog(AuditEventType.LINK_BLOCKED, "Blocked unsafe link request")
            }
        }
        return result
    }

    fun buildSignedShareSummary(draft: StudioDraft, unitSystem: UnitSystem): String {
        val signedUrl = SignedLinkManager.createSignedShareUrl(
            projectId = draft.projectId.ifBlank { "draft" },
            ownerUid = currentUserId,
            ttlMinutes = 60L,
        )
        viewModelScope.launch {
            repository.appendAuditLog(
                AuditEventType.SHARE_LINK_CREATED,
                "Generated 60-min signed share link for \"${draft.name.take(40)}\"",
            )
        }
        return buildString {
            appendLine("${draft.name} — RoomCraft Spec")
            appendLine("Room: ${draft.roomType.label} (${draft.stylePreset.label})")
            appendLine("Size: ${unitSystem.formatDimensions(draft.widthMeters, draft.lengthMeters)} (${unitSystem.formatArea(draft.widthMeters, draft.lengthMeters)})")
            appendLine("Floor: ${draft.floorFinish.label} | Wall: ${draft.wallHex}")
            appendLine("Est. Budget: $${draft.budgetEstimateUsd}")
            appendLine("Pieces (${draft.furniture.size}): " + draft.furniture.joinToString { it.label })
            appendLine()
            appendLine("Signed link (expires in 60 min):")
            append(signedUrl)
        }
    }

    fun verifySignedLink(url: String): SignedLinkVerification = SignedLinkManager.verify(url)

    private fun pushUndo(previous: List<FurnitureItem>) {
        if (undoStack.size >= 25) undoStack.removeFirst()
        undoStack.addLast(previous)
        redoStack.clear()
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = false
    }

    fun openProjectInStudio(project: RoomProject) {
        undoStack.clear()
        redoStack.clear()
        _canUndo.value = false
        _canRedo.value = false
        _studioDraft.value = StudioDraft(
            projectId = project.id,
            name = project.name,
            roomType = project.roomTypeEnum,
            stylePreset = project.styleEnum,
            widthMeters = project.widthMeters,
            lengthMeters = project.lengthMeters,
            floorFinish = project.floorEnum,
            wallHex = project.wallHex,
            heroKey = project.heroEnum,
            budgetEstimateUsd = project.budgetEstimateUsd.toInt(),
            favorite = project.favorite,
            archived = project.archived,
            notes = project.notes,
            furniture = project.furnitureItems,
            selectedUid = null,
            dirty = false,
            saving = false,
        )
        draftStore.clearStudioDraft(currentUserId)
        _recoverableStudioDraft.value = null
    }

    fun createProjectFromInspiration(
        inspiration: DesignInspiration,
        onCreated: (RoomProject) -> Unit = {},
    ) {
        if (!quotaStatus.value.canCreateProject) {
            _feedbackMessage.value = "Layout limit reached (${QuotaLimits.MAX_PROJECTS_PER_USER} max)"
            return
        }
        if (!consumeWriteQuota()) return
        viewModelScope.launch {
            val result = scheduler.run(JobPriority.HIGH, "Create from blueprint") {
                repository.createProject(
                    name = inspiration.title,
                    roomType = inspiration.category,
                    stylePreset = inspiration.stylePreset,
                    widthMeters = inspiration.widthMeters,
                    lengthMeters = inspiration.lengthMeters,
                    floorFinish = inspiration.floorFinish,
                    wallHex = inspiration.wallHex,
                    heroKey = inspiration.heroKey,
                    budgetEstimateUsd = inspiration.estimatedBudgetUsd,
                    notes = inspiration.subtitle,
                    furniture = inspiration.starterFurniture,
                )
            }
            result.onSuccess { newId ->
                val project = RoomProject(
                    id = newId,
                    userId = currentUserId,
                    name = inspiration.title,
                    roomType = inspiration.category.name,
                    stylePreset = inspiration.stylePreset.name,
                    widthMeters = inspiration.widthMeters,
                    lengthMeters = inspiration.lengthMeters,
                    floorFinish = inspiration.floorFinish.name,
                    wallHex = inspiration.wallHex,
                    heroKey = inspiration.heroKey.name,
                    budgetEstimateUsd = inspiration.estimatedBudgetUsd.toLong(),
                    favorite = false,
                    archived = false,
                    notes = inspiration.subtitle,
                    furniture = inspiration.starterFurniture.map { it.toMap() },
                )
                openProjectInStudio(project)
                _feedbackMessage.value = "Created \"${inspiration.title}\""
                onCreated(project)
            }.onFailure {
                _feedbackMessage.value = "Couldn't create layout. Please try again."
            }
        }
    }

    fun createCustomProject(
        name: String,
        roomType: RoomType,
        stylePreset: StylePreset,
        widthMeters: Double,
        lengthMeters: Double,
        floorFinish: FloorFinish,
        wallHex: String,
        notes: String,
        onCreated: () -> Unit,
    ) {
        if (!quotaStatus.value.canCreateProject) {
            _feedbackMessage.value = "Layout limit reached (${QuotaLimits.MAX_PROJECTS_PER_USER} max)"
            return
        }
        if (!consumeWriteQuota()) return
        val heroKey = when (roomType) {
            RoomType.KITCHEN -> HeroKey.KITCHEN
            RoomType.BEDROOM -> HeroKey.BEDROOM
            RoomType.STUDIO -> HeroKey.STUDIO
            else -> HeroKey.LIVING
        }
        val starter = defaultFurnitureFor(roomType, widthMeters, lengthMeters)
        val estBudget = starter.sumOf { it.kindEnum.estimatedCostUsd }
        viewModelScope.launch {
            val result = scheduler.run(JobPriority.HIGH, "Create custom room") {
                repository.createProject(
                    name = name.ifBlank { "${roomType.label} Plan" },
                    roomType = roomType,
                    stylePreset = stylePreset,
                    widthMeters = widthMeters,
                    lengthMeters = lengthMeters,
                    floorFinish = floorFinish,
                    wallHex = wallHex,
                    heroKey = heroKey,
                    budgetEstimateUsd = estBudget,
                    notes = notes,
                    furniture = starter,
                )
            }
            result.onSuccess { newId ->
                clearCreateDraft()
                openProjectInStudio(
                    RoomProject(
                        id = newId,
                        userId = currentUserId,
                        name = name.ifBlank { "${roomType.label} Plan" },
                        roomType = roomType.name,
                        stylePreset = stylePreset.name,
                        widthMeters = widthMeters,
                        lengthMeters = lengthMeters,
                        floorFinish = floorFinish.name,
                        wallHex = wallHex,
                        heroKey = heroKey.name,
                        budgetEstimateUsd = estBudget.toLong(),
                        notes = notes,
                        furniture = starter.map { it.toMap() },
                    )
                )
                _feedbackMessage.value = "Room ready in Studio"
                onCreated()
            }.onFailure {
                _feedbackMessage.value = "Failed to save new room."
            }
        }
    }

    private fun defaultFurnitureFor(type: RoomType, w: Double, l: Double): List<FurnitureItem> {
        val cx = (w / 2.0)
        val cy = (l / 2.0)
        return when (type) {
            RoomType.BEDROOM -> listOf(
                FurnitureItem(UUID.randomUUID().toString().take(8), FurnitureKind.BED.name, "Queen Bed", (cx - 0.82).coerceAtLeast(0.2), 0.3, 1.65, 2.05, 0, "#8FA592"),
                FurnitureItem(UUID.randomUUID().toString().take(8), FurnitureKind.NIGHTSTAND.name, "Nightstand", (cx - 1.45).coerceAtLeast(0.15), 0.35, 0.5, 0.45, 0, "#B89A78"),
            )
            RoomType.KITCHEN -> listOf(
                FurnitureItem(UUID.randomUUID().toString().take(8), FurnitureKind.COUNTER.name, "Counter Run", (cx - 1.3).coerceAtLeast(0.2), 0.2, 2.6.coerceAtMost(w - 0.4), 0.65, 0, "#DDD6CB"),
                FurnitureItem(UUID.randomUUID().toString().take(8), FurnitureKind.ISLAND.name, "Island", (cx - 1.0).coerceAtLeast(0.2), (cy - 0.1).coerceAtLeast(1.1), 2.0.coerceAtMost(w - 0.6), 0.9, 0, "#C7A479"),
            )
            RoomType.DINING -> listOf(
                FurnitureItem(UUID.randomUUID().toString().take(8), FurnitureKind.DINING_TABLE.name, "Dining Table", (cx - 0.9).coerceAtLeast(0.2), (cy - 0.48).coerceAtLeast(0.2), 1.8, 0.95, 0, "#A77D52"),
            )
            RoomType.OFFICE -> listOf(
                FurnitureItem(UUID.randomUUID().toString().take(8), FurnitureKind.DESK.name, "Work Desk", (cx - 0.7).coerceAtLeast(0.2), 0.4, 1.4, 0.65, 0, "#9C7A56"),
                FurnitureItem(UUID.randomUUID().toString().take(8), FurnitureKind.BOOKSHELF.name, "Bookshelf", 0.2, (cy - 0.2).coerceAtLeast(1.3), 1.5.coerceAtMost(w - 0.4), 0.38, 0, "#7D6650"),
            )
            else -> listOf(
                FurnitureItem(UUID.randomUUID().toString().take(8), FurnitureKind.RUG.name, "Area Rug", (cx - 1.3).coerceAtLeast(0.2), (cy - 0.9).coerceAtLeast(0.2), 2.6.coerceAtMost(w - 0.4), 1.8.coerceAtMost(l - 0.4), 0, "#C9B99F"),
                FurnitureItem(UUID.randomUUID().toString().take(8), FurnitureKind.SOFA.name, "Sofa", (cx - 1.1).coerceAtLeast(0.25), (cy - 0.95).coerceAtLeast(0.3), 2.2.coerceAtMost(w - 0.5), 0.92, 0, "#DDD3C4"),
                FurnitureItem(UUID.randomUUID().toString().take(8), FurnitureKind.COFFEE_TABLE.name, "Coffee Table", (cx - 0.6).coerceAtLeast(0.3), (cy + 0.25).coerceAtMost(l - 0.8), 1.2, 0.62, 0, "#B08963"),
            )
        }
    }

    fun selectFurniture(uid: String?) {
        _studioDraft.value = _studioDraft.value.copy(selectedUid = uid)
    }

    fun addFurniture(kind: FurnitureKind) {
        val current = _studioDraft.value
        if (current.furniture.size >= 40) {
            _feedbackMessage.value = "Room limit reached (40 items max)"
            return
        }
        val uid = "f_${UUID.randomUUID().toString().take(8)}"
        val w = kind.defaultWidthM.coerceAtMost((current.widthMeters - 0.2).coerceAtLeast(0.4))
        val d = kind.defaultDepthM.coerceAtMost((current.lengthMeters - 0.2).coerceAtLeast(0.4))
        val newItem = FurnitureItem(
            uid = uid,
            kind = kind.name,
            label = kind.label,
            xMeters = ((current.widthMeters - w) / 2.0).coerceAtLeast(0.05),
            yMeters = ((current.lengthMeters - d) / 2.0).coerceAtLeast(0.05),
            widthMeters = w,
            depthMeters = d,
            rotationDeg = 0,
            colorHex = kind.defaultHex,
        )
        pushUndo(current.furniture)
        val updatedList = current.furniture + newItem
        _studioDraft.value = current.copy(
            furniture = updatedList,
            selectedUid = uid,
            budgetEstimateUsd = updatedList.sumOf { it.kindEnum.estimatedCostUsd },
            dirty = true,
        )
    }

    fun beginDragGesture() {
        pushUndo(_studioDraft.value.furniture)
    }

    fun moveFurniture(uid: String, newX: Double, newY: Double, snapToGrid: Boolean) {
        val current = _studioDraft.value
        val updated = current.furniture.map { item ->
            if (item.uid == uid) {
                val maxX = (current.widthMeters - item.widthMeters).coerceAtLeast(0.0)
                val maxY = (current.lengthMeters - item.depthMeters).coerceAtLeast(0.0)
                val snappedX = if (snapToGrid) round(newX * 4.0) / 4.0 else newX
                val snappedY = if (snapToGrid) round(newY * 4.0) / 4.0 else newY
                item.copy(
                    xMeters = snappedX.coerceIn(0.0, maxX),
                    yMeters = snappedY.coerceIn(0.0, maxY),
                )
            } else item
        }
        _studioDraft.value = current.copy(furniture = updated, dirty = true)
    }

    fun rotateSelected(deltaDeg: Int = 45) {
        val current = _studioDraft.value
        val sel = current.selectedUid ?: return
        pushUndo(current.furniture)
        val updated = current.furniture.map { item ->
            if (item.uid == sel) item.copy(rotationDeg = (item.rotationDeg + deltaDeg + 360) % 360)
            else item
        }
        _studioDraft.value = current.copy(furniture = updated, dirty = true)
    }

    fun scaleSelected(deltaFactor: Double) {
        val current = _studioDraft.value
        val sel = current.selectedUid ?: return
        pushUndo(current.furniture)
        val updated = current.furniture.map { item ->
            if (item.uid == sel) {
                val newW = (item.widthMeters + deltaFactor).coerceIn(0.4, (current.widthMeters - 0.1).coerceAtLeast(0.5))
                val newD = (item.depthMeters + deltaFactor * 0.7).coerceIn(0.4, (current.lengthMeters - 0.1).coerceAtLeast(0.5))
                item.copy(
                    widthMeters = newW,
                    depthMeters = newD,
                    xMeters = item.xMeters.coerceIn(0.0, (current.widthMeters - newW).coerceAtLeast(0.0)),
                    yMeters = item.yMeters.coerceIn(0.0, (current.lengthMeters - newD).coerceAtLeast(0.0)),
                )
            } else item
        }
        _studioDraft.value = current.copy(furniture = updated, dirty = true)
    }

    fun recolorSelected(hex: String) {
        val current = _studioDraft.value
        val sel = current.selectedUid ?: return
        pushUndo(current.furniture)
        val updated = current.furniture.map { item ->
            if (item.uid == sel) item.copy(colorHex = hex) else item
        }
        _studioDraft.value = current.copy(furniture = updated, dirty = true)
    }

    fun duplicateSelected() {
        val current = _studioDraft.value
        val sel = current.selectedUid ?: return
        if (current.furniture.size >= 40) return
        val source = current.furniture.firstOrNull { it.uid == sel } ?: return
        pushUndo(current.furniture)
        val newUid = "f_${UUID.randomUUID().toString().take(8)}"
        val copy = source.copy(
            uid = newUid,
            xMeters = (source.xMeters + 0.35).coerceIn(0.0, (current.widthMeters - source.widthMeters).coerceAtLeast(0.0)),
            yMeters = (source.yMeters + 0.35).coerceIn(0.0, (current.lengthMeters - source.depthMeters).coerceAtLeast(0.0)),
        )
        val updated = current.furniture + copy
        _studioDraft.value = current.copy(
            furniture = updated,
            selectedUid = newUid,
            budgetEstimateUsd = updated.sumOf { it.kindEnum.estimatedCostUsd },
            dirty = true,
        )
    }

    fun deleteSelected() {
        val current = _studioDraft.value
        val sel = current.selectedUid ?: return
        pushUndo(current.furniture)
        val updated = current.furniture.filterNot { it.uid == sel }
        _studioDraft.value = current.copy(
            furniture = updated,
            selectedUid = null,
            budgetEstimateUsd = updated.sumOf { it.kindEnum.estimatedCostUsd },
            dirty = true,
        )
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = _studioDraft.value
        redoStack.addLast(current.furniture)
        val prev = undoStack.removeLast()
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
        _studioDraft.value = current.copy(
            furniture = prev,
            selectedUid = prev.firstOrNull { it.uid == current.selectedUid }?.uid,
            budgetEstimateUsd = prev.sumOf { it.kindEnum.estimatedCostUsd },
            dirty = true,
        )
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _studioDraft.value
        undoStack.addLast(current.furniture)
        val next = redoStack.removeLast()
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
        _studioDraft.value = current.copy(
            furniture = next,
            budgetEstimateUsd = next.sumOf { it.kindEnum.estimatedCostUsd },
            dirty = true,
        )
    }

    fun updateRoomStyle(
        name: String? = null,
        widthMeters: Double? = null,
        lengthMeters: Double? = null,
        floorFinish: FloorFinish? = null,
        wallHex: String? = null,
        stylePreset: StylePreset? = null,
        notes: String? = null,
    ) {
        val current = _studioDraft.value
        val newW = (widthMeters ?: current.widthMeters).coerceIn(2.0, 18.0)
        val newL = (lengthMeters ?: current.lengthMeters).coerceIn(2.0, 18.0)
        val clampedFurniture = current.furniture.map { item ->
            item.copy(
                xMeters = item.xMeters.coerceIn(0.0, (newW - item.widthMeters).coerceAtLeast(0.0)),
                yMeters = item.yMeters.coerceIn(0.0, (newL - item.depthMeters).coerceAtLeast(0.0)),
            )
        }
        _studioDraft.value = current.copy(
            name = name ?: current.name,
            widthMeters = newW,
            lengthMeters = newL,
            floorFinish = floorFinish ?: current.floorFinish,
            wallHex = wallHex ?: current.wallHex,
            stylePreset = stylePreset ?: current.stylePreset,
            notes = notes ?: current.notes,
            furniture = clampedFurniture,
            dirty = true,
        )
    }

    fun saveStudioDraft() {
        val draft = _studioDraft.value
        if (draft.saving) return
        if (!consumeWriteQuota()) return
        _studioDraft.value = draft.copy(saving = true)
        viewModelScope.launch {
            if (draft.projectId.isBlank()) {
                val res = scheduler.run(JobPriority.HIGH, "Save new room") {
                    repository.createProject(
                        name = draft.name,
                        roomType = draft.roomType,
                        stylePreset = draft.stylePreset,
                        widthMeters = draft.widthMeters,
                        lengthMeters = draft.lengthMeters,
                        floorFinish = draft.floorFinish,
                        wallHex = draft.wallHex,
                        heroKey = draft.heroKey,
                        budgetEstimateUsd = draft.budgetEstimateUsd,
                        notes = draft.notes,
                        furniture = draft.furniture,
                    )
                }
                res.onSuccess { id ->
                    draftStore.clearStudioDraft(currentUserId)
                    _recoverableStudioDraft.value = null
                    _studioDraft.value = _studioDraft.value.copy(projectId = id, dirty = false, saving = false)
                    _feedbackMessage.value = "Layout saved securely"
                }.onFailure {
                    _studioDraft.value = _studioDraft.value.copy(saving = false)
                    _feedbackMessage.value = "Couldn't save layout"
                }
            } else {
                val res = scheduler.run(JobPriority.HIGH, "Save room changes") {
                    repository.updateProject(
                        projectId = draft.projectId,
                        name = draft.name,
                        roomType = draft.roomType,
                        stylePreset = draft.stylePreset,
                        widthMeters = draft.widthMeters,
                        lengthMeters = draft.lengthMeters,
                        floorFinish = draft.floorFinish,
                        wallHex = draft.wallHex,
                        heroKey = draft.heroKey,
                        budgetEstimateUsd = draft.budgetEstimateUsd,
                        favorite = draft.favorite,
                        archived = draft.archived,
                        notes = draft.notes,
                        furniture = draft.furniture,
                    )
                }
                res.onSuccess {
                    draftStore.clearStudioDraft(currentUserId)
                    _recoverableStudioDraft.value = null
                    _studioDraft.value = _studioDraft.value.copy(dirty = false, saving = false)
                    _feedbackMessage.value = "Changes encrypted & saved"
                }.onFailure {
                    _studioDraft.value = _studioDraft.value.copy(saving = false)
                    _feedbackMessage.value = "Couldn't save changes"
                }
            }
        }
    }

    fun toggleFavorite(project: RoomProject) {
        viewModelScope.launch {
            val result = scheduler.run(JobPriority.NORMAL, "Toggle star") {
                repository.toggleFavorite(project.id, !project.favorite)
            }
            if (result.isFailure) {
                _feedbackMessage.value = "Could not update favorite"
            }
        }
    }

    fun toggleArchive(project: RoomProject) {
        viewModelScope.launch {
            scheduler.run(JobPriority.NORMAL, if (project.archived) "Restore room" else "Archive room") {
                repository.setProjectArchived(project.id, !project.archived)
            }.onSuccess {
                _feedbackMessage.value = if (project.archived) "Restored \"${project.name}\"" else "Archived \"${project.name}\""
            }.onFailure {
                _feedbackMessage.value = "Could not update archive state"
            }
        }
    }

    fun bulkSetFavorite(ids: Set<String>, favorite: Boolean) {
        if (ids.isEmpty() || !consumeWriteQuota()) return
        viewModelScope.launch {
            scheduler.run(JobPriority.NORMAL, "Bulk favorite (${ids.size})") {
                repository.bulkSetFavorite(ids, favorite)
            }.onSuccess {
                _feedbackMessage.value = if (favorite) "Starred ${ids.size} layouts" else "Unstarred ${ids.size} layouts"
            }.onFailure {
                _feedbackMessage.value = "Bulk update failed"
            }
        }
    }

    fun bulkSetArchived(ids: Set<String>, archived: Boolean) {
        if (ids.isEmpty() || !consumeWriteQuota()) return
        viewModelScope.launch {
            scheduler.run(JobPriority.NORMAL, "Bulk archive (${ids.size})") {
                repository.bulkSetArchived(ids, archived)
            }.onSuccess {
                _feedbackMessage.value = if (archived) "Archived ${ids.size} layouts" else "Restored ${ids.size} layouts"
            }.onFailure {
                _feedbackMessage.value = "Bulk archive failed"
            }
        }
    }

    fun bulkDeleteProjects(ids: Set<String>) {
        if (ids.isEmpty() || !consumeWriteQuota()) return
        viewModelScope.launch {
            scheduler.run(JobPriority.NORMAL, "Bulk delete (${ids.size})") {
                repository.bulkDeleteProjects(ids)
            }.onSuccess {
                _feedbackMessage.value = "Deleted ${ids.size} layouts"
            }.onFailure {
                _feedbackMessage.value = "Bulk delete failed"
            }
        }
    }

    fun deleteProject(projectId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            val result = scheduler.run(JobPriority.NORMAL, "Delete room") {
                repository.deleteProject(projectId)
            }
            result.onSuccess {
                _feedbackMessage.value = "Room removed"
                onDeleted()
            }.onFailure {
                _feedbackMessage.value = "Could not remove room"
            }
        }
    }

    fun toggleBookmark(inspiration: DesignInspiration, currentlySaved: Boolean) {
        viewModelScope.launch {
            if (currentlySaved) {
                repository.deleteIdea("idea_${inspiration.key}")
                    .onSuccess { _feedbackMessage.value = "Removed from Saved Boards" }
            } else {
                repository.saveIdea(inspiration)
                    .onSuccess { _feedbackMessage.value = "Saved to your boards" }
                    .onFailure { _feedbackMessage.value = "Could not save idea" }
            }
        }
    }

    fun removeSavedIdea(ideaId: String) {
        viewModelScope.launch {
            repository.deleteIdea(ideaId)
                .onSuccess { _feedbackMessage.value = "Board removed" }
        }
    }

    fun updateProfile(displayName: String, unitSystem: UnitSystem) {
        viewModelScope.launch {
            repository.updateProfile(displayName, unitSystem)
                .onSuccess { _feedbackMessage.value = "Studio preferences updated" }
                .onFailure { _feedbackMessage.value = "Could not update preferences" }
        }
    }

    fun openStarterProject() {
        createProjectFromInspiration(CuratedCatalog.inspirations.first())
    }

    private companion object {
        const val TAG = "RoomCraftVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
