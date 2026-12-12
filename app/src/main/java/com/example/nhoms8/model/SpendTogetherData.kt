package com.example.nhoms8.model

import androidx.compose.ui.graphics.Color
import com.example.nhoms8.ExpenseCategory
import com.example.nhoms8.GroupMember
import com.example.nhoms8.HistoryItemType
import com.example.nhoms8.HistoryTransactionItem
import com.example.nhoms8.RecentTransaction
import com.example.nhoms8.TransactionIconType
import com.example.nhoms8.algorithm.FintechAlgorithm
import com.example.nhoms8.domain.model.SpendlyCategory

/**
 * Thông tin tài khoản người dùng đang đăng nhập (Trưởng nhóm: Lê Văn Hùng)
 */
data class UserProfile(
    val id: String = "",
    val name: String = "",
    val initials: String = "",
    val phoneNumber: String = "",
    val groupName: String = "",
    val isLeader: Boolean = false,
    val totalBalanceFormatted: String = "0 đ"
)

/**
 * Phân bổ chi tiêu theo danh mục phục vụ vẽ biểu đồ Donut trực quan
 */
data class CategoryReportItem(
    val category: ExpenseCategory,
    val categoryName: String,
    val amount: Long,
    val amountFormatted: String,
    val percentage: Float, // 0.0 -> 100.0%
    val sweepAngle: Float, // percentage * 3.6f
    val color: Color
)

/**
 * Phân bổ chi tiêu theo thành viên phục vụ vẽ biểu đồ cột (Bar Chart)
 */
data class MemberReportItem(
    val memberId: String,
    val memberName: String,
    val shortName: String,
    val amount: Long,
    val amountFormatted: String,
    val heightRatio: Float // 0.0 -> 1.0f tỷ lệ chiều cao tương ứng cột cao nhất
)

/**
 * Trạng thái ngân sách và quỹ nhóm
 */
data class BudgetState(
    val totalBalance: Long = 0L,
    val depositedAmount: Long = 0L,
    val spentAmount: Long = 0L,
    val monthlyLimit: Long = 10000000L,
    val monthLabel: String = "Tháng 11"
) {
    val totalBalanceFormatted: String get() = FintechAlgorithm.formatVnd(totalBalance)
    val depositedAmountFormatted: String get() = FintechAlgorithm.formatVnd(depositedAmount)
    val spentAmountFormatted: String get() = FintechAlgorithm.formatVnd(spentAmount)
    val monthlyLimitFormatted: String get() = FintechAlgorithm.formatVnd(monthlyLimit)
}

/**
 * Giao dịch chi tiết trong hệ thống
 */
data class TransactionRecord(
    val id: String,
    val title: String,
    val subtitle: String,
    val amount: Long,
    val isIncome: Boolean,
    val category: ExpenseCategory = ExpenseCategory.FOOD,
    val payerId: String = "1",
    val payerName: String = "Lê Văn Hùng",
    val dateHeader: String = "Hôm nay",
    val timestamp: Long = System.currentTimeMillis()
) {
    fun toRecentTransaction(): RecentTransaction {
        val sign = if (isIncome) "+" else "-"
        return RecentTransaction(
            id = id,
            title = title,
            subtitle = subtitle,
            amountFormatted = "$sign${FintechAlgorithm.formatVnd(amount)}",
            isIncome = isIncome,
            iconType = when (category) {
                ExpenseCategory.FOOD -> TransactionIconType.GROCERY
                ExpenseCategory.HOUSING -> TransactionIconType.INTERNET
                ExpenseCategory.TRANSPORT -> TransactionIconType.GROCERY
                ExpenseCategory.OTHER -> if (isIncome) TransactionIconType.DEPOSIT else TransactionIconType.GROCERY
            }
        )
    }

    fun toHistoryTransactionItem(): HistoryTransactionItem {
        val sign = if (isIncome) "+" else "-"
        return HistoryTransactionItem(
            id = id,
            title = title,
            subtitle = subtitle,
            amountFormatted = "$sign${FintechAlgorithm.formatVnd(amount)}",
            isIncome = isIncome,
            type = when (category) {
                ExpenseCategory.FOOD -> HistoryItemType.GROCERY
                ExpenseCategory.HOUSING -> HistoryItemType.INTERNET
                ExpenseCategory.TRANSPORT -> HistoryItemType.TAXI
                ExpenseCategory.OTHER -> if (isIncome) HistoryItemType.DEPOSIT else HistoryItemType.COFFEE
            }
        )
    }
}

/**
 * Dữ liệu khoản chi nháp đang chuẩn bị chia tiền
 */
data class DraftExpense(
    val title: String = "",
    val amount: Long = 0L,
    val category: ExpenseCategory = ExpenseCategory.FOOD,
    val note: String = ""
)

/**
 * Trạng thái lọc lịch sử giao dịch
 */
data class TransactionFilter(
    val searchQuery: String = "",
    val selectedCategory: ExpenseCategory? = null,
    val selectedMemberId: String? = null,
    val selectedMonth: String = "Tháng 11"
)

/**
 * Thẻ khoản chi được AI trích xuất từ câu thoại tự nhiên của người dùng
 */
data class ChatExpenseProposal(
    val title: String,
    val amount: Long,
    val amountFormatted: String,
    val category: ExpenseCategory = ExpenseCategory.FOOD,
    val categoryName: String = "Ăn uống",
    val payerName: String = "Lê Văn Hùng",
    val splitSummary: String = "Chia đều cho cả nhóm",
    val isConfirmed: Boolean = false,
    val spendlyCategory: SpendlyCategory? = null,
    val description: String = "",
    val receiptUrl: String = "",
    val expenseDateMillis: Long? = null
)

/**
 * Thẻ gợi ý tin nhắn nhắc nợ vui vẻ, lịch sự
 */
data class ChatReminderProposal(
    val recipientName: String,
    val amountFormatted: String,
    val suggestedMessage: String,
    val isCopied: Boolean = false
)

/**
 * Một thành viên nhận tiền trong bảng đề xuất giải ngân quỹ nhóm từ FinSprout AI
 */
data class ChatDisbursementRecipient(
    val userId: String = "",
    val memberName: String,
    val bankAccountNumber: String = "",
    val amount: Long,
    val amountFormatted: String
)

/**
 * Thẻ bảng đề xuất giải ngân quỹ nhóm từ tài khoản MockBank chung về tài khoản thành viên
 */
data class ChatDisbursementProposal(
    val title: String,
    val totalAmount: Long,
    val totalAmountFormatted: String,
    val fundAccountNumber: String = "ACC_STORE_MAIN",
    val recipients: List<ChatDisbursementRecipient>,
    val isConfirmed: Boolean = false,
    val isProcessing: Boolean = false,
    val batchId: String = "",
    val errorMessage: String? = null
)

/**
 * Tin nhắn trong cuộc trò chuyện với Trợ lý FinSprout AI
 */
data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val isFromUser: Boolean,
    val timestampFormatted: String = "Vừa xong",
    val expenseProposal: ChatExpenseProposal? = null,
    val reminderProposal: ChatReminderProposal? = null,
    val disbursementProposal: ChatDisbursementProposal? = null
)
