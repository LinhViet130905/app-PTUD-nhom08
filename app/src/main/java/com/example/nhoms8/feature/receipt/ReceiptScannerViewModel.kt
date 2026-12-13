package com.example.nhoms8.feature.receipt // Khai báo package chứa ViewModel của tính năng quét hóa đơn AI

import android.content.Context // Ngữ cảnh Android, dùng khi cần đọc lại ảnh lưu trên đĩa để thử phân tích lại
import android.util.Log // Tiện ích ghi log hệ thống để theo dõi lỗi khi gọi AI phân tích hóa đơn
import androidx.lifecycle.ViewModel // Lớp cơ sở ViewModel của Android Jetpack, sống sót qua xoay màn hình/đổi cấu hình
import androidx.lifecycle.ViewModelProvider // Giao diện tạo Factory khi ViewModel có tham số constructor
import androidx.lifecycle.viewModelScope // CoroutineScope gắn với vòng đời ViewModel, tự hủy mọi job khi ViewModel bị clear
import com.example.nhoms8.algorithm.FintechAlgorithm // Tiện ích tài chính, dùng formatVnd để định dạng tiền hiển thị khi lưu nhanh
import com.example.nhoms8.data.GeminiChatRepository // Repository gọi Gemini Vision API để bóc tách thông tin từ ảnh hóa đơn
import com.example.nhoms8.domain.model.ExpenseParticipant // Model đại diện phần tiền chia của từng thành viên trong khoản chi
import com.example.nhoms8.domain.model.GroupRole // Enum vai trò thành viên trong nhóm (VIEWER, MEMBER, ADMIN, OWNER...)
import com.example.nhoms8.domain.model.RecordStatus // Enum trạng thái bản ghi sổ cái (ACTIVE: hiệu lực, CANCELLED: đã hủy)
import com.example.nhoms8.domain.model.SpendlyCategory // Enum các danh mục chi tiêu (FOOD, TRANSPORT, OTHER...)
import com.example.nhoms8.domain.model.SpendlyExpense // Model dữ liệu hoàn chỉnh của một khoản chi lưu trong sổ cái
import com.example.nhoms8.domain.model.SpendlyGroupMember // Model thông tin thành viên thuộc nhóm/quỹ
import com.example.nhoms8.domain.model.SplitMethod // Enum phương thức chia tiền ở tầng domain (EQUAL, PERCENTAGE, CUSTOM)
import com.example.nhoms8.domain.repository.GroupRepository // Repository cung cấp luồng dữ liệu nhóm và danh sách thành viên
import com.example.nhoms8.domain.repository.TransactionRepository // Repository thực thi lưu khoản chi và danh sách người tham gia chia
import com.example.nhoms8.domain.usecase.EngineSplitMode // Enum chế độ chia tiền của bộ tính toán chia bill
import com.example.nhoms8.domain.usecase.ParticipantInput // Model đầu vào của từng người khi tính toán/kiểm tra chia tiền
import com.example.nhoms8.domain.usecase.SplitCalculationEngine // Engine tính toán chia tiền và kiểm tra hợp lệ trước khi lưu
import com.example.nhoms8.domain.usecase.SplitValidationResult // Sealed class kết quả validate chia tiền: Valid (kèm shares) hoặc Invalid (kèm errorMessage)
import kotlinx.coroutines.Job // Đại diện một coroutine đang chạy để chủ động hủy khi có yêu cầu mới hoặc reset
import kotlinx.coroutines.TimeoutCancellationException // Ngoại lệ xảy ra khi thao tác vượt quá thời gian chờ (timeout)
import kotlinx.coroutines.flow.MutableStateFlow // StateFlow có thể thay đổi giá trị từ bên trong ViewModel
import kotlinx.coroutines.flow.StateFlow // Luồng trạng thái bất biến/chỉ đọc phơi ra cho tầng UI theo dõi
import kotlinx.coroutines.flow.asStateFlow // Chuyển MutableStateFlow thành StateFlow để bảo vệ đóng gói state
import kotlinx.coroutines.flow.catch // Toán tử bắt lỗi trên Flow để xử lý êm đẹp và không làm crash ứng dụng
import kotlinx.coroutines.flow.combine // Toán tử gộp nhiều Flow, phát giá trị mới mỗi khi một Flow nguồn thay đổi
import kotlinx.coroutines.flow.update // Hàm cập nhật MutableStateFlow nguyên tử dựa trên trạng thái hiện tại
import kotlinx.coroutines.launch // Khởi chạy coroutine bất đồng bộ mới trong scope chỉ định
import java.io.IOException // Ngoại lệ liên quan đến I/O hoặc mất kết nối mạng khi gửi ảnh lên AI

/**
 * ViewModel điều phối toàn bộ luồng Quét hóa đơn AI — từ lúc nhận ảnh đã tiền xử lý, gửi Gemini Vision
 * phân tích, quản lý dữ liệu rà soát/chỉnh sửa, cho tới khi lưu nhanh chia đều hoặc đóng gói dữ liệu
 * để chuyển sang màn hình tiếp theo.
 */
enum class ReceiptScanStep { // Định nghĩa 4 giai đoạn của vòng đời quét hóa đơn trên UI
    CAMERA, // Đang mở camera để chụp ảnh hóa đơn
    ANALYZING, // Đang gửi ảnh tới AI xử lý/bóc tách dữ liệu
    REVIEW, // Đã có kết quả từ AI, hiển thị để người dùng kiểm tra và chỉnh sửa trước khi lưu/chia
    ERROR // Gặp lỗi khi chuẩn bị ảnh, gọi AI thất bại hoặc ảnh không phải là hóa đơn
}

data class ReceiptScannerUiState( // Data class giữ toàn bộ trạng thái UI của màn hình quét hóa đơn
    val step: ReceiptScanStep = ReceiptScanStep.CAMERA, // Bước hiện tại đang hiển thị, mặc định là CAMERA
    val groupId: String = "", // ID của quỹ nhóm đang chọn để ghi nhận khoản chi
    val groupName: String = "", // Tên quỹ nhóm hiển thị trên giao diện
    val members: List<SpendlyGroupMember> = emptyList(), // Danh sách thành viên đang hoạt động (status == "ACTIVE") của nhóm
    val capturedImagePath: String = "", // Đường dẫn file ảnh hóa đơn đã nén lưu cục bộ
    val scannedResult: ScannedReceiptResult? = null, // Kết quả bóc tách hóa đơn đầy đủ trả về từ Gemini Vision
    val editableTitle: String = "", // Tên quán/nội dung chi do người dùng chỉnh sửa ở bước REVIEW
    val editableAmountText: String = "", // Chuỗi số tiền đang nhập/chỉnh sửa ở bước REVIEW
    val editableCategory: SpendlyCategory = SpendlyCategory.FOOD, // Danh mục chi tiêu đã chọn, mặc định là FOOD
    val editablePayerId: String = "", // ID thành viên được chọn là người trả hóa đơn
    val editableDescription: String = "", // Ghi chú hoặc danh sách món do người dùng chỉnh sửa
    val editableDateMillis: Long = System.currentTimeMillis(), // Thời điểm lập hóa đơn (ms), mặc định thời điểm hiện tại
    val isSaving: Boolean = false, // Cờ báo đang lưu nhanh khoản chi xuống database
    val errorMessage: String? = null, // Thông báo lỗi hiện tại để hiển thị cảnh báo cho người dùng
    val canRetry: Boolean = false // Cho phép hiển thị nút thử phân tích lại ảnh hiện tại với AI hay không
) {
    val parsedAmount: Long // Thuộc tính tính toán: trích xuất chỉ các chữ số từ editableAmountText và đổi sang Long (mặc định 0L)
        get() = editableAmountText.filter { it.isDigit() }.toLongOrNull() ?: 0L
}

/**
 * ViewModel điều phối toàn bộ luồng Quét hóa đơn AI:
 * Tiền xử lý ảnh -> Gemini 2.5 Flash Vision OCR -> Review & chỉnh sửa -> Lưu nhanh / Chia tiền chi tiết.
 */
class ReceiptScannerViewModel( // Khai báo ViewModel nhận 3 dependency qua constructor
    private val groupRepository: GroupRepository,
    private val transactionRepository: TransactionRepository,
    private val geminiChatRepository: GeminiChatRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReceiptScannerUiState()) // State nội bộ có thể ghi/cập nhật
    val uiState: StateFlow<ReceiptScannerUiState> = _uiState.asStateFlow() // State chỉ đọc để Screen lắng nghe

    private var contextObserverJob: Job? = null // Giữ job lắng nghe group & members để hủy khi đổi nhóm hoặc bind lại
    private var analyzeJob: Job? = null // Giữ job phân tích AI để hủy nếu người dùng hủy/chụp lại/phân tích ảnh khác

    fun bindContext(groupId: String, currentUserId: String) { // Gắn ngữ cảnh nhóm và người dùng hiện tại vào ViewModel
        if (groupId.isBlank()) return // Không có groupId hợp lệ thì không lắng nghe nhóm
        if (_uiState.value.groupId == groupId && contextObserverJob?.isActive == true) return // Nếu đã theo dõi đúng nhóm này và job còn sống thì bỏ qua

        _uiState.update { // Cập nhật ngay groupId và gán tạm editablePayerId nếu đang rỗng
            it.copy(
                groupId = groupId,
                editablePayerId = it.editablePayerId.ifBlank { currentUserId }
            )
        }

        contextObserverJob?.cancel() // Hủy job lắng nghe nhóm cũ trước khi tạo job mới
        contextObserverJob = viewModelScope.launch { // Chạy coroutine theo dõi thông tin nhóm và thành viên theo thời gian thực
            combine(
                groupRepository.observeGroup(groupId),
                groupRepository.observeGroupMembers(groupId)
            ) { group, members ->
                group to members // Gộp cặp dữ liệu (group, members)
            }.catch {
                // Bỏ qua lỗi stream tạm thời để giữ nguyên groupName/members hiện có trên UI
            }.collect { (group, members) ->
                val activeMembers = members.filter { it.status == "ACTIVE" } // Lọc chỉ giữ các thành viên đang ACTIVE
                _uiState.update { current ->
                    val resolvedPayerId = when { // Ưu tiên giữ người trả đã chọn nếu vẫn thuộc activeMembers
                        current.editablePayerId.isNotBlank() &&
                                activeMembers.any { it.userId == current.editablePayerId } -> current.editablePayerId
                        currentUserId.isNotBlank() && // Tiếp đến ưu tiên currentUserId nếu có trong activeMembers
                                activeMembers.any { it.userId == currentUserId } -> currentUserId
                        else -> activeMembers.firstOrNull()?.userId ?: current.editablePayerId // Cuối cùng lấy người đầu tiên hoặc giữ giá trị cũ
                    }
                    current.copy(
                        groupName = group?.name.orEmpty().ifBlank { current.groupName }, // Cập nhật tên nhóm (giữ tên cũ nếu group tạm null/rỗng)
                        members = activeMembers,
                        editablePayerId = resolvedPayerId
                    )
                }
            }
        }
    }

    fun analyzePreparedImage(prepared: PreparedReceiptImage) { // Bắt đầu phân tích ảnh hóa đơn đã qua tiền xử lý bằng AI
        analyzeJob?.cancel() // Hủy tác vụ phân tích trước đó nếu đang chạy
        _uiState.update { // Chuyển sang bước ANALYZING, lưu đường dẫn ảnh và bật canRetry
            it.copy(
                step = ReceiptScanStep.ANALYZING,
                capturedImagePath = prepared.savedFilePath,
                errorMessage = null,
                canRetry = true
            )
        }

        analyzeJob = viewModelScope.launch { // Thực hiện gọi Gemini Vision bất đồng bộ
            val current = _uiState.value
            val result = geminiChatRepository.scanReceipt(
                bitmap = prepared.bitmap,
                savedReceiptPath = prepared.savedFilePath,
                groupName = current.groupName,
                memberNames = current.members.map { it.displayName } // Gửi kèm tên thành viên để AI hỗ trợ ngữ cảnh nếu cần
            )

            result.onSuccess { scanned ->
                if (!scanned.isReceipt) { // Nếu AI đánh giá ảnh không phải là hóa đơn hợp lệ
                    _uiState.update { state ->
                        state.copy(
                            step = ReceiptScanStep.ERROR,
                            scannedResult = scanned,
                            errorMessage = scanned.warningMessage
                                ?: "Ảnh này chưa giống hóa đơn thanh toán. Vui lòng chụp lại rõ nét hơn.",
                            canRetry = state.capturedImagePath.isNotBlank()
                        )
                    }
                } else { // Nếu đọc hóa đơn thành công: chuyển sang REVIEW và đổ dữ liệu vào các trường chỉnh sửa
                    _uiState.update { state ->
                        state.copy(
                            step = ReceiptScanStep.REVIEW,
                            scannedResult = scanned,
                            editableTitle = scanned.title,
                            editableAmountText = if (scanned.totalAmount > 0L) scanned.totalAmount.toString() else "", // Chỉ điền số tiền nếu > 0
                            editableCategory = scanned.category,
                            editableDescription = scanned.description,
                            editableDateMillis = scanned.expenseDateMillis ?: System.currentTimeMillis(), // Dùng ngày hóa đơn nếu AI đọc được, không thì lấy hiện tại
                            errorMessage = null,
                            canRetry = true
                        )
                    }
                }
            }.onFailure { throwable -> // Nếu gọi AI hoặc xử lý phản hồi bị lỗi
                runCatching { Log.w("ReceiptScanner", "scanReceipt failed", throwable) } // Ghi log an toàn, tránh lỗi khi unit test không có Android Log
                _uiState.update { state ->
                    state.copy(
                        step = ReceiptScanStep.ERROR,
                        errorMessage = mapFriendlyError(throwable),
                        canRetry = state.capturedImagePath.isNotBlank()
                    )
                }
            }
        }
    }

    fun reportImagePreparationError(message: String) { // Ghi nhận lỗi khi tiền xử lý ảnh (từ camera hoặc thư viện) thất bại
        _uiState.update {
            it.copy(
                step = ReceiptScanStep.ERROR,
                errorMessage = message.ifBlank { "Không thể đọc ảnh hóa đơn đã chọn" },
                canRetry = it.capturedImagePath.isNotBlank()
            )
        }
    }

    fun retryLastImage(context: Context) { // Thử gọi AI phân tích lại bức ảnh đã lưu trước đó
        val savedPath = _uiState.value.capturedImagePath
        if (savedPath.isBlank()) { // Nếu không có đường dẫn ảnh lưu thì quay lại màn hình camera
            resetToCamera()
            return
        }
        analyzeJob?.cancel()
        _uiState.update { // Chuyển sang trạng thái ANALYZING và xóa lỗi cũ
            it.copy(
                step = ReceiptScanStep.ANALYZING,
                errorMessage = null
            )
        }
        analyzeJob = viewModelScope.launch {
            val bitmap = ReceiptImageProcessor.loadSavedBitmap(savedPath) // Đọc lại bitmap từ file lưu cục bộ
            if (bitmap == null) { // Nếu file ảnh tạm không còn tồn tại hoặc hỏng thì báo lỗi và tắt canRetry
                _uiState.update {
                    it.copy(
                        step = ReceiptScanStep.ERROR,
                        errorMessage = "Ảnh tạm không còn khả dụng, vui lòng chụp lại hóa đơn",
                        canRetry = false
                    )
                }
                return@launch
            }
            analyzePreparedImage(PreparedReceiptImage(bitmap = bitmap, savedFilePath = savedPath)) // Gửi lại ảnh để phân tích AI
        }
    }

    fun resetToCamera() { // Hủy quá trình phân tích hiện tại (nếu có) và quay về bước CAMERA
        analyzeJob?.cancel()
        _uiState.update {
            it.copy(
                step = ReceiptScanStep.CAMERA,
                errorMessage = null,
                isSaving = false
            )
        }
    }

    fun updateEditableTitle(title: String) { // Cập nhật tên khoản chi / cửa hàng và xóa thông báo lỗi hiện tại
        _uiState.update { it.copy(editableTitle = title, errorMessage = null) }
    }

    fun updateEditableAmount(amountDigits: String) { // Lọc giữ tối đa 12 chữ số cho ô nhập số tiền hóa đơn
        val digitsOnly = amountDigits.filter { it.isDigit() }.take(12)
        _uiState.update { it.copy(editableAmountText = digitsOnly, errorMessage = null) }
    }

    fun updateEditableCategory(category: SpendlyCategory) { // Cập nhật danh mục chi tiêu được chọn
        _uiState.update { it.copy(editableCategory = category, errorMessage = null) }
    }

    fun updateEditablePayer(userId: String) { // Cập nhật người trả hóa đơn được chọn
        _uiState.update { it.copy(editablePayerId = userId, errorMessage = null) }
    }

    fun updateEditableDescription(description: String) { // Cập nhật ghi chú / chi tiết món ăn
        _uiState.update { it.copy(editableDescription = description, errorMessage = null) }
    }

    fun updateEditableDateMillis(dateMillis: Long) { // Cập nhật mốc thời gian ngày chi của hóa đơn
        _uiState.update { it.copy(editableDateMillis = dateMillis, errorMessage = null) }
    }

    fun selectedPayerName(fallbackName: String = "Thành viên"): String { // Lấy displayName của người trả hiện tại; nếu không tìm thấy thì trả về fallbackName
        val state = _uiState.value
        return state.members.firstOrNull { it.userId == state.editablePayerId }?.displayName
            ?: fallbackName
    }

    fun buildReviewedResult(): ScannedReceiptResult { // Tổng hợp kết quả sau khi người dùng chỉnh sửa ở bước REVIEW để chuyển tiếp
        val state = _uiState.value
        val base = state.scannedResult ?: ScannedReceiptResult(savedReceiptPath = state.capturedImagePath)
        return base.copy(
            isReceipt = true,
            title = state.editableTitle.trim().ifBlank { "Chi tiêu từ hóa đơn" }, // Fallback tên mặc định nếu người dùng để trống
            totalAmount = state.parsedAmount,
            category = state.editableCategory,
            expenseDateMillis = state.editableDateMillis,
            description = state.editableDescription.trim(),
            savedReceiptPath = state.capturedImagePath.ifBlank { base.savedReceiptPath }
        )
    }

    /**
     * Lưu thẳng khoản chi theo chế độ chia đều cho toàn bộ thành viên hoạt động của nhóm.
     */
    fun saveQuickEqualSplit(
        currentUserId: String,
        onSuccess: (String) -> Unit
    ) {
        val state = _uiState.value
        if (state.isSaving) return // Chặn thực thi trùng lặp khi đang lưu

        val groupId = state.groupId
        val activeMembers = state.members.filter { it.status == "ACTIVE" }
        val actorMember = activeMembers.firstOrNull { it.userId == currentUserId }
        if (actorMember != null && (actorMember.role == GroupRole.VIEWER || !actorMember.canAddExpense)) { // Chặn nếu người dùng hiện tại là VIEWER hoặc không có quyền thêm khoản chi
            _uiState.update {
                it.copy(errorMessage = "Tài khoản Người xem không có quyền thêm khoản chi vào nhóm này")
            }
            return
        }

        val title = state.editableTitle.trim()
        val amount = state.parsedAmount
        if (title.isEmpty()) { // Kiểm tra tên khoản chi bắt buộc có nội dung
            _uiState.update { it.copy(errorMessage = "Vui lòng nhập tên khoản chi") }
            return
        }
        if (amount <= 0L) { // Kiểm tra tổng tiền phải lớn hơn 0
            _uiState.update { it.copy(errorMessage = "Số tiền hóa đơn phải lớn hơn 0 đ") }
            return
        }
        if (groupId.isBlank() || activeMembers.isEmpty()) { // Kiểm tra đã chọn nhóm và có ít nhất 1 thành viên ACTIVE
            _uiState.update { it.copy(errorMessage = "Chưa có thành viên hoạt động trong nhóm để chia tiền") }
            return
        }

        val payer = activeMembers.firstOrNull { it.userId == state.editablePayerId } // Chọn người trả: ưu tiên người đã chọn trên form, sau đó tới actorMember, cuối cùng là thành viên đầu tiên
            ?: actorMember
            ?: activeMembers.first()
        val creatorId = currentUserId.ifBlank { payer.userId }

        val splitValidation = SplitCalculationEngine.calculateAndValidateSplit( // Tính chia đều số tiền cho tất cả thành viên ACTIVE
            totalAmount = amount,
            mode = EngineSplitMode.EQUAL,
            participants = activeMembers.map { member ->
                ParticipantInput(
                    userId = member.userId,
                    displayName = member.displayName,
                    isIncluded = true
                )
            }
        )

        val participants = when (splitValidation) { // Ánh xạ kết quả chia hợp lệ sang danh sách ExpenseParticipant; nếu lỗi thì báo lên UI
            is SplitValidationResult.Valid -> splitValidation.shares.map { share ->
                ExpenseParticipant(
                    userId = share.userId,
                    displayName = share.displayName,
                    shareAmount = share.shareAmount,
                    percentage = share.percentage
                )
            }
            is SplitValidationResult.Invalid -> {
                _uiState.update { it.copy(errorMessage = splitValidation.errorMessage) }
                return
            }
        }

        val now = System.currentTimeMillis()
        val expense = SpendlyExpense( // Khởi tạo bản ghi khoản chi trạng thái ACTIVE kèm đường dẫn ảnh hóa đơn
            groupId = groupId,
            title = title,
            amount = amount,
            category = state.editableCategory,
            payerId = payer.userId,
            payerName = payer.displayName,
            createdBy = creatorId,
            splitType = SplitMethod.EQUAL,
            description = state.editableDescription.trim().ifBlank { "Quét hóa đơn bằng FinSprout AI" },
            receiptUrl = state.capturedImagePath,
            expenseDateMillis = state.editableDateMillis,
            createdAtMillis = now,
            updatedAtMillis = now,
            status = RecordStatus.ACTIVE
        )

        _uiState.update { it.copy(isSaving = true, errorMessage = null) } // Bật trạng thái đang lưu và xóa lỗi cũ
        viewModelScope.launch { // Ghi khoản chi cùng danh sách người chia xuống repository
            val result = transactionRepository.createExpenseWithParticipants(
                groupId = groupId,
                expense = expense,
                participants = participants
            )
            result.onSuccess {
                _uiState.update { it.copy(isSaving = false) }
                onSuccess("Đã lưu \"$title\" (${FintechAlgorithm.formatVnd(amount)}) vào nhóm!") // Gửi thông báo thành công về UI/điều hướng
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "Không thể lưu khoản chi từ hóa đơn"
                    )
                }
            }
        }
    }

    private fun mapFriendlyError(throwable: Throwable): String { // Chuyển đổi ngoại lệ thành câu thông báo dễ hiểu cho người dùng
        val rawMsg = throwable.message.orEmpty()
        return when {
            throwable is TimeoutCancellationException ->
                "Kết nối tới Gemini AI quá thời gian chờ. Vui lòng thử lại."
            throwable is IOException ->
                "Không có kết nối mạng để gửi ảnh lên FinSprout AI. Bạn vẫn có thể nhập thủ công kèm ảnh."
            rawMsg.contains("GEMINI_API_KEY", ignoreCase = true) ->
                "Chưa cấu hình GEMINI_API_KEY trong local.properties. Vui lòng nhập thủ công hoặc thêm key để dùng AI."
            else -> rawMsg.ifBlank { "AI chưa thể đọc rõ hóa đơn này. Bạn có thể chụp lại hoặc nhập thủ công." }
        }
    }

    companion object { // Factory chuẩn để khởi tạo ReceiptScannerViewModel trong ViewModelProvider
        fun factory(
            groupRepository: GroupRepository,
            transactionRepository: TransactionRepository,
            geminiChatRepository: GeminiChatRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(ReceiptScannerViewModel::class.java)) {
                    return ReceiptScannerViewModel(
                        groupRepository = groupRepository,
                        transactionRepository = transactionRepository,
                        geminiChatRepository = geminiChatRepository
                    ) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}
