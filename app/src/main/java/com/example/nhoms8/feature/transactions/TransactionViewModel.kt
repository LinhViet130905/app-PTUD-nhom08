package com.example.nhoms8.feature.transactions // Xác định file nằm trong gói xử lý giao dịch

import androidx.lifecycle.ViewModel // Lớp cơ sở của ViewModel trong Android Jetpack
import androidx.lifecycle.ViewModelProvider // Dùng để tạo Factory khởi tạo ViewModel có tham số
import androidx.lifecycle.viewModelScope // Phạm vi coroutine gắn với vòng đời ViewModel (tự hủy khi ViewModel bị hủy)
import com.example.nhoms8.domain.model.ExpenseParticipant // Model thông tin phần chia tiền của từng người tham gia
import com.example.nhoms8.domain.model.GroupRole // Vai trò thành viên trong nhóm (OWNER, ADMIN, MEMBER, VIEWER...)
import com.example.nhoms8.domain.model.RecordStatus // Trạng thái bản ghi sổ cái (ACTIVE / CANCELLED)
import com.example.nhoms8.domain.model.SpendlyCategory // Enum các danh mục chi tiêu/thu
import com.example.nhoms8.domain.model.SpendlyExpense // Model dữ liệu khoản chi
import com.example.nhoms8.domain.model.SpendlyGroupMember // Model thành viên trong quỹ nhóm
import com.example.nhoms8.domain.model.SpendlyIncome // Model dữ liệu khoản thu / nạp quỹ
import com.example.nhoms8.domain.model.SplitMethod // Phương thức chia tiền ở tầng domain (EQUAL, PERCENTAGE, CUSTOM)
import com.example.nhoms8.domain.repository.GroupRepository // Interface truy xuất dữ liệu nhóm và thành viên
import com.example.nhoms8.domain.repository.TransactionRepository // Interface truy xuất & lưu trữ khoản chi, khoản thu, chi tiết
import com.example.nhoms8.domain.usecase.EngineSplitMode // Chế độ chia tiền của bộ tính toán chia bill
import com.example.nhoms8.domain.usecase.ParticipantInput // Dữ liệu đầu vào chia tiền của từng thành viên
import com.example.nhoms8.domain.usecase.SplitCalculationEngine // Bộ xử lý tính toán và kiểm tra tính hợp lệ khi chia tiền
import com.example.nhoms8.domain.usecase.SplitValidationResult // Kết quả kiểm tra chia tiền (Valid hoặc Invalid kèm thông báo lỗi)
import com.example.nhoms8.feature.receipt.ScannedReceiptResult // Kết quả AI bóc tách được từ ảnh hóa đơn
import kotlinx.coroutines.Job // Đại diện cho một tác vụ coroutine đang chạy để có thể hủy khi cần
import kotlinx.coroutines.flow.MutableStateFlow // Luồng trạng thái có thể cập nhật giá trị từ bên trong ViewModel
import kotlinx.coroutines.flow.SharingStarted // Quy định cách bắt đầu/dừng chia sẻ Flow (như WhileSubscribed)
import kotlinx.coroutines.flow.StateFlow // Luồng trạng thái chỉ đọc cho tầng UI quan sát
import kotlinx.coroutines.flow.asStateFlow // Chuyển MutableStateFlow thành StateFlow chỉ đọc
import kotlinx.coroutines.flow.catch // Bắt lỗi xảy ra trong chuỗi Flow để không crash app
import kotlinx.coroutines.flow.combine // Gộp nhiều Flow lại và phát giá trị mới mỗi khi bất kỳ Flow nào đổi
import kotlinx.coroutines.flow.stateIn // Chuyển cold Flow thành hot StateFlow gắn với viewModelScope
import kotlinx.coroutines.flow.update // Cập nhật giá trị MutableStateFlow một cách an toàn theo trạng thái hiện tại
import kotlinx.coroutines.launch // Khởi chạy một coroutine mới
import java.math.BigDecimal // Số thập phân chính xác cao (dùng chia % tránh sai số số thực)
import java.math.RoundingMode // Quy tắc làm tròn số (như HALF_UP, DOWN)

/**
 * tạo/sửa khoản chi, chia tiền 3 chế độ EQUAL / PERCENTAGE / CUSTOM, nhận dữ liệu quét hóa đơn AI,
 * thêm khoản thu/nạp quỹ, và xem chi tiết/hủy mềm khoản chi.
 */

/**
 * Trạng thái soạn thảo / chỉnh sửa khoản chi và cấu hình chia tiền 3 chế độ.
 */
data class ExpenseDraftUiState( // Data class lưu toàn bộ state của bản nháp khoản chi
    val editingExpenseId: String? = null, // Null = tạo mới; khác null = đang chỉnh sửa khoản chi có ID này
    val groupId: String = "", // ID nhóm/quỹ
    val groupName: String = "", // Tên nhóm/quỹ
    val title: String = "", // Tên khoản chi
    val amount: Long = 0L, // Tổng số tiền khoản chi (đơn vị đồng)
    val category: SpendlyCategory = SpendlyCategory.FOOD, // Danh mục chi tiêu mặc định là FOOD
    val payerId: String = "", // ID người trả tiền
    val payerName: String = "", // Tên người trả tiền
    val description: String = "", // Ghi chú/mô tả chi tiết
    val receiptUrl: String = "", // Đường dẫn file ảnh hóa đơn cục bộ hoặc link hóa đơn
    val expenseDateMillis: Long = System.currentTimeMillis(), // Ngày chi (mặc định thời điểm hiện tại)
    val createdBy: String = "", // ID người tạo khoản chi
    val splitMode: EngineSplitMode = EngineSplitMode.EQUAL, // Chế độ chia tiền hiện tại (mặc định chia đều)
    val payerParticipates: Boolean = true, // Cờ cho biết người trả có tham gia chia tiền hay trả hộ toàn bộ
    val participantInputs: List<ParticipantInput> = emptyList(), // Danh sách cấu hình chia của từng thành viên
    val validationResult: SplitValidationResult = SplitValidationResult.Invalid("Tổng số tiền phải lớn hơn 0 đ"), // Kết quả kiểm tra chia tiền
    val members: List<SpendlyGroupMember> = emptyList(), // Danh sách thành viên của nhóm
    val percentageTexts: Map<String, String> = emptyMap(), // Chuỗi % đang gõ theo từng userId
    val customAmountTexts: Map<String, String> = emptyMap(), // Chuỗi số tiền tùy chỉnh đang gõ theo từng userId
    val isLoading: Boolean = false, // Đang tải dữ liệu khởi tạo/chỉnh sửa hay không
    val isSaving: Boolean = false, // Đang lưu khoản chi xuống database hay không
    val isEditable: Boolean = true, // Có cho phép chỉnh sửa/lưu không (false nếu khoản chi đã bị hủy)
    val errorMessage: String? = null, // Thông báo lỗi hiển thị trên UI
    val successMessage: String? = null // Thông báo lưu thành công
) {
    val isEditMode: Boolean // Thuộc tính tiện ích kiểm tra có đang ở chế độ chỉnh sửa hay không
        get() = editingExpenseId != null
}

/**
 * Trạng thái màn hình Thêm khoản thu / Nạp quỹ nhóm.
 */
data class IncomeUiState( // Data class lưu trạng thái của luồng thu / nạp quỹ
    val groupId: String = "", // ID nhóm/quỹ
    val groupName: String = "", // Tên nhóm/quỹ
    val members: List<SpendlyGroupMember> = emptyList(), // Danh sách thành viên để chọn người đóng quỹ
    val defaultPayerId: String = "", // ID người đóng quỹ mặc định
    val isLoading: Boolean = false, // Đang tải thông tin nhóm/thành viên
    val isSaving: Boolean = false, // Đang lưu khoản thu/nạp quỹ
    val errorMessage: String? = null, // Thông báo lỗi
    val successMessage: String? = null // Thông báo thành công
)

/**
 * Trạng thái màn hình Chi tiết khoản chi.
 */
data class ExpenseDetailUiState( // Data class lưu trạng thái màn hình chi tiết khoản chi
    val isLoading: Boolean = true, // Đang tải dữ liệu chi tiết hay không (mặc định true)
    val expense: SpendlyExpense? = null, // Thông tin khoản chi
    val participants: List<ExpenseParticipant> = emptyList(), // Danh sách người chia tiền và số tiền phần chia
    val isCancelling: Boolean = false, // Đang thực hiện hủy mềm khoản chi hay không
    val errorMessage: String? = null // Thông báo lỗi
)

private data class DetailOpState( // Trạng thái nội bộ cho thao tác hủy khoản chi và lỗi ở màn hình chi tiết
    val isCancelling: Boolean = false,
    val errorMessage: String? = null
)

/**
 * ViewModel điều phối luồng Tạo/Sửa khoản chi, Chia tiền V2 (Equal/Percentage/Custom),
 * Nạp quỹ nhóm (Income) và Chi tiết/Hủy mềm khoản chi theo nguyên tắc Sổ cái.
 */
class TransactionViewModel( // Khai báo class TransactionViewModel nhận 2 repository qua constructor
    private val groupRepository: GroupRepository,
    private val transactionRepository: TransactionRepository
) : ViewModel() {

    private val _draftState = MutableStateFlow(ExpenseDraftUiState()) // State nội bộ của bản nháp khoản chi
    val draftState: StateFlow<ExpenseDraftUiState> = _draftState.asStateFlow() // State công khai cho UI theo dõi

    private val _incomeState = MutableStateFlow(IncomeUiState()) // State nội bộ của màn hình thu / nạp quỹ
    val incomeState: StateFlow<IncomeUiState> = _incomeState.asStateFlow() // State công khai cho UI theo dõi

    private val _detailOpState = MutableStateFlow(DetailOpState()) // State nội bộ cho thao tác hủy / lỗi chi tiết
    private val detailFlows = mutableMapOf<String, StateFlow<ExpenseDetailUiState>>() // Cache các StateFlow chi tiết theo "groupId::expenseId"

    private var draftObserverJob: Job? = null // Job lắng nghe dữ liệu nhóm/thành viên/khoản chi cho bản nháp
    private var incomeObserverJob: Job? = null // Job lắng nghe dữ liệu nhóm/thành viên cho màn hình nạp quỹ

    /**
     * Khởi tạo bản nháp khoản chi mới cho [groupId], tự động nạp danh sách thành viên.
     */
    fun startNewExpense(groupId: String, currentUserId: String) {
        draftObserverJob?.cancel() // Hủy listener cũ nếu trước đó đang theo dõi nhóm/khoản chi khác
        val now = System.currentTimeMillis() // Lấy mốc thời gian hiện tại
        _draftState.value = ExpenseDraftUiState( // Đặt lại bản nháp mới hoàn toàn
            editingExpenseId = null,
            groupId = groupId,
            createdBy = currentUserId,
            payerId = currentUserId,
            expenseDateMillis = now,
            splitMode = EngineSplitMode.EQUAL,
            payerParticipates = true,
            isLoading = groupId.isNotBlank(),
            isEditable = true
        )

        if (groupId.isBlank()) { // Nếu chưa chọn quỹ nhóm thì báo lỗi và dừng lại
            _draftState.update {
                recomputeValidation(it.copy(isLoading = false, errorMessage = "Chưa chọn quỹ nhóm"))
            }
            return
        }

        draftObserverJob = viewModelScope.launch { // Bắt đầu lắng nghe thông tin nhóm và danh sách thành viên
            combine(
                groupRepository.observeGroup(groupId),
                groupRepository.observeGroupMembers(groupId)
            ) { group, members ->
                group to members // Gộp thành cặp (group, members)
            }.catch { throwable -> // Nếu luồng bị lỗi thì tắt loading và ghi thông báo lỗi
                _draftState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = throwable.message ?: "Không thể tải thông tin nhóm"
                    )
                }
            }.collect { (group, members) -> // Mỗi khi group hoặc members cập nhật thì gộp vào bản nháp hiện tại
                _draftState.update { current ->
                    mergeMembersIntoNewDraft(
                        current = current,
                        groupName = group?.name.orEmpty(),
                        members = members,
                        preferredUserId = currentUserId
                    )
                }
            }
        }
    }

    /**
     * Khởi tạo bản nháp khoản chi mới cho [groupId] điền sẵn dữ liệu AI đọc từ hóa đơn.
     */
    fun startNewExpenseFromReceipt(
        groupId: String,
        currentUserId: String,
        receipt: ScannedReceiptResult,
        preferredPayerId: String? = null,
        preferredPayerName: String? = null
    ) {
        startNewExpense(groupId = groupId, currentUserId = currentUserId) // Khởi tạo bản nháp mới và nạp thành viên nhóm
        val resolvedPayerId = preferredPayerId?.takeIf { it.isNotBlank() } ?: currentUserId // Chọn người trả ưu tiên nếu có, không thì dùng currentUserId
        _draftState.update { current -> // Điền sẵn thông tin AI đọc được từ hóa đơn vào bản nháp
            recomputeValidation(
                current.copy(
                    title = receipt.title,
                    amount = receipt.totalAmount.coerceAtLeast(0L), // Đảm bảo số tiền không âm
                    category = receipt.category,
                    payerId = resolvedPayerId,
                    payerName = preferredPayerName?.takeIf { it.isNotBlank() } ?: current.payerName,
                    description = receipt.description,
                    receiptUrl = receipt.savedReceiptPath,
                    expenseDateMillis = receipt.expenseDateMillis ?: System.currentTimeMillis(),
                    errorMessage = null
                )
            )
        }
    }

    /**
     * Điền dữ liệu hóa đơn AI vừa quét vào bản nháp khoản chi đang soạn dở (giữ nguyên nhóm & thành viên).
     */
    fun applyScannedReceiptToDraft(receipt: ScannedReceiptResult) {
        _draftState.update { current -> // Chỉ ghi đè các trường có dữ liệu mới từ hóa đơn, giữ lại giá trị cũ nếu AI không đọc ra/rỗng
            recomputeValidation(
                current.copy(
                    title = receipt.title.ifBlank { current.title },
                    amount = if (receipt.totalAmount > 0L) receipt.totalAmount else current.amount,
                    category = receipt.category,
                    description = receipt.description.ifBlank { current.description },
                    receiptUrl = receipt.savedReceiptPath.ifBlank { current.receiptUrl },
                    expenseDateMillis = receipt.expenseDateMillis ?: current.expenseDateMillis,
                    errorMessage = null
                )
            )
        }
    }

    /**
     * Khởi tạo bản nháp nhập thủ công kèm ảnh hóa đơn đã chụp (dùng khi AI đọc chưa chuẩn).
     */
    fun startNewExpenseWithReceiptPath(
        groupId: String,
        currentUserId: String,
        receiptPath: String
    ) {
        startNewExpense(groupId = groupId, currentUserId = currentUserId) // Khởi tạo bản nháp mới
        if (receiptPath.isNotBlank()) { // Nếu có đường dẫn ảnh thì gắn vào receiptUrl để người dùng nhập tay kèm ảnh
            _draftState.update { current ->
                current.copy(receiptUrl = receiptPath)
            }
        }
    }

    /**
     * Nạp khoản chi hiện có để chỉnh sửa đầy đủ số tiền, danh mục, người trả và cấu hình chia.
     */
    fun loadExpenseForEdit(groupId: String, expenseId: String) {
        draftObserverJob?.cancel() // Hủy listener cũ nếu có
        _draftState.value = ExpenseDraftUiState( // Đặt trạng thái đang tải cho khoản chi cần sửa
            editingExpenseId = expenseId,
            groupId = groupId,
            isLoading = true,
            isEditable = true
        )

        if (groupId.isBlank() || expenseId.isBlank()) { // Thiếu mã nhóm hoặc mã khoản chi thì báo lỗi và khóa sửa
            _draftState.update {
                recomputeValidation(
                    it.copy(
                        isLoading = false,
                        isEditable = false,
                        errorMessage = "Thiếu mã nhóm hoặc mã khoản chi"
                    )
                )
            }
            return
        }

        draftObserverJob = viewModelScope.launch { // Lắng nghe đồng thời group, members và chi tiết khoản chi
            var seededExpense = false // Cờ đánh dấu đã nạp dữ liệu khoản chi lần đầu chưa
            var seededParticipantsById = emptyMap<String, ExpenseParticipant>() // Lưu map phần chia cũ theo userId
            var seededWithFullMembers = false // Cờ đánh dấu đã đồng bộ đầy đủ danh sách thành viên chưa

            combine(
                groupRepository.observeGroup(groupId),
                groupRepository.observeGroupMembers(groupId),
                transactionRepository.observeExpenseDetail(groupId, expenseId)
            ) { group, members, detail ->
                Triple(group, members, detail)
            }.catch { throwable -> // Xử lý khi gặp lỗi tải dữ liệu
                _draftState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = throwable.message ?: "Không thể tải dữ liệu khoản chi"
                    )
                }
            }.collect { (group, members, detail) ->
                if (!seededExpense) { // Lần đầu tiên nhận dữ liệu khoản chi
                    if (detail == null) { // Không tìm thấy khoản chi trong DB
                        _draftState.update {
                            recomputeValidation(
                                it.copy(
                                    groupName = group?.name.orEmpty(),
                                    members = members,
                                    isLoading = false,
                                    isEditable = false,
                                    errorMessage = "Không tìm thấy khoản chi cần chỉnh sửa"
                                )
                            )
                        }
                        return@collect
                    }

                    val (expense, participants) = detail // Tách object khoản chi và danh sách người tham gia chia
                    seededExpense = true
                    seededParticipantsById = participants.associateBy { it.userId }
                    seededWithFullMembers = members.isNotEmpty()

                    val splitMode = expense.splitType.toEngineMode() // Đổi phương thức chia từ domain sang mode của engine
                    val payerParticipates = seededParticipantsById.containsKey(expense.payerId) // Kiểm tra người trả có nằm trong danh sách chia không

                    val inputs = if (members.isNotEmpty()) { // Xây dựng danh sách ParticipantInput từ danh sách thành viên nhóm
                        buildInputsFromMembers(members, seededParticipantsById)
                    } else { // Nếu chưa có danh sách thành viên nhóm thì dựng tạm từ participants hiện có
                        participants.map { p ->
                            ParticipantInput(
                                userId = p.userId,
                                displayName = p.displayName,
                                isIncluded = true,
                                percentage = p.percentage,
                                customAmount = p.shareAmount
                            )
                        }
                    }

                    val percentageTexts = inputs.associate { input -> // Chuẩn bị text hiển thị cho từng ô nhập %
                        input.userId to formatEditablePercent(input.percentage)
                    }
                    val customAmountTexts = inputs.associate { input -> // Chuẩn bị text hiển thị cho từng ô nhập số tiền tùy chỉnh
                        input.userId to formatEditableAmount(input.customAmount)
                    }
                    val editable = expense.status == RecordStatus.ACTIVE // Chỉ cho phép sửa nếu khoản chi còn ACTIVE

                    _draftState.update { // Đổ toàn bộ dữ liệu khoản chi cũ vào bản nháp để chỉnh sửa
                        recomputeValidation(
                            it.copy(
                                editingExpenseId = expense.expenseId,
                                groupId = expense.groupId.ifBlank { groupId },
                                groupName = group?.name.orEmpty(),
                                title = expense.title,
                                amount = expense.amount,
                                category = expense.category,
                                payerId = expense.payerId,
                                payerName = expense.payerName.ifBlank {
                                    members.firstOrNull { m -> m.userId == expense.payerId }?.displayName.orEmpty()
                                },
                                description = expense.description,
                                receiptUrl = expense.receiptUrl,
                                expenseDateMillis = expense.expenseDateMillis.takeIf { ts -> ts > 0L }
                                    ?: System.currentTimeMillis(),
                                createdBy = expense.createdBy,
                                splitMode = splitMode,
                                payerParticipates = payerParticipates,
                                participantInputs = inputs,
                                members = members,
                                percentageTexts = percentageTexts,
                                customAmountTexts = customAmountTexts,
                                isLoading = false,
                                isEditable = editable,
                                errorMessage = if (editable) null else "Khoản chi đã bị hủy không thể chỉnh sửa"
                            )
                        )
                    }
                } else { // Các lần cập nhật tiếp theo khi group hoặc members thay đổi sau khi đã nạp khoản chi
                    _draftState.update { current ->
                        val nextGroupName = group?.name.orEmpty().ifBlank { current.groupName }
                        if (!seededWithFullMembers && members.isNotEmpty()) { // Nếu lúc đầu members rỗng và nay mới tải đủ thì dựng lại fullInputs
                            seededWithFullMembers = true
                            val fullInputs = buildInputsFromMembers(members, seededParticipantsById)
                            recomputeValidation(
                                current.copy(
                                    groupName = nextGroupName,
                                    members = members,
                                    participantInputs = fullInputs,
                                    percentageTexts = fullInputs.associate {
                                        it.userId to (current.percentageTexts[it.userId]
                                            ?: formatEditablePercent(it.percentage))
                                    },
                                    customAmountTexts = fullInputs.associate {
                                        it.userId to (current.customAmountTexts[it.userId]
                                            ?: formatEditableAmount(it.customAmount))
                                    }
                                )
                            )
                        } else { // Cập nhật tên nhóm và danh sách thành viên mới nhất
                            recomputeValidation(
                                current.copy(
                                    groupName = nextGroupName,
                                    members = if (members.isNotEmpty()) members else current.members
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * Cập nhật từng phần thông tin cơ bản của khoản chi và tự động tính lại validation chia tiền.
     */
    fun updateDraft(
        title: String? = null,
        amount: Long? = null,
        category: SpendlyCategory? = null,
        payerId: String? = null,
        payerName: String? = null,
        description: String? = null,
        receiptUrl: String? = null,
        expenseDateMillis: Long? = null
    ) {
        _draftState.update { current ->
            val nextPayerId = payerId ?: current.payerId // Giữ payerId cũ nếu không truyền mới
            val resolvedPayerName = when { // Xác định tên người trả tiền tương ứng
                payerName != null -> payerName
                payerId != null -> current.members.firstOrNull { it.userId == payerId }?.displayName
                    ?: current.payerName
                else -> current.payerName
            }

            // Nếu đang ở chế độ người trả KHÔNG tham gia chia (!payerParticipates) và người dùng đổi người trả:
            // bật lại người trả cũ tham gia chia, và tắt người trả mới khỏi danh sách chia.
            val updatedParticipants = if (
                payerId != null &&
                payerId != current.payerId &&
                !current.payerParticipates
            ) {
                current.participantInputs.map { input ->
                    when (input.userId) {
                        current.payerId -> input.copy(isIncluded = true)
                        payerId -> input.copy(isIncluded = false)
                        else -> input
                    }
                }
            } else {
                current.participantInputs
            }

            recomputeValidation( // Cập nhật các trường thay đổi và tính lại kết quả chia tiền
                current.copy(
                    title = title ?: current.title,
                    amount = amount ?: current.amount,
                    category = category ?: current.category,
                    payerId = nextPayerId,
                    payerName = resolvedPayerName,
                    description = description ?: current.description,
                    receiptUrl = receiptUrl ?: current.receiptUrl,
                    expenseDateMillis = expenseDateMillis ?: current.expenseDateMillis,
                    participantInputs = updatedParticipants,
                    errorMessage = null
                )
            )
        }
    }

    /**
     * Chuyển chế độ chia tiền (EQUAL / PERCENTAGE / CUSTOM) và validate lại tức thì.
     */
    fun setSplitMode(mode: EngineSplitMode) {
        _draftState.update { current ->
            recomputeValidation(
                current.copy(
                    splitMode = mode,
                    errorMessage = null
                )
            )
        }
    }

    /**
     * Bật/tắt thành viên tham gia chia khoản chi; nếu là người trả thì đồng bộ cờ [payerParticipates].
     */
    fun toggleMemberIncluded(userId: String) {
        _draftState.update { current ->
            val updatedInputs = current.participantInputs.map { input -> // Đảo trạng thái isIncluded của thành viên được chọn
                if (input.userId == userId) {
                    input.copy(isIncluded = !input.isIncluded)
                } else {
                    input
                }
            }
            val toggledPayerState = updatedInputs // Lấy trạng thái tham gia mới của người trả tiền (nếu có)
                .firstOrNull { it.userId == current.payerId }
                ?.isIncluded
                ?: current.payerParticipates

            recomputeValidation(
                current.copy(
                    payerParticipates = if (userId == current.payerId) {
                        toggledPayerState
                    } else {
                        current.payerParticipates
                    },
                    participantInputs = updatedInputs,
                    errorMessage = null
                )
            )
        }
    }

    /**
     * Xử lý edge case PRD #1: người trả hộ có thể không tham gia chia tiền (tắt checkbox của payer
     * trong danh sách chia nhưng vẫn giữ nguyên tư cách người trả tiền).
     */
    fun setPayerParticipates(participates: Boolean) {
        _draftState.update { current ->
            val updatedInputs = current.participantInputs.map { input -> // Cập nhật isIncluded của người trả theo cờ participates
                if (input.userId == current.payerId) {
                    input.copy(isIncluded = participates)
                } else {
                    input
                }
            }
            recomputeValidation(
                current.copy(
                    payerParticipates = participates,
                    participantInputs = updatedInputs,
                    errorMessage = null
                )
            )
        }
    }

    /**
     * Cập nhật tỷ lệ % cho một thành viên khi ở chế độ PERCENTAGE.
     */
    fun updateMemberPercentage(userId: String, pctText: String) {
        val normalized = pctText.trim().replace(',', '.') // Chuẩn hóa dấu phẩy thành dấu chấm thập phân
        val parsed = if (normalized.isEmpty()) 0.0 else normalized.toDoubleOrNull() // Đổi sang Double (rỗng -> 0.0)

        _draftState.update { current ->
            val updatedTexts = current.percentageTexts + (userId to normalized) // Lưu chuỗi đang gõ của thành viên này
            val updatedInputs = current.participantInputs.map { input -> // Cập nhật giá trị percentage số học cho thành viên này
                if (input.userId == userId) {
                    input.copy(percentage = parsed ?: 0.0)
                } else {
                    input
                }
            }
            recomputeValidation(
                current.copy(
                    percentageTexts = updatedTexts,
                    participantInputs = updatedInputs,
                    errorMessage = null
                )
            )
        }
    }

    /**
     * Cập nhật số tiền cụ thể cho một thành viên khi ở chế độ CUSTOM.
     */
    fun updateMemberCustomAmount(userId: String, amtText: String) {
        val trimmed = amtText.trim()
        val isNegativeAttempt = trimmed.startsWith("-") // Kiểm tra người dùng có cố tình nhập dấu âm không
        val digitsOnly = trimmed.replace(".", "").replace(",", "").let { raw -> // Loại bỏ dấu phân cách nghìn . hoặc ,
            if (isNegativeAttempt) {
                "-" + raw.drop(1).filter { it.isDigit() }
            } else {
                raw.filter { it.isDigit() }
            }
        }
        val parsed = if (digitsOnly.isEmpty() || digitsOnly == "-") 0L else digitsOnly.toLongOrNull() ?: 0L // Chuyển sang Long

        _draftState.update { current ->
            val updatedTexts = current.customAmountTexts + (userId to digitsOnly) // Lưu chuỗi số đã lọc của thành viên này
            val updatedInputs = current.participantInputs.map { input -> // Cập nhật customAmount cho thành viên này
                if (input.userId == userId) {
                    input.copy(customAmount = parsed)
                } else {
                    input
                }
            }
            recomputeValidation(
                current.copy(
                    customAmountTexts = updatedTexts,
                    participantInputs = updatedInputs,
                    errorMessage = null
                )
            )
        }
    }

    /**
     * Tiện ích chia đều 100% cho các thành viên đang được chọn trong chế độ PERCENTAGE.
     */
    fun distributePercentagesEqually() {
        _draftState.update { current ->
            val includedIds = current.participantInputs.filter { it.isIncluded }.map { it.userId } // Lấy danh sách ID người đang được chọn chia
            if (includedIds.isEmpty()) return@update current // Không có ai được chọn thì giữ nguyên state

            val countBd = BigDecimal(includedIds.size)
            val hundred = BigDecimal("100.00")
            val base = hundred.divide(countBd, 2, RoundingMode.DOWN) // Chia 100.00 cho số người, làm tròn xuống 2 chữ số thập phân
            val remainder = hundred.subtract(base.multiply(countBd)) // Tính phần dư còn lại sau khi chia làm tròn xuống

            val pctMap = mutableMapOf<String, Double>()
            includedIds.forEachIndexed { index, uid -> // Cộng phần dư vào người đầu tiên để tổng % luôn đúng 100.00%
                val value = if (index == 0) base.add(remainder) else base
                pctMap[uid] = value.toDouble()
            }

            val updatedTexts = current.percentageTexts.toMutableMap()
            val updatedInputs = current.participantInputs.map { input ->
                val assigned = pctMap[input.userId] ?: 0.0
                if (input.isIncluded) {
                    updatedTexts[input.userId] = formatEditablePercent(assigned)
                    input.copy(percentage = assigned)
                } else { // Thành viên không tham gia chia thì đặt % về 0.0 và xóa text
                    updatedTexts[input.userId] = ""
                    input.copy(percentage = 0.0)
                }
            }

            recomputeValidation(
                current.copy(
                    percentageTexts = updatedTexts,
                    participantInputs = updatedInputs,
                    errorMessage = null
                )
            )
        }
    }

    /**
     * Tiện ích điền sẵn số tiền chia đều vào các ô CUSTOM để người dùng tinh chỉnh nhanh.
     */
    fun prefillCustomFromEqualSplit() {
        _draftState.update { current ->
            if (current.amount <= 0L) return@update current // Tổng tiền <= 0 thì không chia được
            val equalResult = SplitCalculationEngine.calculateAndValidateSplit( // Tính thử phương án chia đều để lấy số tiền từng người
                totalAmount = current.amount,
                mode = EngineSplitMode.EQUAL,
                participants = current.participantInputs
            )
            if (equalResult !is SplitValidationResult.Valid) return@update current // Chỉ điền nếu kết quả chia đều hợp lệ

            val shareMap = equalResult.shares.associate { it.userId to it.shareAmount }
            val updatedTexts = current.customAmountTexts.toMutableMap()
            val updatedInputs = current.participantInputs.map { input ->
                val share = shareMap[input.userId] ?: 0L
                updatedTexts[input.userId] = formatEditableAmount(share)
                input.copy(customAmount = share)
            }
            recomputeValidation(
                current.copy(
                    customAmountTexts = updatedTexts,
                    participantInputs = updatedInputs,
                    errorMessage = null
                )
            )
        }
    }

    /**
     * Xác thực toàn bộ khoản chi + phần chia và ghi nguyên tử xuống Firestore WriteBatch.
     */
    fun commitExpense(onSuccess: () -> Unit = {}) {
        val state = recomputeValidation(_draftState.value) // Tính lại và kiểm tra lần cuối trước khi lưu
        if (!state.isEditable) { // Chặn lưu nếu khoản chi đã bị hủy
            _draftState.update {
                it.copy(errorMessage = "Khoản chi đã bị hủy không thể chỉnh sửa")
            }
            return
        }
        if (state.groupId.isBlank()) { // Thiếu mã nhóm
            _draftState.update { it.copy(errorMessage = "Chưa xác định quỹ nhóm cho khoản chi") }
            return
        }
        if (state.title.trim().isBlank()) { // Thiếu tên khoản chi
            _draftState.update { it.copy(errorMessage = "Vui lòng nhập tên khoản chi") }
            return
        }
        if (state.payerId.isBlank()) { // Thiếu người thanh toán
            _draftState.update { it.copy(errorMessage = "Vui lòng chọn người thanh toán") }
            return
        }

        val validation = state.validationResult
        if (validation !is SplitValidationResult.Valid) { // Nếu cách chia tiền chưa hợp lệ thì báo lỗi từ engine
            _draftState.update {
                it.copy(
                    validationResult = validation,
                    errorMessage = (validation as SplitValidationResult.Invalid).errorMessage
                )
            }
            return
        }

        val resolvedPayerName = state.payerName.ifBlank { // Xác định tên người trả tiền để lưu vào bản ghi
            state.members.firstOrNull { it.userId == state.payerId }?.displayName ?: state.payerId
        }
        val participants = validation.shares.map { share -> // Chuyển danh sách phần chia đã tính sang ExpenseParticipant
            ExpenseParticipant(
                userId = share.userId,
                displayName = share.displayName,
                shareAmount = share.shareAmount,
                percentage = share.percentage,
                paidAmount = 0L
            )
        }
        val expense = SpendlyExpense( // Tạo model SpendlyExpense hoàn chỉnh để lưu
            expenseId = state.editingExpenseId.orEmpty(),
            groupId = state.groupId,
            title = state.title.trim(),
            amount = state.amount,
            category = state.category,
            payerId = state.payerId,
            payerName = resolvedPayerName,
            createdBy = state.createdBy.ifBlank { state.payerId },
            splitType = state.splitMode.toDomainMethod(),
            description = state.description.trim(),
            receiptUrl = state.receiptUrl.trim(),
            expenseDateMillis = state.expenseDateMillis,
            status = RecordStatus.ACTIVE
        )

        viewModelScope.launch { // Thực hiện gọi repository bất đồng bộ trên viewModelScope
            _draftState.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            val result = if (state.editingExpenseId == null) { // Tạo mới nếu chưa có editingExpenseId, ngược lại cập nhật khoản chi cũ
                transactionRepository.createExpenseWithParticipants(
                    groupId = state.groupId,
                    expense = expense,
                    participants = participants
                ).map { Unit }
            } else {
                transactionRepository.updateExpenseWithParticipants(
                    groupId = state.groupId,
                    expense = expense,
                    participants = participants
                )
            }

            result.onSuccess { // Khi lưu thành công: tắt isSaving, đặt thông báo thành công và gọi onSuccess()
                _draftState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = null,
                        successMessage = if (state.isEditMode) {
                            "Đã cập nhật khoản chi thành công"
                        } else {
                            "Đã lưu khoản chi thành công"
                        }
                    )
                }
                onSuccess()
            }.onFailure { throwable -> // Khi lưu thất bại: tắt isSaving và hiển thị lỗi
                _draftState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = throwable.message ?: "Không thể lưu khoản chi"
                    )
                }
            }
        }
    }

    /**
     * Nạp thông tin quỹ và thành viên cho màn hình Thêm khoản thu / Nạp quỹ.
     */
    fun loadGroupForIncome(groupId: String, currentUserId: String = "") {
        incomeObserverJob?.cancel() // Hủy job lắng nghe cũ nếu có
        _incomeState.value = IncomeUiState( // Khởi tạo trạng thái đang tải cho màn hình nạp quỹ
            groupId = groupId,
            defaultPayerId = currentUserId,
            isLoading = groupId.isNotBlank()
        )
        if (groupId.isBlank()) return

        incomeObserverJob = viewModelScope.launch { // Lắng nghe thông tin nhóm và danh sách thành viên
            combine(
                groupRepository.observeGroup(groupId),
                groupRepository.observeGroupMembers(groupId)
            ) { group, members ->
                group to members
            }.catch { throwable -> // Bắt lỗi nếu không tải được thành viên quỹ
                _incomeState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = throwable.message ?: "Không thể tải thành viên quỹ"
                    )
                }
            }.collect { (group, members) ->
                val resolvedDefaultPayer = when { // Chọn người đóng quỹ mặc định (ưu tiên currentUserId nếu có trong nhóm)
                    currentUserId.isNotBlank() && members.any { it.userId == currentUserId } -> currentUserId
                    else -> members.firstOrNull { it.role != GroupRole.VIEWER }?.userId
                        ?: members.firstOrNull()?.userId
                        ?: currentUserId
                }
                _incomeState.update {
                    it.copy(
                        groupName = group?.name.orEmpty(),
                        members = members,
                        defaultPayerId = resolvedDefaultPayer,
                        isLoading = false
                    )
                }
            }
        }
    }

    /**
     * Ghi nhận khoản thu / nạp quỹ nhóm (`isFundContribution = true`), tách biệt hoàn toàn với quyết toán nợ.
     */
    fun createIncome(
        groupId: String,
        title: String,
        amount: Long,
        payerId: String,
        category: SpendlyCategory = SpendlyCategory.OTHER,
        description: String = "",
        currentUserId: String,
        onSuccess: () -> Unit = {}
    ) {
        val trimmedTitle = title.trim() // Cắt khoảng trắng đầu/cuối tên khoản thu
        if (groupId.isBlank()) { // Kiểm tra mã quỹ nhóm
            _incomeState.update { it.copy(errorMessage = "Chưa xác định quỹ nhóm") }
            return
        }
        if (trimmedTitle.isBlank()) { // Kiểm tra tên khoản thu không rỗng
            _incomeState.update { it.copy(errorMessage = "Vui lòng nhập tên khoản thu / nạp quỹ") }
            return
        }
        if (amount <= 0L) { // Kiểm tra số tiền nạp quỹ lớn hơn 0
            _incomeState.update { it.copy(errorMessage = "Số tiền nạp quỹ phải lớn hơn 0 đ") }
            return
        }
        if (payerId.isBlank()) { // Kiểm tra đã chọn thành viên đóng quỹ
            _incomeState.update { it.copy(errorMessage = "Vui lòng chọn thành viên đóng quỹ") }
            return
        }

        val payerName = _incomeState.value.members.firstOrNull { it.userId == payerId }?.displayName // Tìm tên thành viên đóng quỹ
            ?: _draftState.value.members.firstOrNull { it.userId == payerId }?.displayName
            ?: ""

        val income = SpendlyIncome( // Tạo model SpendlyIncome đánh dấu là khoản đóng góp quỹ chung (isFundContribution = true)
            groupId = groupId,
            title = trimmedTitle,
            amount = amount,
            payerId = payerId,
            payerName = payerName,
            category = category,
            description = description.trim(),
            incomeDateMillis = System.currentTimeMillis(),
            createdBy = currentUserId.ifBlank { payerId },
            status = RecordStatus.ACTIVE,
            isFundContribution = true
        )

        viewModelScope.launch { // Gửi yêu cầu lưu khoản thu/nạp quỹ tới repository
            _incomeState.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            transactionRepository.createIncome(groupId, income)
                .onSuccess {
                    _incomeState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = null,
                            successMessage = "Đã ghi nhận khoản nạp quỹ thành công"
                        )
                    }
                    onSuccess()
                }
                .onFailure { throwable ->
                    _incomeState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = throwable.message ?: "Không thể ghi nhận khoản nạp quỹ"
                        )
                    }
                }
        }
    }

    /**
     * Hủy mềm khoản chi (soft-delete Ledger rule: chuyển trạng thái sang CANCELLED và tính lại số dư).
     */
    fun cancelExpense(
        groupId: String,
        expenseId: String,
        actorId: String,
        actorName: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch { // Thực hiện hủy mềm bất đồng bộ
            _detailOpState.value = DetailOpState(isCancelling = true, errorMessage = null)
            transactionRepository.cancelExpense(
                groupId = groupId,
                expenseId = expenseId,
                actorId = actorId,
                actorName = actorName
            ).onSuccess {
                _detailOpState.value = DetailOpState(isCancelling = false, errorMessage = null)
                onSuccess()
            }.onFailure { throwable ->
                _detailOpState.value = DetailOpState(
                    isCancelling = false,
                    errorMessage = throwable.message ?: "Không thể hủy khoản chi"
                )
            }
        }
    }

    /**
     * Quan sát chi tiết khoản chi kèm danh sách phần chia thành viên theo thời gian thực.
     */
    fun observeExpenseDetail(groupId: String, expenseId: String): StateFlow<ExpenseDetailUiState> {
        val key = "$groupId::$expenseId" // Khóa duy nhất để tái sử dụng StateFlow cho cùng groupId và expenseId
        return detailFlows.getOrPut(key) {
            combine(
                transactionRepository.observeExpenseDetail(groupId, expenseId),
                _detailOpState
            ) { detail, opState -> // Kết hợp dữ liệu chi tiết khoản chi với trạng thái hủy/lỗi hiện tại
                if (detail == null) {
                    ExpenseDetailUiState(
                        isLoading = false,
                        expense = null,
                        participants = emptyList(),
                        isCancelling = opState.isCancelling,
                        errorMessage = opState.errorMessage
                    )
                } else {
                    ExpenseDetailUiState(
                        isLoading = false,
                        expense = detail.first,
                        participants = detail.second,
                        isCancelling = opState.isCancelling,
                        errorMessage = opState.errorMessage
                    )
                }
            }.catch { throwable -> // Bắt lỗi nếu stream chi tiết gặp sự cố
                emit(
                    ExpenseDetailUiState(
                        isLoading = false,
                        errorMessage = throwable.message ?: "Không thể tải chi tiết khoản chi"
                    )
                )
            }.stateIn( // Chuyển thành StateFlow chia sẻ theo vòng đời subscriber (giữ thêm 5s khi cấu hình/điều hướng tạm ngắt)
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = ExpenseDetailUiState(isLoading = true)
            )
        }
    }

    fun clearDraftError() { // Xóa thông báo lỗi của bản nháp khoản chi
        _draftState.update { it.copy(errorMessage = null) }
    }

    fun clearIncomeError() { // Xóa thông báo lỗi của màn hình thu / nạp quỹ
        _incomeState.update { it.copy(errorMessage = null) }
    }

    fun clearDetailError() { // Xóa thông báo lỗi của thao tác ở màn hình chi tiết
        _detailOpState.update { it.copy(errorMessage = null) }
    }

    // Gộp danh sách thành viên mới tải về vào bản nháp khoản chi mới mà vẫn giữ cấu hình đã nhập trước đó (nếu có)
    private fun mergeMembersIntoNewDraft(
        current: ExpenseDraftUiState,
        groupName: String,
        members: List<SpendlyGroupMember>,
        preferredUserId: String
    ): ExpenseDraftUiState {
        val existingByUser = current.participantInputs.associateBy { it.userId }
        val resolvedPayer = when { // Ưu tiên payerId hiện tại nếu vẫn thuộc nhóm; sau đó tới preferredUserId; cuối cùng lấy người đầu tiên
            current.payerId.isNotBlank() && members.any { it.userId == current.payerId } ->
                members.first { it.userId == current.payerId }
            preferredUserId.isNotBlank() && members.any { it.userId == preferredUserId } ->
                members.first { it.userId == preferredUserId }
            else -> members.firstOrNull()
        }
        val payerId = resolvedPayer?.userId ?: current.payerId
        val payerName = resolvedPayer?.displayName ?: current.payerName

        val mergedInputs = members.map { member -> // Tạo/cập nhật ParticipantInput cho từng thành viên trong nhóm
            val previous = existingByUser[member.userId]
            if (previous != null) {
                previous.copy(displayName = member.displayName)
            } else {
                ParticipantInput(
                    userId = member.userId,
                    displayName = member.displayName,
                    isIncluded = if (member.userId == payerId) current.payerParticipates else true,
                    percentage = 0.0,
                    customAmount = 0L
                )
            }
        }

        return recomputeValidation(
            current.copy(
                groupName = groupName.ifBlank { current.groupName },
                members = members,
                payerId = payerId,
                payerName = payerName,
                participantInputs = mergedInputs,
                isLoading = false
            )
        )
    }

    // Xây dựng danh sách ParticipantInput khi nạp khoản chi cũ để chỉnh sửa
    private fun buildInputsFromMembers(
        members: List<SpendlyGroupMember>,
        participantById: Map<String, ExpenseParticipant>
    ): List<ParticipantInput> {
        return members.map { member ->
            val existing = participantById[member.userId] // Kiểm tra thành viên này có nằm trong danh sách chia của khoản chi cũ không
            ParticipantInput(
                userId = member.userId,
                displayName = member.displayName,
                isIncluded = existing != null,
                percentage = existing?.percentage ?: 0.0,
                customAmount = existing?.shareAmount ?: 0L
            )
        }
    }

    // Gọi SplitCalculationEngine tính toán và kiểm tra tính hợp lệ của phương án chia tiền hiện tại
    private fun recomputeValidation(state: ExpenseDraftUiState): ExpenseDraftUiState {
        val validMemberIds = state.members
            .map { it.userId }
            .toSet()
            .takeIf { it.isNotEmpty() }
        val validation = SplitCalculationEngine.calculateAndValidateSplit(
            totalAmount = state.amount,
            mode = state.splitMode,
            participants = state.participantInputs,
            validMemberIds = validMemberIds
        )
        return state.copy(validationResult = validation)
    }

    // Chuyển SplitMethod (domain) sang EngineSplitMode (bộ tính toán)
    private fun SplitMethod.toEngineMode(): EngineSplitMode = when (this) {
        SplitMethod.EQUAL -> EngineSplitMode.EQUAL
        SplitMethod.PERCENTAGE -> EngineSplitMode.PERCENTAGE
        SplitMethod.CUSTOM -> EngineSplitMode.CUSTOM
    }

    // Chuyển EngineSplitMode (bộ tính toán) sang SplitMethod (domain)
    private fun EngineSplitMode.toDomainMethod(): SplitMethod = when (this) {
        EngineSplitMode.EQUAL -> SplitMethod.EQUAL
        EngineSplitMode.PERCENTAGE -> SplitMethod.PERCENTAGE
        EngineSplitMode.CUSTOM -> SplitMethod.CUSTOM
    }

    // Định dạng số % gọn để hiển thị trong ô nhập (bỏ số 0 dư thừa; <= 0 thì trả về chuỗi rỗng)
    private fun formatEditablePercent(percentage: Double): String {
        if (percentage <= 0.0) return ""
        val bd = BigDecimal.valueOf(percentage).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
        return bd.toPlainString()
    }

    // Định dạng số tiền tùy chỉnh để hiển thị trong ô nhập (<= 0 thì trả về chuỗi rỗng)
    private fun formatEditableAmount(amount: Long): String {
        return if (amount <= 0L) "" else amount.toString()
    }

    companion object { // Factory giúp khởi tạo TransactionViewModel kèm GroupRepository và TransactionRepository
        fun factory(
            groupRepository: GroupRepository,
            transactionRepository: TransactionRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(TransactionViewModel::class.java)) {
                    return TransactionViewModel(
                        groupRepository = groupRepository,
                        transactionRepository = transactionRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
