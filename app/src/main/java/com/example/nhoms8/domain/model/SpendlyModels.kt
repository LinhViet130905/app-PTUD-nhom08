package com.example.nhoms8.domain.model // Khai báo package chứa các domain model của Spendly

import com.example.nhoms8.ExpenseCategory // Import model danh mục chi tiêu cũ để hỗ trợ tương thích ngược

/**
 * 9 danh mục chi tiêu chuẩn của Spendly theo PRD.
 */
enum class SpendlyCategory(val label: String) { // Enum 9 danh mục chi tiêu, mỗi phần tử có nhãn tiếng Việt hiển thị trên UI
    FOOD("Ăn uống"), // Danh mục ăn uống
    TRANSPORT("Di chuyển"), // Danh mục di chuyển, đi lại
    HOUSING("Nhà ở"), // Danh mục nhà ở, thuê nhà
    SHOPPING("Mua sắm"), // Danh mục mua sắm
    ENTERTAINMENT("Giải trí"), // Danh mục giải trí
    HEALTH("Y tế"), // Danh mục y tế, sức khỏe
    EDUCATION("Giáo dục"), // Danh mục giáo dục, học tập
    UTILITIES("Sinh hoạt"), // Danh mục hóa đơn/tiện ích sinh hoạt
    OTHER("Khác"); // Danh mục khác (mặc định dự phòng)

    fun toLegacyExpenseCategory(): ExpenseCategory = when (this) { // Quy đổi danh mục mới sang enum ExpenseCategory cũ
        FOOD -> ExpenseCategory.FOOD
        TRANSPORT -> ExpenseCategory.TRANSPORT
        HOUSING -> ExpenseCategory.HOUSING
        SHOPPING,
        ENTERTAINMENT,
        HEALTH,
        EDUCATION,
        UTILITIES,
        OTHER -> ExpenseCategory.OTHER // Các danh mục mới chưa có trong enum cũ được gộp về OTHER
    }

    companion object { // Các hàm tiện ích tĩnh của SpendlyCategory
        fun fromLegacy(category: ExpenseCategory): SpendlyCategory = when (category) { // Chuyển đổi từ ExpenseCategory cũ sang SpendlyCategory
            ExpenseCategory.FOOD -> FOOD
            ExpenseCategory.HOUSING -> HOUSING
            ExpenseCategory.TRANSPORT -> TRANSPORT
            ExpenseCategory.OTHER -> OTHER
        }

        fun fromRaw(raw: String?): SpendlyCategory = // Tìm SpendlyCategory theo tên enum (không phân biệt hoa/thường), mặc định OTHER
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER
    }
}

/**
 * Vai trò phân quyền thành viên trong nhóm/quỹ Spendly.
 */
enum class GroupRole(val label: String) { // Enum các vai trò trong nhóm kèm nhãn tiếng Việt
    OWNER("Trưởng nhóm"), // Chủ sở hữu/trưởng nhóm
    ADMIN("Quản trị viên"), // Quản trị viên nhóm
    MEMBER("Thành viên"), // Thành viên thông thường
    VIEWER("Người xem"); // Chỉ xem, không tạo giao dịch

    fun canManageGroup(): Boolean = this == OWNER || this == ADMIN // Chỉ OWNER và ADMIN mới được quản lý cấu hình/thành viên nhóm

    fun canEditAnyExpense(): Boolean = this == OWNER || this == ADMIN // Chỉ OWNER và ADMIN mới được sửa/hủy khoản chi của người khác

    fun canCreateTransaction(): Boolean = this != VIEWER // Mọi vai trò trừ VIEWER đều có thể tạo giao dịch

    companion object { // Hàm chuyển đổi chuỗi vai trò sang GroupRole, mặc định là MEMBER
        fun fromRaw(raw: String?): GroupRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEMBER
    }
}

/**
 * Phương thức chia tiền cho một khoản chi.
 */
enum class SplitMethod(val label: String) { // Enum các cách chia tiền kèm nhãn tiếng Việt
    EQUAL("Chia đều"), // Chia đều số tiền giữa những người tham gia
    PERCENTAGE("Theo %"), // Chia theo tỷ lệ phần trăm
    CUSTOM("Tùy chỉnh"); // Chia theo số tiền tùy chỉnh từng người

    companion object { // Parse chuỗi sang SplitMethod, mặc định là EQUAL
        fun fromRaw(raw: String?): SplitMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EQUAL
    }
}

/**
 * Trạng thái bản ghi sổ cái (hỗ trợ soft-delete bằng CANCELLED thay vì xóa cứng).
 */
enum class RecordStatus { // Trạng thái hiệu lực của bản ghi thu/chi
    ACTIVE, // Đang có hiệu lực
    CANCELLED; // Đã hủy (soft-delete để giữ lịch sử/truy vết)

    companion object { // Parse chuỗi sang RecordStatus, mặc định là ACTIVE
        fun fromRaw(raw: String?): RecordStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

/**
 * Hồ sơ người dùng được lưu tại `users/{userId}`.
 */
data class SpendlyUser( // Model thông tin tài khoản & hồ sơ người dùng
    val uid: String = "", // Mã định danh duy nhất của người dùng
    val fullName: String = "", // Họ và tên đầy đủ
    val email: String = "", // Địa chỉ email
    val phone: String = "", // Số điện thoại
    val avatarUrl: String = "", // Đường dẫn ảnh đại diện
    val createdAtMillis: Long = 0L, // Thời điểm tạo tài khoản (epoch millis)
    val updatedAtMillis: Long = 0L, // Thời điểm cập nhật gần nhất (epoch millis)
    val isActive: Boolean = true, // Trạng thái tài khoản còn hoạt động hay không
    val bankAccountNumber: String = "", // Số tài khoản ngân hàng liên kết
    val bankOwnerName: String = "" // Tên chủ tài khoản ngân hàng
)

/**
 * Quỹ/Nhóm chi tiêu được lưu tại `groups/{groupId}`.
 */
data class SpendlyGroup( // Model quỹ/nhóm chia sẻ chi tiêu
    val groupId: String = "", // Mã định danh nhóm
    val name: String = "", // Tên nhóm/quỹ
    val description: String = "", // Mô tả mục đích nhóm/quỹ
    val avatarUrl: String = "", // Ảnh đại diện nhóm
    val ownerId: String = "", // UID của trưởng nhóm
    val inviteCode: String = "", // Mã mời tham gia nhóm
    val memberCount: Int = 0, // Tổng số thành viên
    val currency: String = "VND", // Đơn vị tiền tệ mặc định ("VND")
    val monthlyBudgetLimit: Long = 10_000_000L, // Hạn mức chi tiêu tổng theo tháng (mặc định 10.000.000đ)
    val createdAtMillis: Long = 0L, // Thời điểm tạo nhóm (epoch millis)
    val status: String = "ACTIVE", // Trạng thái nhóm (mặc định "ACTIVE")
    val memberIds: List<String> = emptyList(), // Danh sách UID các thành viên thuộc nhóm
    val fundBankAccountNumber: String = "ACC_STORE_MAIN" // Số tài khoản quỹ chung trên hệ thống ngân hàng mô phỏng
)

/**
 * Thành viên trong một nhóm tại `groups/{groupId}/members/{userId}`.
 */
data class SpendlyGroupMember( // Model thông tin và quyền hạn của một thành viên trong nhóm
    val userId: String = "", // UID của thành viên
    val displayName: String = "", // Tên hiển thị trong nhóm
    val initials: String = "", // Chữ viết tắt tên (dùng cho avatar chữ)
    val phone: String = "", // Số điện thoại thành viên
    val role: GroupRole = GroupRole.MEMBER, // Vai trò trong nhóm (mặc định MEMBER)
    val joinedAtMillis: Long = 0L, // Thời điểm tham gia nhóm (epoch millis)
    val status: String = "ACTIVE", // Trạng thái thành viên trong nhóm (mặc định "ACTIVE")
    val nickname: String = "", // Biệt danh trong nhóm (nếu có)
    val canAddExpense: Boolean = true, // Cờ cho phép thêm khoản chi hay không
    val bankAccountNumber: String = "", // Số tài khoản ngân hàng của thành viên
    val bankOwnerName: String = "" // Tên chủ tài khoản ngân hàng của thành viên
)

/**
 * Khoản chi tại `groups/{groupId}/expenses/{expenseId}`.
 */
data class SpendlyExpense( // Model một khoản chi tiêu chung của nhóm
    val expenseId: String = "", // Mã định danh khoản chi
    val groupId: String = "", // Mã nhóm chứa khoản chi
    val title: String = "", // Tiêu đề/tên khoản chi
    val amount: Long = 0L, // Tổng số tiền khoản chi (đơn vị tiền tệ của nhóm, thường là VND)
    val category: SpendlyCategory = SpendlyCategory.OTHER, // Danh mục chi tiêu
    val payerId: String = "", // UID người đã thanh toán khoản chi trước
    val payerName: String = "", // Tên người thanh toán
    val createdBy: String = "", // UID người tạo bản ghi khoản chi
    val splitType: SplitMethod = SplitMethod.EQUAL, // Phương thức chia tiền (EQUAL, PERCENTAGE, CUSTOM)
    val description: String = "", // Ghi chú hoặc chi tiết món/hóa đơn
    val receiptUrl: String = "", // Đường dẫn/URI ảnh hóa đơn đính kèm
    val expenseDateMillis: Long = 0L, // Ngày phát sinh khoản chi (epoch millis)
    val createdAtMillis: Long = 0L, // Thời điểm tạo bản ghi (epoch millis)
    val updatedAtMillis: Long = 0L, // Thời điểm cập nhật gần nhất (epoch millis)
    val status: RecordStatus = RecordStatus.ACTIVE // Trạng thái bản ghi (ACTIVE / CANCELLED)
)

/**
 * Chi tiết phần chia của một thành viên tại `groups/{groupId}/expenses/{expenseId}/participants/{userId}`.
 */
data class ExpenseParticipant( // Model phần nghĩa vụ/phần chia của từng thành viên trong một khoản chi
    val userId: String = "", // UID người tham gia chia tiền
    val displayName: String = "", // Tên hiển thị người tham gia
    val shareAmount: Long = 0L, // Số tiền phần chia của người này
    val percentage: Double = 0.0, // Tỷ lệ phần trăm tương ứng (nếu chia theo % hoặc lưu tỷ lệ)
    val paidAmount: Long = 0L // Số tiền người này đã trả trực tiếp cho khoản chi
)

/**
 * Khoản thu / nạp quỹ tại `groups/{groupId}/incomes/{incomeId}`.
 */
data class SpendlyIncome( // Model khoản thu hoặc đóng/nạp tiền vào quỹ nhóm
    val incomeId: String = "", // Mã định danh khoản thu
    val groupId: String = "", // Mã nhóm
    val title: String = "", // Tên/nội dung khoản thu
    val amount: Long = 0L, // Số tiền thu/nạp
    val payerId: String = "", // UID người nộp/thanh toán khoản thu
    val payerName: String = "", // Tên người nộp/thanh toán
    val category: SpendlyCategory = SpendlyCategory.OTHER, // Danh mục phân loại
    val description: String = "", // Ghi chú chi tiết
    val incomeDateMillis: Long = 0L, // Ngày ghi nhận khoản thu (epoch millis)
    val createdBy: String = "", // UID người tạo bản ghi
    val createdAtMillis: Long = 0L, // Thời điểm tạo bản ghi (epoch millis)
    val status: RecordStatus = RecordStatus.ACTIVE, // Trạng thái bản ghi (ACTIVE / CANCELLED)
    val isFundContribution: Boolean = true // Đánh dấu đây là khoản đóng góp vào quỹ chung hay không
)

/**
 * Số dư công nợ lũy kế của thành viên tại `groups/{groupId}/balances/{userId}`.
 */
data class MemberBalance( // Model tổng hợp công nợ lũy kế của từng thành viên trong nhóm
    val userId: String = "", // UID thành viên
    val totalPaid: Long = 0L, // Tổng số tiền đã trả
    val totalShare: Long = 0L, // Tổng số tiền phần chia phải chịu
    val netBalance: Long = 0L, // Số dư ròng (> 0: được nhận lại; < 0: đang nợ)
    val updatedAtMillis: Long = 0L // Thời điểm cập nhật số dư (epoch millis)
)

/**
 * Nhật ký hoạt động nhóm tại `groups/{groupId}/activities/{activityId}`.
 */
data class GroupActivity( // Model lưu lịch sử thao tác/hoạt động của thành viên trong nhóm
    val activityId: String = "", // Mã hoạt động
    val groupId: String = "", // Mã nhóm
    val actorId: String = "", // UID người thực hiện hành động
    val actorName: String = "", // Tên người thực hiện hành động
    val action: String = "", // Loại hành động (ví dụ tạo khoản chi, sửa ngân sách, duyệt thành viên...)
    val targetId: String = "", // ID đối tượng bị tác động (expenseId, settlementId, budgetId...)
    val description: String = "", // Nội dung mô tả chi tiết hoạt động
    val createdAtMillis: Long = 0L // Thời điểm xảy ra hoạt động (epoch millis)
)

/**
 * Thông báo người dùng tại `users/{userId}/notifications/{notificationId}`.
 */
data class SpendlyNotification( // Model thông báo gửi tới người dùng
    val id: String = "", // Mã thông báo
    val title: String = "", // Tiêu đề thông báo
    val body: String = "", // Nội dung thông báo
    val type: String = "", // Loại thông báo
    val groupId: String = "", // Mã nhóm liên quan (nếu có)
    val isRead: Boolean = false, // Đã đọc thông báo hay chưa
    val createdAtMillis: Long = 0L // Thời điểm tạo thông báo (epoch millis)
)

/**
 * Trạng thái quy trình quyết toán công nợ 2 bước (Đề xuất -> Xác nhận / Từ chối).
 */
enum class SettlementStatus(val label: String) { // Enum trạng thái giao dịch quyết toán công nợ
    PENDING("Chờ xác nhận"), // Đã đề xuất, chờ người nhận xác nhận
    CONFIRMED("Đã xác nhận"), // Đã xác nhận hoàn tất quyết toán
    REJECTED("Từ chối"); // Đã bị từ chối

    companion object { // Parse chuỗi sang SettlementStatus (trim khoảng trắng, không phân biệt hoa/thường), mặc định PENDING
        fun fromRaw(raw: String?): SettlementStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: PENDING
    }
}

/**
 * Giao dịch đề xuất quyết toán công nợ tại `groups/{groupId}/settlements/{settlementId}`.
 */
data class SpendlySettlement( // Model giao dịch thanh toán/quyết toán công nợ giữa hai thành viên
    val settlementId: String = "", // Mã giao dịch quyết toán
    val groupId: String = "", // Mã nhóm
    val fromUserId: String = "", // UID người trả nợ / chuyển tiền quyết toán
    val fromUserName: String = "", // Tên người chuyển tiền quyết toán
    val toUserId: String = "", // UID người nhận tiền quyết toán
    val toUserName: String = "", // Tên người nhận tiền quyết toán
    val amount: Long = 0L, // Số tiền quyết toán
    val status: SettlementStatus = SettlementStatus.PENDING, // Trạng thái quyết toán (mặc định PENDING)
    val note: String = "", // Ghi chú giao dịch
    val bankInfo: String = "", // Thông tin ngân hàng / đối chiếu (nếu có)
    val createdBy: String = "", // UID người tạo đề xuất quyết toán
    val createdAtMillis: Long = 0L, // Thời điểm tạo đề xuất (epoch millis)
    val confirmedAtMillis: Long? = null, // Thời điểm xác nhận/từ chối (nullable)
    val confirmedBy: String? = null // UID người thực hiện xác nhận/từ chối (nullable)
)

/**
 * Mức độ sức khỏe ngân sách 4 cấp độ (Bình thường, Theo dõi, Cảnh báo, Vượt ngân sách).
 */
enum class BudgetHealthLevel(val label: String) { // Enum 4 mức đánh giá tình trạng sử dụng ngân sách
    NORMAL("Bình thường"), // 0–50%
    WATCH("Theo dõi"), // 50–80%
    WARNING("Cảnh báo"), // 80–100%
    EXCEEDED("Vượt ngân sách"); // >100%

    companion object { // Parse chuỗi sang BudgetHealthLevel, mặc định NORMAL
        fun fromRaw(raw: String?): BudgetHealthLevel =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NORMAL
    }
}

/**
 * Cấu hình ngân sách nhóm hoặc theo danh mục tại `groups/{groupId}/budgets/{budgetId}`.
 */
data class SpendlyBudget( // Model định nghĩa hạn mức ngân sách cho nhóm hoặc danh mục cụ thể
    val budgetId: String = "", // Mã cấu hình ngân sách
    val groupId: String = "", // Mã nhóm
    val name: String = "", // Tên ngân sách
    val limitAmount: Long = 0L, // Hạn mức tối đa cho phép
    val period: String = "MONTHLY", // Chu kỳ ngân sách (mặc định "MONTHLY")
    val startDateMillis: Long = 0L, // Ngày bắt đầu chu kỳ (epoch millis)
    val endDateMillis: Long = 0L, // Ngày kết thúc chu kỳ (epoch millis)
    val category: SpendlyCategory? = null, // Danh mục áp dụng; null nghĩa là áp dụng cho toàn nhóm
    val isActive: Boolean = true, // Ngân sách có đang được kích hoạt hay không
    val createdBy: String = "", // UID người tạo/cấu hình
    val updatedAtMillis: Long = 0L // Thời điểm cập nhật gần nhất (epoch millis)
)

/**
 * Tổng hợp tiến độ sử dụng và trạng thái cảnh báo của một ngân sách.
 */
data class BudgetStatusSummary( // Model kết quả tính toán mức sử dụng thực tế so với ngân sách
    val budget: SpendlyBudget, // Cấu hình ngân sách gốc
    val spentAmount: Long, // Số tiền đã chi thuộc phạm vi ngân sách
    val remainingAmount: Long, // Số tiền còn lại (có thể âm nếu vượt hạn mức)
    val usagePercent: Float, // Tỷ lệ phần trăm đã sử dụng
    val level: BudgetHealthLevel // Mức độ sức khỏe ngân sách tương ứng
)

/**
 * Trạng thái yêu cầu tham gia quỹ nhóm chờ Thủ quỹ / Quản trị viên duyệt.
 */
enum class JoinRequestStatus(val label: String) { // Enum trạng thái đơn xin vào nhóm
    PENDING("Chờ duyệt"), // Đang chờ duyệt
    APPROVED("Đã duyệt"), // Đã được chấp thuận vào nhóm
    REJECTED("Từ chối"), // Bị từ chối
    CANCELLED("Đã hủy"); // Người gửi đã hủy yêu cầu

    companion object { // Parse chuỗi sang JoinRequestStatus, mặc định PENDING
        fun fromRaw(raw: String?): JoinRequestStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: PENDING
    }
}

/**
 * Yêu cầu tham gia quỹ nhóm lưu đồng thời tại:
 * - `groups/{groupId}/join_requests/{userId}`
 * - `users/{userId}/join_requests/{groupId}`
 */
data class SpendlyJoinRequest( // Model yêu cầu tham gia nhóm qua mã mời hoặc mã QR
    val requestId: String = "", // Mã yêu cầu
    val groupId: String = "", // Mã nhóm muốn tham gia
    val groupName: String = "", // Tên nhóm muốn tham gia
    val inviteCode: String = "", // Mã mời được sử dụng (nếu có)
    val userId: String = "", // UID người xin vào nhóm
    val displayName: String = "", // Tên hiển thị của người xin vào
    val email: String = "", // Email người xin vào
    val phone: String = "", // Số điện thoại người xin vào
    val initials: String = "", // Chữ viết tắt tên
    val status: JoinRequestStatus = JoinRequestStatus.PENDING, // Trạng thái duyệt (mặc định PENDING)
    val createdAtMillis: Long = 0L, // Thời điểm gửi yêu cầu (epoch millis)
    val reviewedAtMillis: Long? = null, // Thời điểm xét duyệt (nullable)
    val reviewedBy: String? = null, // UID người xét duyệt (nullable)
    val reviewedByName: String? = null // Tên người xét duyệt (nullable)
)

/**
 * Kết quả sau khi người dùng gửi yêu cầu tham gia quỹ bằng mã mời hoặc mã QR.
 */
sealed interface JoinRequestSubmissionResult { // Các trường hợp kết quả sau khi nộp yêu cầu tham gia nhóm
    data class PendingApproval( // Yêu cầu đã tạo hoặc đang chờ duyệt
        val request: SpendlyJoinRequest, // Chi tiết yêu cầu tham gia
        val alreadyPending: Boolean = false // True nếu trước đó đã có yêu cầu đang chờ duyệt
    ) : JoinRequestSubmissionResult

    data class AlreadyMember( // Người dùng đã là thành viên của nhóm này
        val group: SpendlyGroup // Thông tin nhóm hiện tại
    ) : JoinRequestSubmissionResult
}