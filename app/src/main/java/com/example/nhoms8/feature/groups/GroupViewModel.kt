package com.example.nhoms8.feature.groups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.nhoms8.data.firestore.FirestoreSpendlyRepository
import com.example.nhoms8.domain.model.ExpenseParticipant
import com.example.nhoms8.domain.model.GroupActivity
import com.example.nhoms8.domain.model.GroupRole
import com.example.nhoms8.domain.model.JoinRequestSubmissionResult
import com.example.nhoms8.domain.model.MemberBalance
import com.example.nhoms8.domain.model.RecordStatus
import com.example.nhoms8.domain.model.SpendlyCategory
import com.example.nhoms8.domain.model.SpendlyExpense
import com.example.nhoms8.domain.model.SpendlyGroup
import com.example.nhoms8.domain.model.SpendlyGroupMember
import com.example.nhoms8.domain.model.SpendlyIncome
import com.example.nhoms8.domain.model.SpendlyJoinRequest
import com.example.nhoms8.domain.model.SpendlyNotification
import com.example.nhoms8.domain.model.SpendlyUser
import com.example.nhoms8.domain.model.SplitMethod
import com.example.nhoms8.domain.repository.GroupRepository
import com.example.nhoms8.domain.repository.TransactionRepository
import com.example.nhoms8.domain.repository.UserRepository
import com.example.nhoms8.domain.usecase.DebtTransfer
import com.example.nhoms8.domain.usecase.SplitCalculationEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Thống kê tài chính tổng hợp cho một quỹ nhóm trên danh sách quỹ.
 */
data class GroupStats(
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L,
    val balance: Long = 0L,
    val transactionCount: Int = 0,
    val budgetRatio: Float = 0f
)

/**
 * Trạng thái giao diện cho màn hình danh sách các quỹ nhóm.
 */
data class GroupListUiState(
    val groups: List<SpendlyGroup> = emptyList(),
    val groupStats: Map<String, GroupStats> = emptyMap(),
    val activeGroupId: String? = null,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val myPendingJoinRequests: List<SpendlyJoinRequest> = emptyList(),
    val pendingApprovalsCountByGroup: Map<String, Int> = emptyMap()
) {
    val filteredGroups: List<SpendlyGroup>
        get() = if (searchQuery.isBlank()) {
            groups
        } else {
            val query = searchQuery.trim()
            groups.filter { group ->
                group.name.contains(query, ignoreCase = true) ||
                    group.description.contains(query, ignoreCase = true) ||
                    group.inviteCode.contains(query, ignoreCase = true)
            }
        }

    fun statsFor(groupId: String): GroupStats = groupStats[groupId] ?: GroupStats()
}

/**
 * Thống kê chi tiêu theo danh mục cho tab Thống kê của nhóm.
 */
data class CategoryBreakdownItem(
    val category: SpendlyCategory,
    val totalAmount: Long,
    val ratio: Float,
    val transactionCount: Int
)

/**
 * Trạng thái chi tiết 6 tab của một quỹ nhóm.
 */
data class GroupDetailUiState(
    val groupId: String = "",
    val group: SpendlyGroup? = null,
    val members: List<SpendlyGroupMember> = emptyList(),
    val expenses: List<SpendlyExpense> = emptyList(),
    val incomes: List<SpendlyIncome> = emptyList(),
    val balances: List<MemberBalance> = emptyList(),
    val activities: List<GroupActivity> = emptyList(),
    val simplifiedTransfers: List<DebtTransfer> = emptyList(),
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L,
    val groupBalance: Long = 0L,
    val budgetRatio: Float = 0f,
    val categoryBreakdown: List<CategoryBreakdownItem> = emptyList(),
    val memberNamesById: Map<String, String> = emptyMap(),
    val isLoading: Boolean = true,
    val isProcessing: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val pendingJoinRequests: List<SpendlyJoinRequest> = emptyList()
)

/**
 * Mục hoạt động nhóm kèm tên quỹ phục vụ hiển thị trong màn hình Thông báo.
 */
data class NotificationActivityItem(
    val activity: GroupActivity,
    val groupName: String
)

private data class OperationStatus(
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

private data class GroupCoreSnapshot(
    val group: SpendlyGroup?,
    val members: List<SpendlyGroupMember>,
    val activities: List<GroupActivity>,
    val pendingJoinRequests: List<SpendlyJoinRequest>
)

private data class GroupLedgerSnapshot(
    val expenses: List<SpendlyExpense>,
    val incomes: List<SpendlyIncome>,
    val balances: List<MemberBalance>
)

private object DefaultSpendlyRepositoryHolder {
    val instance: FirestoreSpendlyRepository by lazy { FirestoreSpendlyRepository() }
}

/**
 * ViewModel quản lý đa quỹ nhóm, thành viên, chi tiết 6 tab và thông báo cho Spendly.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GroupViewModel @JvmOverloads constructor(
    private val userRepository: UserRepository = DefaultSpendlyRepositoryHolder.instance,
    private val groupRepository: GroupRepository = DefaultSpendlyRepositoryHolder.instance,
    private val transactionRepository: TransactionRepository = DefaultSpendlyRepositoryHolder.instance,
    autoBindDefaultUser: Boolean = false
) : ViewModel() {

    private val _currentUser = MutableStateFlow(
        if (autoBindDefaultUser) DEFAULT_OFFLINE_USER else SpendlyUser()
    )
    val currentUser: StateFlow<SpendlyUser> = _currentUser.asStateFlow()

    private val _activeGroupId = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _isBootstrapping = MutableStateFlow(autoBindDefaultUser)
    private val _hasLoadedGroups = MutableStateFlow(!autoBindDefaultUser)
    private val _operationStatus = MutableStateFlow(OperationStatus())

    private val groupDetailFlows = ConcurrentHashMap<String, StateFlow<GroupDetailUiState>>()
    private var bootstrapJob: Job? = null

    private val userProfileSyncFlow: Flow<SpendlyUser?> = _currentUser
        .map { it.uid }
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid.isBlank()) {
                flowOf(null)
            } else {
                userRepository.observeUserProfile(uid).catch { emit(null) }
            }
        }

    private val groupsWithStatsFlow: Flow<Pair<List<SpendlyGroup>, Map<String, GroupStats>>> =
        _currentUser
            .map { it.uid }
            .distinctUntilChanged()
            .flatMapLatest { uid ->
                if (uid.isBlank()) {
                    _hasLoadedGroups.value = true
                    flowOf(emptyList<SpendlyGroup>() to emptyMap())
                } else {
                    groupRepository.observeUserGroups(uid)
                        .catch { error ->
                            _operationStatus.update {
                                it.copy(errorMessage = error.message ?: "Không thể tải danh sách quỹ")
                            }
                            emit(emptyList())
                        }
                        .flatMapLatest { groups ->
                            _hasLoadedGroups.value = true
                            syncActiveGroupSelection(groups)
                            if (groups.isEmpty()) {
                                flowOf(emptyList<SpendlyGroup>() to emptyMap())
                            } else {
                                val perGroupFlows = groups.map { group ->
                                    combine(
                                        transactionRepository.observeExpenses(group.groupId)
                                            .catch { emit(emptyList()) },
                                        transactionRepository.observeIncomes(group.groupId)
                                            .catch { emit(emptyList()) }
                                    ) { expenses, incomes ->
                                        group.groupId to computeGroupStats(group, expenses, incomes)
                                    }
                                }
                                combine(perGroupFlows) { statsEntries ->
                                    groups to statsEntries.toMap()
                                }
                            }
                        }
                }
            }

    private val listMetaFlow = combine(
        _activeGroupId,
        _searchQuery,
        _isBootstrapping,
        _hasLoadedGroups,
        _operationStatus
    ) { activeId, query, bootstrapping, hasLoaded, opStatus ->
        ListMetaState(
            activeGroupId = activeId,
            searchQuery = query,
            isBootstrapping = bootstrapping,
            hasLoadedGroups = hasLoaded,
            operationStatus = opStatus
        )
    }

    val myPendingJoinRequests: StateFlow<List<SpendlyJoinRequest>> = _currentUser
        .map { it.uid }
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid.isBlank()) {
                flowOf(emptyList())
            } else {
                groupRepository.observeUserJoinRequests(uid).catch { emit(emptyList()) }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    val incomingJoinRequestsForManager: StateFlow<List<SpendlyJoinRequest>> = _currentUser
        .map { it.uid }
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid.isBlank()) {
                flowOf(emptyList())
            } else {
                groupRepository.observeUserGroups(uid)
                    .catch { emit(emptyList()) }
                    .flatMapLatest { groups ->
                        if (groups.isEmpty()) {
                            flowOf(emptyList())
                        } else {
                            val perGroupFlows = groups.map { group ->
                                combine(
                                    groupRepository.observeGroupMembers(group.groupId)
                                        .catch { emit(emptyList()) },
                                    groupRepository.observeGroupJoinRequests(group.groupId)
                                        .catch { emit(emptyList()) }
                                ) { members, requests ->
                                    val canManage = group.ownerId == uid ||
                                        members.any { it.userId == uid && it.role.canManageGroup() }
                                    if (canManage) requests else emptyList()
                                }
                            }
                            combine(perGroupFlows) { chunks ->
                                chunks.asSequence()
                                    .flatMap { it.asSequence() }
                                    .sortedByDescending { it.createdAtMillis }
                                    .toList()
                            }
                        }
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    private val joinRequestsOverviewFlow = combine(
        myPendingJoinRequests,
        incomingJoinRequestsForManager
    ) { myPending, incoming ->
        myPending to incoming.groupingBy { it.groupId }.eachCount()
    }

    val groupsUiState: StateFlow<GroupListUiState> = combine(
        groupsWithStatsFlow,
        listMetaFlow,
        joinRequestsOverviewFlow
    ) { (groups, statsMap), meta, (myPendingRequests, pendingApprovalsByGroup) ->
        GroupListUiState(
            groups = groups,
            groupStats = statsMap,
            activeGroupId = meta.activeGroupId ?: groups.firstOrNull()?.groupId,
            searchQuery = meta.searchQuery,
            isLoading = !meta.hasLoadedGroups || (meta.isBootstrapping && groups.isEmpty()),
            isSubmitting = meta.operationStatus.isSubmitting,
            errorMessage = meta.operationStatus.errorMessage,
            successMessage = meta.operationStatus.successMessage,
            myPendingJoinRequests = myPendingRequests,
            pendingApprovalsCountByGroup = pendingApprovalsByGroup
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = GroupListUiState()
    )

    val notifications: StateFlow<List<SpendlyNotification>> = _currentUser
        .map { it.uid }
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid.isBlank()) {
                flowOf(emptyList())
            } else {
                userRepository.observeNotifications(uid).catch { emit(emptyList()) }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    val unreadNotificationsCount: StateFlow<Int> = notifications
        .map { list -> list.count { !it.isRead } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = 0
        )

    val recentActivities: StateFlow<List<NotificationActivityItem>> = _currentUser
        .map { it.uid }
        .distinctUntilChanged()
        .flatMapLatest { uid ->
            if (uid.isBlank()) {
                flowOf(emptyList())
            } else {
                groupRepository.observeUserGroups(uid)
                    .catch { emit(emptyList()) }
                    .flatMapLatest { groups ->
                        if (groups.isEmpty()) {
                            flowOf(emptyList())
                        } else {
                            val activityFlows = groups.map { group ->
                                groupRepository.observeGroupActivities(group.groupId)
                                    .catch { emit(emptyList()) }
                                    .map { items ->
                                        items.map { activity ->
                                            NotificationActivityItem(
                                                activity = activity,
                                                groupName = group.name
                                            )
                                        }
                                    }
                            }
                            combine(activityFlows) { chunks ->
                                chunks.asSequence()
                                    .flatMap { it.asSequence() }
                                    .sortedByDescending { it.activity.createdAtMillis }
                                    .take(30)
                                    .toList()
                            }
                        }
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            userProfileSyncFlow.collect { profile ->
                val current = _currentUser.value
                if (profile != null && profile.uid == current.uid) {
                    _currentUser.value = if (profile.email.isBlank() && current.email.isNotBlank()) {
                        profile.copy(email = current.email)
                    } else {
                        profile
                    }
                }
            }
        }
        if (autoBindDefaultUser) {
            bindUser(DEFAULT_OFFLINE_USER)
        }
    }

    /**
     * Xóa sạch trạng thái phiên nhóm khi người dùng đăng xuất.
     */
    fun resetSession() {
        bootstrapJob?.cancel()
        _currentUser.value = SpendlyUser()
        _activeGroupId.value = null
        _searchQuery.value = ""
        _hasLoadedGroups.value = true
        _isBootstrapping.value = false
        _operationStatus.value = OperationStatus()
        groupDetailFlows.clear()
    }

    /**
     * Gắn người dùng hiện tại, đồng bộ hồ sơ lên Firestore và tự khởi tạo quỹ mẫu nếu chưa có nhóm nào.
     */
    fun bindUser(user: SpendlyUser) {
        val sanitized = if (user.uid.isBlank()) DEFAULT_OFFLINE_USER else user
        val isUserChanged = _currentUser.value.uid != sanitized.uid
        _currentUser.value = sanitized
        if (isUserChanged) {
            _activeGroupId.value = null
            _hasLoadedGroups.value = false
        }

        bootstrapJob?.cancel()
        bootstrapJob = viewModelScope.launch {
            _isBootstrapping.value = true
            val ensuredResult = userRepository.ensureUserProfile(
                uid = sanitized.uid,
                fullName = sanitized.fullName,
                email = sanitized.email,
                phone = sanitized.phone
            )
            val resolvedUser = ensuredResult.getOrNull() ?: sanitized
            if (_currentUser.value.uid == resolvedUser.uid) {
                _currentUser.value = resolvedUser
            }
            groupRepository.seedStarterGroupIfEmpty(resolvedUser)
                .onSuccess { seeded ->
                    if (seeded != null && _activeGroupId.value == null) {
                        _activeGroupId.value = seeded.groupId
                    }
                }
                .onFailure { error ->
                    _operationStatus.update {
                        it.copy(errorMessage = error.message)
                    }
                }
            _isBootstrapping.value = false
        }
    }

    /**
     * Cập nhật hồ sơ cá nhân của tài khoản chủ đang đăng nhập (`users/{uid}`) và đồng bộ ngay trạng thái UI.
     */
    fun updateCurrentUserProfile(
        fullName: String,
        phone: String,
        avatarUrl: String? = null,
        onSuccess: (SpendlyUser) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val current = _currentUser.value
        if (current.uid.isBlank()) {
            val message = "Vui lòng đăng nhập để chỉnh sửa thông tin cá nhân"
            _operationStatus.update { it.copy(isSubmitting = false, errorMessage = message) }
            onError(message)
            return
        }

        val validationError = validateProfileInput(fullName, phone)
        if (validationError != null) {
            _operationStatus.update { it.copy(isSubmitting = false, errorMessage = validationError) }
            onError(validationError)
            return
        }

        val trimmedName = fullName.trim()
        val trimmedPhone = phone.trim()
        val trimmedAvatar = avatarUrl?.trim()

        viewModelScope.launch {
            _operationStatus.update {
                it.copy(isSubmitting = true, errorMessage = null, successMessage = null)
            }
            userRepository.updateUserProfile(
                uid = current.uid,
                fullName = trimmedName,
                phone = trimmedPhone,
                avatarUrl = trimmedAvatar
            ).onSuccess {
                val updatedUser = current.copy(
                    fullName = trimmedName,
                    phone = trimmedPhone,
                    avatarUrl = trimmedAvatar ?: current.avatarUrl,
                    updatedAtMillis = System.currentTimeMillis()
                )
                if (_currentUser.value.uid == updatedUser.uid) {
                    _currentUser.value = updatedUser
                }
                _operationStatus.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = null,
                        successMessage = "Đã cập nhật thông tin cá nhân"
                    )
                }
                onSuccess(updatedUser)
            }.onFailure { error ->
                val message = error.message ?: "Không thể cập nhật thông tin cá nhân"
                _operationStatus.update {
                    it.copy(isSubmitting = false, errorMessage = message)
                }
                onError(message)
            }
        }
    }

    /**
     * Liên kết tài khoản MockBank vào hồ sơ người dùng hiện tại (`users/{uid}`) và đồng bộ sang các nhóm đã tham gia.
     */
    fun updateLinkedBankAccount(
        bankAccountNumber: String,
        bankOwnerName: String,
        onSuccess: (SpendlyUser) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val current = _currentUser.value
        if (current.uid.isBlank()) {
            val message = "Vui lòng đăng nhập để liên kết tài khoản MockBank"
            _operationStatus.update { it.copy(isSubmitting = false, errorMessage = message) }
            onError(message)
            return
        }
        val trimmedAccount = bankAccountNumber.trim()
        val trimmedOwner = bankOwnerName.trim()
        if (trimmedAccount.isBlank()) {
            val message = "Số tài khoản MockBank không được để trống"
            _operationStatus.update { it.copy(isSubmitting = false, errorMessage = message) }
            onError(message)
            return
        }
        if (trimmedOwner.isBlank()) {
            val message = "Tên chủ tài khoản MockBank không được để trống"
            _operationStatus.update { it.copy(isSubmitting = false, errorMessage = message) }
            onError(message)
            return
        }

        viewModelScope.launch {
            _operationStatus.update {
                it.copy(isSubmitting = true, errorMessage = null, successMessage = null)
            }
            userRepository.updateLinkedBankAccount(
                uid = current.uid,
                bankAccountNumber = trimmedAccount,
                bankOwnerName = trimmedOwner
            ).onSuccess {
                val updatedUser = current.copy(
                    bankAccountNumber = trimmedAccount,
                    bankOwnerName = trimmedOwner,
                    updatedAtMillis = System.currentTimeMillis()
                )
                if (_currentUser.value.uid == updatedUser.uid) {
                    _currentUser.value = updatedUser
                }
                _operationStatus.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = null,
                        successMessage = "Đã liên kết tài khoản MockBank $trimmedAccount"
                    )
                }
                onSuccess(updatedUser)
            }.onFailure { error ->
                val message = error.message ?: "Không thể liên kết tài khoản MockBank"
                _operationStatus.update {
                    it.copy(isSubmitting = false, errorMessage = message)
                }
                onError(message)
            }
        }
    }

    /**
     * Hủy liên kết tài khoản MockBank khỏi hồ sơ người dùng hiện tại và các nhóm đã tham gia.
     */
    fun unlinkBankAccount(
        onSuccess: (SpendlyUser) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val current = _currentUser.value
        if (current.uid.isBlank()) {
            val message = "Vui lòng đăng nhập để hủy liên kết tài khoản MockBank"
            _operationStatus.update { it.copy(isSubmitting = false, errorMessage = message) }
            onError(message)
            return
        }

        viewModelScope.launch {
            _operationStatus.update {
                it.copy(isSubmitting = true, errorMessage = null, successMessage = null)
            }
            userRepository.updateLinkedBankAccount(
                uid = current.uid,
                bankAccountNumber = "",
                bankOwnerName = ""
            ).onSuccess {
                val updatedUser = current.copy(
                    bankAccountNumber = "",
                    bankOwnerName = "",
                    updatedAtMillis = System.currentTimeMillis()
                )
                if (_currentUser.value.uid == updatedUser.uid) {
                    _currentUser.value = updatedUser
                }
                _operationStatus.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = null,
                        successMessage = "Đã hủy liên kết tài khoản MockBank"
                    )
                }
                onSuccess(updatedUser)
            }.onFailure { error ->
                val message = error.message ?: "Không thể hủy liên kết tài khoản MockBank"
                _operationStatus.update {
                    it.copy(isSubmitting = false, errorMessage = message)
                }
                onError(message)
            }
        }
    }

    /**
     * Ghi nhận khoản nạp quỹ sau khi giao dịch QR MockBank đã xác nhận thanh toán.
     */
    fun recordFundQrIncome(
        groupId: String,
        amountVnd: Long,
        title: String = "Nạp quỹ qua QR MockBank",
        note: String = "",
        transactionId: String = "",
        payerId: String = _currentUser.value.uid,
        payerName: String = _currentUser.value.fullName,
        onSuccess: (SpendlyIncome) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (groupId.isBlank()) {
            val message = "Không xác định được quỹ nhóm để ghi nhận nạp tiền"
            _operationStatus.update { it.copy(isSubmitting = false, errorMessage = message) }
            onError(message)
            return
        }
        if (amountVnd <= 0L) {
            val message = "Số tiền nạp quỹ phải lớn hơn 0"
            _operationStatus.update { it.copy(isSubmitting = false, errorMessage = message) }
            onError(message)
            return
        }

        val current = _currentUser.value
        val resolvedPayerId = payerId.trim().ifBlank { current.uid }.ifBlank { "system" }
        val resolvedPayerName = payerName.trim().ifBlank { current.fullName }.ifBlank { "Thành viên" }
        val resolvedCreatedBy = current.uid.ifBlank { resolvedPayerId }
        val resolvedTitle = title.trim().ifBlank { "Nạp quỹ qua QR MockBank" }
        val description = buildList {
            if (transactionId.isNotBlank()) add("Mã GD MockBank: ${transactionId.trim()}")
            if (note.isNotBlank()) add(note.trim())
        }.joinToString(" • ")
        val now = System.currentTimeMillis()

        val income = SpendlyIncome(
            groupId = groupId,
            title = resolvedTitle,
            amount = amountVnd,
            payerId = resolvedPayerId,
            payerName = resolvedPayerName,
            category = SpendlyCategory.OTHER,
            description = description,
            incomeDateMillis = now,
            createdBy = resolvedCreatedBy,
            createdAtMillis = now,
            status = RecordStatus.ACTIVE,
            isFundContribution = true
        )

        viewModelScope.launch {
            _operationStatus.update {
                it.copy(isSubmitting = true, errorMessage = null, successMessage = null)
            }
            transactionRepository.createIncome(groupId = groupId, income = income)
                .onSuccess { savedIncome ->
                    _operationStatus.update {
                        it.copy(
                            isSubmitting = false,
                            errorMessage = null,
                            successMessage = "Đã ghi nhận nạp quỹ ${savedIncome.title}"
                        )
                    }
                    onSuccess(savedIncome)
                }
                .onFailure { error ->
                    val message = error.message ?: "Không thể ghi nhận khoản nạp quỹ"
                    _operationStatus.update {
                        it.copy(isSubmitting = false, errorMessage = message)
                    }
                    onError(message)
                }
        }
    }

    /**
     * Ghi nhận khoản chi giải ngân hàng loạt từ quỹ nhóm lên Firestore để trừ số dư quỹ tương ứng.
     */
    fun recordFundDisbursement(
        groupId: String,
        title: String,
        totalAmountVnd: Long,
        recipientSplits: List<Pair<SpendlyGroupMember, Long>>,
        batchId: String,
        actorId: String = _currentUser.value.uid,
        actorName: String = _currentUser.value.fullName,
        onSuccess: (SpendlyExpense) -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        if (groupId.isBlank()) {
            val message = "Không xác định được quỹ nhóm để ghi nhận giải ngân"
            _operationStatus.update { it.copy(isSubmitting = false, errorMessage = message) }
            onError(message)
            return
        }
        val cleanBatchId = batchId.trim()
        if (cleanBatchId.isBlank()) {
            val message = "Mã đợt giải ngân (batchId) không được để trống"
            _operationStatus.update { it.copy(isSubmitting = false, errorMessage = message) }
            onError(message)
            return
        }
        if (totalAmountVnd <= 0L || recipientSplits.isEmpty()) {
            val message = "Số tiền và danh sách người nhận giải ngân phải hợp lệ"
            _operationStatus.update { it.copy(isSubmitting = false, errorMessage = message) }
            onError(message)
            return
        }
        if (recipientSplits.any { it.first.userId.isBlank() || it.second <= 0L }) {
            val message = "Mỗi thành viên nhận giải ngân cần có mã hợp lệ và số tiền lớn hơn 0"
            _operationStatus.update { it.copy(isSubmitting = false, errorMessage = message) }
            onError(message)
            return
        }

        val mergedSplits = linkedMapOf<String, Pair<SpendlyGroupMember, Long>>()
        recipientSplits.forEach { (member, amount) ->
            val existing = mergedSplits[member.userId]
            if (existing == null) {
                mergedSplits[member.userId] = member to amount
            } else {
                mergedSplits[member.userId] = existing.first to (existing.second + amount)
            }
        }
        val splitList = mergedSplits.values.toList()
        val splitsSum = splitList.sumOf { it.second }
        if (splitsSum != totalAmountVnd) {
            val message = "Tổng tiền giải ngân ($totalAmountVnd) không khớp tổng chia thành viên ($splitsSum)"
            _operationStatus.update { it.copy(isSubmitting = false, errorMessage = message) }
            onError(message)
            return
        }

        val current = _currentUser.value
        val resolvedActorId = actorId.trim().ifBlank { current.uid }.ifBlank { "system" }
        val resolvedActorName = actorName.trim().ifBlank { current.fullName }.ifBlank { "Thủ quỹ" }
        val resolvedTitle = title.trim().ifBlank { "Giải ngân quỹ nhóm ($cleanBatchId)" }
        val detailSummary = splitList.joinToString("; ") { (member, amount) ->
            val memberName = member.displayName.ifBlank { member.userId }
            val bankSuffix = if (member.bankAccountNumber.isNotBlank()) " (${member.bankAccountNumber})" else ""
            "$memberName$bankSuffix: ${formatVndForNote(amount)}"
        }
        val description = "Giải ngân quỹ MockBank • Batch: $cleanBatchId • Người nhận: $detailSummary"

        val participants = splitList.map { (member, shareVnd) ->
            ExpenseParticipant(
                userId = member.userId,
                displayName = member.displayName.ifBlank { member.userId },
                shareAmount = shareVnd,
                percentage = (shareVnd.toDouble() / totalAmountVnd.toDouble()) * 100.0,
                paidAmount = shareVnd
            )
        }

        val now = System.currentTimeMillis()
        val expense = SpendlyExpense(
            groupId = groupId,
            title = resolvedTitle,
            amount = totalAmountVnd,
            category = SpendlyCategory.OTHER,
            payerId = resolvedActorId,
            payerName = resolvedActorName,
            createdBy = resolvedActorId,
            splitType = SplitMethod.CUSTOM,
            description = description,
            expenseDateMillis = now,
            createdAtMillis = now,
            updatedAtMillis = now,
            status = RecordStatus.ACTIVE
        )

        viewModelScope.launch {
            _operationStatus.update {
                it.copy(isSubmitting = true, errorMessage = null, successMessage = null)
            }
            transactionRepository.createExpenseWithParticipants(
                groupId = groupId,
                expense = expense,
                participants = participants
            ).onSuccess { savedExpense ->
                _operationStatus.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = null,
                        successMessage = "Đã ghi nhận giải ngân ${savedExpense.title}"
                    )
                }
                onSuccess(savedExpense)
            }.onFailure { error ->
                val message = error.message ?: "Không thể ghi nhận khoản chi giải ngân"
                _operationStatus.update {
                    it.copy(isSubmitting = false, errorMessage = message)
                }
                onError(message)
            }
        }
    }

    /**
     * Theo dõi trạng thái chi tiết 6 tab của một quỹ nhóm theo thời gian thực.
     */
    fun observeGroupDetail(groupId: String): StateFlow<GroupDetailUiState> {
        if (groupId.isBlank()) {
            return MutableStateFlow(GroupDetailUiState(isLoading = false))
        }
        return groupDetailFlows.getOrPut(groupId) {
            val coreFlow = combine(
                groupRepository.observeGroup(groupId).catch { emit(null) },
                groupRepository.observeGroupMembers(groupId).catch { emit(emptyList()) },
                groupRepository.observeGroupActivities(groupId).catch { emit(emptyList()) },
                groupRepository.observeGroupJoinRequests(groupId).catch { emit(emptyList()) }
            ) { group, members, activities, pendingJoinRequests ->
                GroupCoreSnapshot(
                    group = group,
                    members = members,
                    activities = activities,
                    pendingJoinRequests = pendingJoinRequests
                )
            }

            val ledgerFlow = combine(
                transactionRepository.observeExpenses(groupId).catch { emit(emptyList()) },
                transactionRepository.observeIncomes(groupId).catch { emit(emptyList()) },
                transactionRepository.observeMemberBalances(groupId).catch { emit(emptyList()) }
            ) { expenses, incomes, balances ->
                GroupLedgerSnapshot(expenses = expenses, incomes = incomes, balances = balances)
            }

            combine(coreFlow, ledgerFlow, _operationStatus) { core, ledger, opStatus ->
                buildGroupDetailUiState(
                    groupId = groupId,
                    core = core,
                    ledger = ledger,
                    opStatus = opStatus
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = GroupDetailUiState(groupId = groupId, isLoading = true)
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearMessages() {
        _operationStatus.update { it.copy(errorMessage = null, successMessage = null) }
    }

    fun setActiveGroup(groupId: String) {
        if (groupId.isNotBlank()) {
            _activeGroupId.value = groupId
        }
    }

    fun markNotificationRead(notificationId: String) {
        val uid = _currentUser.value.uid
        if (uid.isBlank() || notificationId.isBlank()) return
        viewModelScope.launch {
            userRepository.markNotificationRead(uid, notificationId)
        }
    }

    fun markAllNotificationsRead() {
        val uid = _currentUser.value.uid
        val unreadIds = notifications.value.filter { !it.isRead }.map { it.id }
        if (uid.isBlank() || unreadIds.isEmpty()) return
        viewModelScope.launch {
            unreadIds.forEach { id ->
                userRepository.markNotificationRead(uid, id)
            }
        }
    }

    fun createGroup(
        name: String,
        description: String,
        monthlyBudgetLimit: Long,
        onSuccess: (SpendlyGroup) -> Unit = {}
    ) {
        viewModelScope.launch {
            _operationStatus.value = OperationStatus(isSubmitting = true)
            groupRepository.createGroup(
                owner = _currentUser.value,
                name = name,
                description = description,
                monthlyBudgetLimit = monthlyBudgetLimit
            ).onSuccess { created ->
                _activeGroupId.value = created.groupId
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    successMessage = "Đã tạo quỹ \"${created.name}\" (Mã: ${created.inviteCode})"
                )
                onSuccess(created)
            }.onFailure { error ->
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    errorMessage = error.message ?: "Không thể tạo quỹ nhóm mới"
                )
            }
        }
    }

    fun joinGroup(
        inviteCode: String,
        onSuccess: (SpendlyGroup) -> Unit = {}
    ) {
        viewModelScope.launch {
            _operationStatus.value = OperationStatus(isSubmitting = true)
            groupRepository.joinGroupByInviteCode(
                user = _currentUser.value,
                inviteCode = inviteCode
            ).onSuccess { joined ->
                _activeGroupId.value = joined.groupId
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    successMessage = "Đã tham gia quỹ \"${joined.name}\""
                )
                onSuccess(joined)
            }.onFailure { error ->
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    errorMessage = error.message ?: "Không thể tham gia quỹ bằng mã mời"
                )
            }
        }
    }

    fun requestJoinGroup(
        inviteCode: String,
        onPendingApproval: (SpendlyJoinRequest, Boolean) -> Unit = { _, _ -> },
        onAlreadyMember: (SpendlyGroup) -> Unit = {}
    ) {
        viewModelScope.launch {
            _operationStatus.value = OperationStatus(isSubmitting = true)
            groupRepository.requestJoinGroupByInviteCode(
                user = _currentUser.value,
                inviteCode = inviteCode
            ).onSuccess { result ->
                when (result) {
                    is JoinRequestSubmissionResult.AlreadyMember -> {
                        _activeGroupId.value = result.group.groupId
                        _operationStatus.value = OperationStatus(
                            isSubmitting = false,
                            successMessage = "Bạn đã là thành viên của quỹ \"${result.group.name}\""
                        )
                        onAlreadyMember(result.group)
                    }

                    is JoinRequestSubmissionResult.PendingApproval -> {
                        val message = if (result.alreadyPending) {
                            "Yêu cầu tham gia quỹ \"${result.request.groupName}\" đã được gửi trước đó và đang chờ Thủ quỹ duyệt"
                        } else {
                            "Đã gửi yêu cầu tham gia quỹ \"${result.request.groupName}\" — Đang chờ Thủ quỹ duyệt"
                        }
                        _operationStatus.value = OperationStatus(
                            isSubmitting = false,
                            successMessage = message
                        )
                        onPendingApproval(result.request, result.alreadyPending)
                    }
                }
            }.onFailure { error ->
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    errorMessage = error.message ?: "Không thể gửi yêu cầu tham gia quỹ"
                )
            }
        }
    }

    fun approveJoinRequest(
        groupId: String,
        requestUserId: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _operationStatus.value = OperationStatus(isSubmitting = true)
            groupRepository.approveJoinRequest(
                groupId = groupId,
                requestUserId = requestUserId,
                reviewer = _currentUser.value
            ).onSuccess { member ->
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    successMessage = "Đã duyệt ${member.displayName} vào quỹ"
                )
                onSuccess()
            }.onFailure { error ->
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    errorMessage = error.message ?: "Không thể duyệt yêu cầu tham gia"
                )
            }
        }
    }

    fun rejectJoinRequest(
        groupId: String,
        requestUserId: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _operationStatus.value = OperationStatus(isSubmitting = true)
            groupRepository.rejectJoinRequest(
                groupId = groupId,
                requestUserId = requestUserId,
                reviewer = _currentUser.value
            ).onSuccess {
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    successMessage = "Đã từ chối yêu cầu tham gia quỹ"
                )
                onSuccess()
            }.onFailure { error ->
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    errorMessage = error.message ?: "Không thể từ chối yêu cầu tham gia"
                )
            }
        }
    }

    fun cancelJoinRequest(
        groupId: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _operationStatus.value = OperationStatus(isSubmitting = true)
            groupRepository.cancelJoinRequest(
                groupId = groupId,
                userId = _currentUser.value.uid
            ).onSuccess {
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    successMessage = "Đã hủy yêu cầu tham gia quỹ"
                )
                onSuccess()
            }.onFailure { error ->
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    errorMessage = error.message ?: "Không thể hủy yêu cầu tham gia"
                )
            }
        }
    }

    fun addManualMember(
        groupId: String,
        name: String,
        phone: String = "",
        role: GroupRole = GroupRole.MEMBER,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _operationStatus.value = OperationStatus(isSubmitting = true)
            groupRepository.addManualMember(
                groupId = groupId,
                actorId = _currentUser.value.uid,
                displayName = name,
                phone = phone,
                role = role
            ).onSuccess { member ->
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    successMessage = "Đã thêm thành viên ${member.displayName}"
                )
                onSuccess()
            }.onFailure { error ->
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    errorMessage = error.message ?: "Không thể thêm thành viên"
                )
            }
        }
    }

    fun updateMemberRole(
        groupId: String,
        userId: String,
        role: GroupRole,
        canAddExpense: Boolean = role != GroupRole.VIEWER,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _operationStatus.value = OperationStatus(isSubmitting = true)
            groupRepository.updateMemberRole(
                groupId = groupId,
                targetUserId = userId,
                role = role,
                canAddExpense = canAddExpense
            ).onSuccess {
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    successMessage = "Đã cập nhật vai trò thành ${role.label}"
                )
                onSuccess()
            }.onFailure { error ->
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    errorMessage = error.message ?: "Không thể cập nhật quyền thành viên"
                )
            }
        }
    }

    fun removeOrLeaveGroup(
        groupId: String,
        userId: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _operationStatus.value = OperationStatus(isSubmitting = true)
            groupRepository.removeOrLeaveGroup(
                groupId = groupId,
                targetUserId = userId
            ).onSuccess {
                val isSelfLeave = userId == _currentUser.value.uid
                if (isSelfLeave && _activeGroupId.value == groupId) {
                    _activeGroupId.value = null
                }
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    successMessage = if (isSelfLeave) {
                        "Bạn đã rời khỏi quỹ nhóm"
                    } else {
                        "Đã xóa thành viên khỏi nhóm"
                    }
                )
                onSuccess()
            }.onFailure { error ->
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    errorMessage = error.message ?: "Không thể cập nhật thành viên nhóm"
                )
            }
        }
    }

    fun updateGroupSettings(
        groupId: String,
        name: String,
        description: String,
        monthlyBudgetLimit: Long,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _operationStatus.value = OperationStatus(isSubmitting = true)
            groupRepository.updateGroupSettings(
                groupId = groupId,
                name = name,
                description = description,
                monthlyBudgetLimit = monthlyBudgetLimit
            ).onSuccess {
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    successMessage = "Đã lưu cài đặt quỹ nhóm"
                )
                onSuccess()
            }.onFailure { error ->
                _operationStatus.value = OperationStatus(
                    isSubmitting = false,
                    errorMessage = error.message ?: "Không thể cập nhật cài đặt quỹ"
                )
            }
        }
    }

    private fun syncActiveGroupSelection(groups: List<SpendlyGroup>) {
        val currentActive = _activeGroupId.value
        val validIds = groups.map { it.groupId }
        if (currentActive == null || currentActive !in validIds) {
            _activeGroupId.value = validIds.firstOrNull()
        }
    }

    private fun computeGroupStats(
        group: SpendlyGroup,
        expenses: List<SpendlyExpense>,
        incomes: List<SpendlyIncome>
    ): GroupStats {
        val activeExpenses = expenses.filter { it.status == RecordStatus.ACTIVE }
        val activeIncomes = incomes.filter { it.status == RecordStatus.ACTIVE }
        val totalExpense = activeExpenses.sumOf { it.amount }
        val totalIncome = activeIncomes.sumOf { it.amount }
        val balance = totalIncome - totalExpense
        val txCount = activeExpenses.size + activeIncomes.size
        val budgetRatio = if (group.monthlyBudgetLimit > 0L) {
            (totalExpense.toFloat() / group.monthlyBudgetLimit.toFloat()).coerceAtLeast(0f)
        } else {
            0f
        }
        return GroupStats(
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            balance = balance,
            transactionCount = txCount,
            budgetRatio = budgetRatio
        )
    }

    private fun buildGroupDetailUiState(
        groupId: String,
        core: GroupCoreSnapshot,
        ledger: GroupLedgerSnapshot,
        opStatus: OperationStatus
    ): GroupDetailUiState {
        val activeExpenses = ledger.expenses.filter { it.status == RecordStatus.ACTIVE }
        val activeIncomes = ledger.incomes.filter { it.status == RecordStatus.ACTIVE }
        val totalExpense = activeExpenses.sumOf { it.amount }
        val totalIncome = activeIncomes.sumOf { it.amount }
        val groupBalance = totalIncome - totalExpense
        val monthlyLimit = core.group?.monthlyBudgetLimit ?: 0L
        val budgetRatio = if (monthlyLimit > 0L) {
            (totalExpense.toFloat() / monthlyLimit.toFloat()).coerceAtLeast(0f)
        } else {
            0f
        }

        val netBalanceMap = ledger.balances.associate { it.userId to it.netBalance }
        val simplifiedTransfers = SplitCalculationEngine.computeGreedySettlements(netBalanceMap)

        val categoryBreakdown = if (totalExpense <= 0L) {
            emptyList()
        } else {
            activeExpenses
                .groupBy { it.category }
                .map { (category, items) ->
                    val sum = items.sumOf { it.amount }
                    CategoryBreakdownItem(
                        category = category,
                        totalAmount = sum,
                        ratio = (sum.toFloat() / totalExpense.toFloat()).coerceIn(0f, 1f),
                        transactionCount = items.size
                    )
                }
                .sortedByDescending { it.totalAmount }
        }

        val nameMap = linkedMapOf<String, String>()
        ledger.expenses.forEach { expense ->
            if (expense.payerId.isNotBlank() && expense.payerName.isNotBlank()) {
                nameMap[expense.payerId] = expense.payerName
            }
        }
        ledger.incomes.forEach { income ->
            if (income.payerId.isNotBlank() && income.payerName.isNotBlank()) {
                nameMap[income.payerId] = income.payerName
            }
        }
        core.activities.forEach { activity ->
            if (activity.actorId.isNotBlank() && activity.actorName.isNotBlank()) {
                nameMap[activity.actorId] = activity.actorName
            }
        }
        core.members.forEach { member ->
            if (member.userId.isNotBlank() && member.displayName.isNotBlank()) {
                nameMap[member.userId] = member.displayName
            }
        }

        return GroupDetailUiState(
            groupId = groupId,
            group = core.group,
            members = core.members,
            expenses = ledger.expenses,
            incomes = ledger.incomes,
            balances = ledger.balances,
            activities = core.activities,
            simplifiedTransfers = simplifiedTransfers,
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            groupBalance = groupBalance,
            budgetRatio = budgetRatio,
            categoryBreakdown = categoryBreakdown,
            memberNamesById = nameMap,
            isLoading = false,
            isProcessing = opStatus.isSubmitting,
            errorMessage = opStatus.errorMessage,
            successMessage = opStatus.successMessage,
            pendingJoinRequests = core.pendingJoinRequests
        )
    }

    private data class ListMetaState(
        val activeGroupId: String?,
        val searchQuery: String,
        val isBootstrapping: Boolean,
        val hasLoadedGroups: Boolean,
        val operationStatus: OperationStatus
    )

    companion object {
        /**
         * Kiểm tra hợp lệ họ tên & số điện thoại của tài khoản chủ trước khi lưu.
         * Trả về thông báo lỗi tiếng Việt hoặc `null` nếu hợp lệ.
         */
        fun validateProfileInput(fullName: String, phone: String): String? {
            val trimmedName = fullName.trim()
            if (trimmedName.isEmpty()) {
                return "Vui lòng nhập họ và tên"
            }
            if (trimmedName.length < 2) {
                return "Họ và tên cần có ít nhất 2 ký tự"
            }

            val trimmedPhone = phone.trim()
            if (trimmedPhone.isNotEmpty()) {
                val normalized = trimmedPhone
                    .replace(" ", "")
                    .replace("-", "")
                    .replace(".", "")
                val digitsOnly = if (normalized.startsWith("+")) normalized.drop(1) else normalized
                if (digitsOnly.length !in 9..15 || !digitsOnly.all { it.isDigit() }) {
                    return "Số điện thoại không hợp lệ (cần 9–15 chữ số)"
                }
            }
            return null
        }

        private fun formatVndForNote(amountVnd: Long): String {
            val formatted = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")).format(amountVnd)
            return "$formatted đ"
        }

        val DEFAULT_OFFLINE_USER = SpendlyUser(
            uid = "user_hung",
            fullName = "Lê Văn Hùng",
            email = "hung.le@spendly.vn",
            phone = "0912 345 678",
            isActive = true
        )

        fun factory(
            userRepository: UserRepository,
            groupRepository: GroupRepository,
            transactionRepository: TransactionRepository,
            autoBindDefaultUser: Boolean = false
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return GroupViewModel(
                    userRepository = userRepository,
                    groupRepository = groupRepository,
                    transactionRepository = transactionRepository,
                    autoBindDefaultUser = autoBindDefaultUser
                ) as T
            }
        }
    }
}
