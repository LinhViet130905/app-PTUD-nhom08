package com.example.nhoms8.feature.budgets // Khai báo package thuộc tính năng quản lý ngân sách

import androidx.lifecycle.ViewModel // Lớp cơ sở ViewModel của Jetpack
import androidx.lifecycle.ViewModelProvider // Giao diện tạo Factory khởi tạo ViewModel có tham số
import androidx.lifecycle.viewModelScope // Phạm vi coroutine gắn với vòng đời ViewModel
import com.example.nhoms8.domain.model.BudgetHealthLevel // Enum 4 cấp độ sức khỏe ngân sách (NORMAL, WATCH, WARNING, EXCEEDED)
import com.example.nhoms8.domain.model.BudgetStatusSummary // Model tổng hợp đã chi, còn lại, % sử dụng và cấp độ cảnh báo
import com.example.nhoms8.domain.model.RecordStatus // Enum trạng thái bản ghi giao dịch (ACTIVE, CANCELLED)
import com.example.nhoms8.domain.model.SpendlyBudget // Model cấu hình ngân sách (hạn mức, danh mục, chu kỳ...)
import com.example.nhoms8.domain.model.SpendlyCategory // Enum danh mục chi tiêu
import com.example.nhoms8.domain.model.SpendlyExpense // Model khoản chi
import com.example.nhoms8.domain.model.SpendlyGroup // Model thông tin nhóm/quỹ
import com.example.nhoms8.domain.repository.BudgetRepository // Repository đọc/ghi/xóa cấu hình ngân sách
import com.example.nhoms8.domain.repository.GroupRepository // Repository đọc thông tin nhóm
import com.example.nhoms8.domain.repository.TransactionRepository // Repository đọc danh sách khoản chi của nhóm
import com.example.nhoms8.domain.usecase.SplitCalculationEngine // Engine tính toán mức sử dụng và cấp độ sức khỏe ngân sách
import kotlinx.coroutines.flow.MutableStateFlow // StateFlow có thể cập nhật giá trị từ bên trong
import kotlinx.coroutines.flow.SharingStarted // Chiến lược chia sẻ/kích hoạt luồng của stateIn
import kotlinx.coroutines.flow.StateFlow // Luồng trạng thái chỉ đọc cho UI theo dõi
import kotlinx.coroutines.flow.catch // Bắt lỗi trên Flow để emit giá trị dự phòng an toàn
import kotlinx.coroutines.flow.combine // Gộp nhiều Flow thành một luồng dữ liệu mới
import kotlinx.coroutines.flow.stateIn // Chuyển Cold Flow thành StateFlow gắn với viewModelScope
import kotlinx.coroutines.flow.update // Cập nhật MutableStateFlow an toàn theo giá trị hiện tại
import kotlinx.coroutines.launch // Khởi chạy coroutine bất đồng bộ
import java.util.concurrent.ConcurrentHashMap // Map an toàn luồng để lưu cache StateFlow theo từng groupId

/**
 * Trạng thái giao diện cho màn hình Quản lý Ngân sách nhóm & danh mục (4 cấp độ cảnh báo).
 */
data class BudgetUiState( // Data class chứa toàn bộ trạng thái hiển thị của màn hình quản lý ngân sách
    val groupId: String = "", // ID của nhóm đang xem
    val groupName: String = "", // Tên của nhóm
    val monthlyBudgetLimit: Long = 0L, // Hạn mức ngân sách tổng theo tháng
    val overallSummary: BudgetStatusSummary = BudgetStatusSummary( // Trạng thái tổng hợp của ngân sách tổng nhóm
        budget = SpendlyBudget(name = "Ngân sách tổng nhóm", limitAmount = 0L, category = null),
        spentAmount = 0L,
        remainingAmount = 0L,
        usagePercent = 0f,
        level = BudgetHealthLevel.NORMAL
    ),
    val budgetSummaries: List<BudgetStatusSummary> = emptyList(), // Danh sách trạng thái của từng ngân sách đang hoạt động
    val isLoading: Boolean = true, // Đang tải dữ liệu ban đầu hay không
    val isSaving: Boolean = false, // Đang thực hiện lưu hoặc xóa ngân sách hay không
    val errorMessage: String? = null, // Thông báo lỗi (nếu có)
    val successMessage: String? = null // Thông báo thành công (nếu có)
)

private data class BudgetOpStatus( // Trạng thái nội bộ của các thao tác ghi/xóa ngân sách
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

/**
 * ViewModel quản lý ngân sách tổng nhóm và ngân sách theo từng danh mục,
 * tính toán tiến độ & cảnh báo 4 cấp độ (`NORMAL`, `WATCH`, `WARNING`, `EXCEEDED`).
 */
class BudgetViewModel( // Khởi tạo ViewModel với 3 repository phụ thuộc
    private val groupRepository: GroupRepository,
    private val transactionRepository: TransactionRepository,
    private val budgetRepository: BudgetRepository
) : ViewModel() {

    private val _operationStatus = MutableStateFlow(BudgetOpStatus()) // State nội bộ theo dõi quá trình lưu/xóa và thông báo
    private val budgetFlows = ConcurrentHashMap<String, StateFlow<BudgetUiState>>() // Cache StateFlow theo groupId để tránh tạo lại luồng trùng lặp

    /**
     * Quan sát tổng hợp ngân sách nhóm và danh sách ngân sách cấu hình theo thời gian thực.
     */
    fun observeGroupBudgets(groupId: String): StateFlow<BudgetUiState> {
        if (groupId.isBlank()) { // Nếu groupId rỗng thì trả về StateFlow mặc định với isLoading = false
            return MutableStateFlow(BudgetUiState(groupId = groupId, isLoading = false))
        }

        return budgetFlows.getOrPut(groupId) { // Lấy luồng có sẵn cho groupId hoặc tạo mới nếu chưa có
            combine(
                groupRepository.observeGroup(groupId).catch { emit(null) }, // Theo dõi nhóm; lỗi thì phát null
                transactionRepository.observeExpenses(groupId).catch { emit(emptyList()) }, // Theo dõi khoản chi; lỗi thì phát list rỗng
                budgetRepository.observeBudgets(groupId).catch { emit(emptyList()) }, // Theo dõi ngân sách; lỗi thì phát list rỗng
                _operationStatus // Theo dõi trạng thái lưu/xóa/thông báo
            ) { group, expenses, budgets, opStatus ->
                buildBudgetUiState( // Tổng hợp thành BudgetUiState mới
                    groupId = groupId,
                    group = group,
                    expenses = expenses,
                    budgets = budgets,
                    opStatus = opStatus
                )
            }.stateIn( // Chuyển sang StateFlow duy trì trong 5s sau khi hết subscriber
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = BudgetUiState(groupId = groupId, isLoading = true)
            )
        }
    }

    /**
     * Tạo mới hoặc cập nhật một ngân sách nhóm (`category == null`) hoặc theo danh mục.
     */
    fun upsertBudget(
        groupId: String,
        budgetId: String? = null,
        name: String,
        limitAmount: Long,
        category: SpendlyCategory? = null,
        createdBy: String = "",
        onSuccess: () -> Unit = {}
    ) {
        if (groupId.isBlank()) { // Kiểm tra có groupId hợp lệ chưa
            _operationStatus.update { it.copy(errorMessage = "Chưa xác định quỹ nhóm") }
            return
        }
        if (limitAmount <= 0L) { // Kiểm tra hạn mức phải lớn hơn 0
            _operationStatus.update { it.copy(errorMessage = "Hạn mức ngân sách phải lớn hơn 0 đ") }
            return
        }

        val resolvedName = name.trim().ifBlank { // Chuẩn hóa tên; nếu để trống thì sinh tên theo danh mục hoặc "Ngân sách tổng tháng"
            category?.let { "Ngân sách ${it.label}" } ?: "Ngân sách tổng tháng"
        }

        val budget = SpendlyBudget( // Tạo đối tượng SpendlyBudget để lưu
            budgetId = budgetId.orEmpty().trim(),
            groupId = groupId,
            name = resolvedName,
            limitAmount = limitAmount,
            period = "MONTHLY",
            category = category,
            isActive = true,
            createdBy = createdBy.trim()
        )

        viewModelScope.launch { // Thực thi lưu bất đồng bộ qua budgetRepository
            _operationStatus.value = BudgetOpStatus(isSaving = true)
            budgetRepository.upsertBudget(groupId = groupId, budget = budget)
                .onSuccess { saved -> // Lưu thành công -> tắt isSaving, đặt successMessage và gọi callback onSuccess
                    _operationStatus.value = BudgetOpStatus(
                        isSaving = false,
                        successMessage = "Đã lưu ngân sách \"${saved.name}\""
                    )
                    onSuccess()
                }
                .onFailure { error -> // Lưu thất bại -> tắt isSaving và đặt errorMessage
                    _operationStatus.value = BudgetOpStatus(
                        isSaving = false,
                        errorMessage = error.message ?: "Không thể lưu cấu hình ngân sách"
                    )
                }
        }
    }

    /**
     * Xóa một cấu hình ngân sách khỏi nhóm.
     */
    fun deleteBudget(
        groupId: String,
        budgetId: String,
        onSuccess: () -> Unit = {}
    ) {
        if (groupId.isBlank() || budgetId.isBlank()) { // Kiểm tra đủ mã nhóm và mã ngân sách
            _operationStatus.update { it.copy(errorMessage = "Thiếu mã nhóm hoặc mã ngân sách") }
            return
        }

        viewModelScope.launch { // Thực thi xóa bất đồng bộ qua budgetRepository
            _operationStatus.value = BudgetOpStatus(isSaving = true)
            budgetRepository.deleteBudget(groupId = groupId, budgetId = budgetId)
                .onSuccess { // Xóa thành công -> tắt isSaving, đặt successMessage và gọi callback onSuccess
                    _operationStatus.value = BudgetOpStatus(
                        isSaving = false,
                        successMessage = "Đã xóa ngân sách"
                    )
                    onSuccess()
                }
                .onFailure { error -> // Xóa thất bại -> tắt isSaving và đặt errorMessage
                    _operationStatus.value = BudgetOpStatus(
                        isSaving = false,
                        errorMessage = error.message ?: "Không thể xóa ngân sách"
                    )
                }
        }
    }

    fun clearMessages() { // Xóa errorMessage và successMessage sau khi UI đã hiển thị hoặc đóng banner
        _operationStatus.update { it.copy(errorMessage = null, successMessage = null) }
    }

    private fun buildBudgetUiState( // Tính toán và dựng BudgetUiState hoàn chỉnh từ dữ liệu đầu vào
        groupId: String,
        group: SpendlyGroup?,
        expenses: List<SpendlyExpense>,
        budgets: List<SpendlyBudget>,
        opStatus: BudgetOpStatus
    ): BudgetUiState {
        val activeExpenses = expenses.filter { it.status == RecordStatus.ACTIVE } // Chỉ tính các khoản chi đang hiệu lực (ACTIVE)
        val activeBudgets = budgets.filter { it.isActive } // Chỉ lấy các cấu hình ngân sách đang kích hoạt
        val configuredOverallBudget = activeBudgets.firstOrNull { it.category == null } // Tìm ngân sách tổng nhóm nếu đã cấu hình
        val monthlyLimit = configuredOverallBudget?.limitAmount ?: (group?.monthlyBudgetLimit ?: 0L) // Lấy hạn mức tổng ưu tiên từ ngân sách cấu hình, sau đó tới group

        val effectiveOverallBudget = configuredOverallBudget ?: SpendlyBudget( // Dùng ngân sách tổng đã có hoặc tạo bản tổng hợp mặc định để tính toán
            budgetId = "",
            groupId = groupId,
            name = "Ngân sách tổng tháng",
            limitAmount = monthlyLimit,
            period = "MONTHLY",
            category = null,
            isActive = true,
            createdBy = group?.ownerId.orEmpty()
        )

        val overallSummary = SplitCalculationEngine.computeBudgetSummary( // Tính tổng đã chi, còn lại, % và cấp độ cho ngân sách tổng
            budget = effectiveOverallBudget,
            activeExpenses = activeExpenses
        )

        val budgetSummaries = activeBudgets // Tính trạng thái cho từng ngân sách rồi sắp xếp ưu tiên
            .map { budget ->
                SplitCalculationEngine.computeBudgetSummary(
                    budget = budget,
                    activeExpenses = activeExpenses
                )
            }
            .sortedWith( // 1) Ngân sách tổng (category == null) lên đầu; 2) % dùng cao xuống thấp; 3) cập nhật mới nhất lên trước
                compareBy<BudgetStatusSummary> { it.budget.category != null }
                    .thenByDescending { it.usagePercent }
                    .thenByDescending { it.budget.updatedAtMillis }
            )

        return BudgetUiState( // Trả về state hoàn chỉnh cho UI
            groupId = groupId,
            groupName = group?.name.orEmpty(),
            monthlyBudgetLimit = monthlyLimit,
            overallSummary = overallSummary,
            budgetSummaries = budgetSummaries,
            isLoading = false,
            isSaving = opStatus.isSaving,
            errorMessage = opStatus.errorMessage,
            successMessage = opStatus.successMessage
        )
    }

    companion object { // Factory để ViewModelProvider khởi tạo BudgetViewModel
        fun factory(
            groupRepository: GroupRepository,
            transactionRepository: TransactionRepository,
            budgetRepository: BudgetRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(BudgetViewModel::class.java)) {
                    return BudgetViewModel(
                        groupRepository = groupRepository,
                        transactionRepository = transactionRepository,
                        budgetRepository = budgetRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
