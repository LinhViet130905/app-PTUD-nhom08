package com.example.nhoms8.feature.budgets // Khai báo package thuộc module quản lý ngân sách

import androidx.compose.animation.core.animateFloatAsState // Tạo animation nội suy float khi giá trị thay đổi
import androidx.compose.animation.core.tween // Cấu hình thời lượng chuyển động cho animation
import androidx.compose.foundation.background // Tô màu nền cho composable
import androidx.compose.foundation.border // Vẽ đường viền bao quanh composable
import androidx.compose.foundation.clickable // Bắt sự kiện chạm/bấm vào composable
import androidx.compose.foundation.layout.Arrangement // Quy định cách sắp xếp và khoảng cách giữa các phần tử con
import androidx.compose.foundation.layout.Box // Khung chứa xếp chồng các phần tử
import androidx.compose.foundation.layout.Column // Khung chứa các phần tử theo chiều dọc
import androidx.compose.foundation.layout.ExperimentalLayoutApi // Cho phép sử dụng FlowRow
import androidx.compose.foundation.layout.FlowRow // Xếp phần tử theo hàng ngang và tự rớt dòng khi hết chiều ngang
import androidx.compose.foundation.layout.PaddingValues // Quy định khoảng cách đệm bên trong theo 4 hướng
import androidx.compose.foundation.layout.Row // Khung chứa các phần tử theo chiều ngang
import androidx.compose.foundation.layout.Spacer // Tạo khoảng trống giãn cách giữa các phần tử
import androidx.compose.foundation.layout.fillMaxHeight // Kéo hết chiều cao khả dụng
import androidx.compose.foundation.layout.fillMaxSize // Kéo rộng hết cả chiều ngang lẫn chiều dọc
import androidx.compose.foundation.layout.fillMaxWidth // Kéo rộng hết chiều ngang
import androidx.compose.foundation.layout.height // Đặt chiều cao cố định
import androidx.compose.foundation.layout.navigationBarsPadding // Chừa khoảng trống đáy tránh thanh điều hướng hệ thống che
import androidx.compose.foundation.layout.padding // Tạo khoảng cách đệm bên ngoài composable
import androidx.compose.foundation.layout.size // Đặt kích thước vuông (rộng = cao)
import androidx.compose.foundation.layout.statusBarsPadding // Chừa khoảng trống trên cùng tránh thanh trạng thái che
import androidx.compose.foundation.layout.width // Đặt chiều rộng cố định
import androidx.compose.foundation.lazy.LazyColumn // Danh sách cuộn dọc tối ưu hiệu năng cho nhiều item
import androidx.compose.foundation.lazy.items // Duyệt danh sách dữ liệu bên trong LazyColumn
import androidx.compose.foundation.rememberScrollState // Nhớ trạng thái cuộn dọc cho Column có verticalScroll
import androidx.compose.foundation.shape.CircleShape // Hình dạng tròn khép kín
import androidx.compose.foundation.text.KeyboardOptions // Cấu hình bàn phím nhập liệu (như bàn phím số)
import androidx.compose.foundation.verticalScroll // Cho phép cuộn dọc nội dung khi cao hơn khung chứa
import androidx.compose.material.icons.Icons // Kho biểu tượng Material mặc định
import androidx.compose.material.icons.automirrored.rounded.ArrowBack // Biểu tượng mũi tên quay lại
import androidx.compose.material.icons.rounded.AccountBalanceWallet // Biểu tượng ví/ngân sách
import androidx.compose.material.icons.rounded.Add // Biểu tượng dấu cộng thêm mới
import androidx.compose.material.icons.rounded.Bolt // Biểu tượng tia sét (danh mục Tiện ích/Sinh hoạt)
import androidx.compose.material.icons.rounded.Category // Biểu tượng danh mục chung
import androidx.compose.material.icons.rounded.Celebration // Biểu tượng lễ hội/giải trí
import androidx.compose.material.icons.rounded.CheckCircle // Biểu tượng dấu tích trong vòng tròn (an toàn/thành công)
import androidx.compose.material.icons.rounded.Close // Biểu tượng dấu X đóng
import androidx.compose.material.icons.rounded.DeleteOutline // Biểu tượng thùng rác xóa
import androidx.compose.material.icons.rounded.DirectionsCar // Biểu tượng xe hơi (danh mục Di chuyển)
import androidx.compose.material.icons.rounded.Edit // Biểu tượng cây bút chỉnh sửa
import androidx.compose.material.icons.rounded.ErrorOutline // Biểu tượng dấu chấm than báo lỗi
import androidx.compose.material.icons.rounded.Home // Biểu tượng ngôi nhà (danh mục Nhà ở)
import androidx.compose.material.icons.rounded.Info // Biểu tượng chữ "i" thông tin/theo dõi
import androidx.compose.material.icons.rounded.MedicalServices // Biểu tượng y tế/sức khỏe
import androidx.compose.material.icons.rounded.NotificationsActive // Biểu tượng chuông cảnh báo vượt mức
import androidx.compose.material.icons.rounded.Restaurant // Biểu tượng dao nĩa (danh mục Ăn uống)
import androidx.compose.material.icons.rounded.School // Biểu tượng mũ cử nhân (danh mục Giáo dục)
import androidx.compose.material.icons.rounded.ShoppingBag // Biểu tượng túi mua sắm
import androidx.compose.material.icons.rounded.WarningAmber // Biểu tượng tam giác cảnh báo
import androidx.compose.material3.AlertDialog // Hộp thoại cảnh báo/xác nhận của Material 3
import androidx.compose.material3.CircularProgressIndicator // Vòng xoay báo đang tải dữ liệu
import androidx.compose.material3.Icon // Vẽ biểu tượng vector
import androidx.compose.material3.IconButton // Nút bấm chỉ chứa icon
import androidx.compose.material3.MaterialTheme // Truy cập bảng màu, kiểu chữ và chủ đề của app
import androidx.compose.material3.OutlinedTextField // Ô nhập liệu có đường viền
import androidx.compose.material3.OutlinedTextFieldDefaults // Tùy chỉnh màu sắc cho OutlinedTextField
import androidx.compose.material3.Text // Hiển thị văn bản
import androidx.compose.material3.TextButton // Nút bấm dạng chữ
import androidx.compose.runtime.Composable // Đánh dấu hàm dựng giao diện Compose
import androidx.compose.runtime.getValue // Đọc giá trị State thông qua từ khóa `by`
import androidx.compose.runtime.mutableStateOf // Tạo biến trạng thái thay đổi được trên UI
import androidx.compose.runtime.remember // Nhớ giá trị qua các lần vẽ lại (recompose)
import androidx.compose.runtime.setValue // Cập nhật giá trị mới cho State qua từ khóa `by`
import androidx.compose.ui.Alignment // Quy định cách căn chỉnh vị trí bên trong khung chứa
import androidx.compose.ui.Modifier // Gắn thuộc tính giao diện và tương tác cho composable
import androidx.compose.ui.draw.clip // Cắt giao diện theo hình dạng
import androidx.compose.ui.graphics.Color // Đại diện một màu sắc
import androidx.compose.ui.graphics.vector.ImageVector // Kiểu dữ liệu của biểu tượng vector
import androidx.compose.ui.semantics.Role // Báo cho hệ thống biết phần tử đóng vai trò gì (Button, RadioButton...)
import androidx.compose.ui.text.font.FontWeight // Độ đậm nhạt của chữ
import androidx.compose.ui.text.input.KeyboardType // Kiểu bàn phím nhập liệu (như Number)
import androidx.compose.ui.text.style.TextAlign // Căn lề văn bản (giữa, trái, phải)
import androidx.compose.ui.text.style.TextOverflow // Xử lý khi chữ vượt quá độ dài (hiện dấu "...")
import androidx.compose.ui.tooling.preview.Preview // Xem trước giao diện trực tiếp trong Android Studio
import androidx.compose.ui.unit.dp // Đơn vị đo kích thước giao diện
import androidx.lifecycle.compose.collectAsStateWithLifecycle // Lắng nghe StateFlow theo vòng đời màn hình
import com.example.nhoms8.algorithm.FintechAlgorithm // Tiện ích định dạng tiền VNĐ và đọc số thành chữ
import com.example.nhoms8.core.designsystem.BudgetProgressRing // Vòng tròn hiển thị phần trăm tiến độ ngân sách
import com.example.nhoms8.core.designsystem.GlassCard // Thẻ kính mờ dùng chung
import com.example.nhoms8.core.designsystem.GradientCard // Thẻ nền chuyển sắc dùng chung
import com.example.nhoms8.core.designsystem.OrganicBackground // Hình nền trang trí dùng chung
import com.example.nhoms8.core.designsystem.SpendlyButton // Nút bấm chuẩn của ứng dụng Spendly
import com.example.nhoms8.domain.model.BudgetHealthLevel // Enum 4 cấp độ sức khỏe ngân sách (NORMAL, WATCH, WARNING, EXCEEDED)
import com.example.nhoms8.domain.model.BudgetStatusSummary // Model tổng hợp trạng thái sử dụng của một ngân sách
import com.example.nhoms8.domain.model.SpendlyBudget // Model cấu hình một ngân sách (hạn mức, danh mục, tên...)
import com.example.nhoms8.domain.model.SpendlyCategory // Enum các danh mục chi tiêu
import com.example.nhoms8.ui.theme.SpendlyShapeTokens // Bộ quy định bo góc chung
import com.example.nhoms8.ui.theme.SpendlySkyTint // Màu nền xanh nhạt bổ trợ
import com.example.nhoms8.ui.theme.SpendlyTextStyles // Bộ kiểu chữ đặc thù (như moneyHero, moneySmall)
import com.example.nhoms8.ui.theme.SpendlyTheme // Giao diện chủ đạo bao bọc toàn bộ ứng dụng
import com.example.nhoms8.ui.theme.spendlyColors // Bảng màu sáng/tối riêng của Spendly
import dev.chrisbanes.haze.HazeState // State hỗ trợ hiệu ứng kính mờ
import dev.chrisbanes.haze.rememberHazeState // Tạo và nhớ HazeState
import kotlin.math.roundToInt // Làm tròn số thực sang số nguyên gần nhất[cite: 11]

/**
 * quản lý ngân sách theo nhóm và danh mục, hiển thị tiến độ chi tiêu
 * và hỗ trợ thêm/sửa/xóa ngân sách qua
 */
private data class BudgetLimitPreset( // Cấu trúc dữ liệu cho các nút chọn nhanh hạn mức ngân sách
    val label: String, // Nhãn hiển thị nhanh (ví dụ "2 tr", "5 tr")
    val amount: Long // Giá trị hạn mức tương ứng tính bằng đồng
)

private val BUDGET_LIMIT_PRESETS = listOf( // Danh sách 4 mức hạn mức gợi ý nhanh khi tạo/sửa ngân sách
    BudgetLimitPreset("2 tr", 2_000_000L),
    BudgetLimitPreset("5 tr", 5_000_000L),
    BudgetLimitPreset("10 tr", 10_000_000L),
    BudgetLimitPreset("20 tr", 20_000_000L)
)

private data class BudgetHealthStyle( // Bộ giao diện (màu nền, màu chữ, màu nhấn, icon, nhãn ngưỡng) cho từng cấp độ cảnh báo
    val containerColor: Color,
    val contentColor: Color,
    val accentColor: Color,
    val icon: ImageVector,
    val thresholdLabel: String
)

/**
 * Màn hình Quản lý Ngân sách nhóm & danh mục với cảnh báo sức khỏe chi tiêu 4 cấp độ
 * (Bình thường 0-50%, Theo dõi 50-80%, Cảnh báo 80-100%, Vượt ngân sách >100%).
 */
@Composable // Hàm màn hình chính nối BudgetViewModel với giao diện thuần trạng thái BudgetManagementContent
fun BudgetManagementScreen(
    groupId: String, // ID quỹ nhóm đang quản lý ngân sách
    currentUserId: String, // ID người dùng hiện tại (ghi nhận người tạo/cập nhật ngân sách)
    viewModel: BudgetViewModel, // ViewModel quản lý luồng dữ liệu và thao tác ngân sách
    onBackClicked: () -> Unit, // Callback điều hướng quay lại màn hình trước
    modifier: Modifier = Modifier
) {
    val uiState by remember(groupId, viewModel) { // Lắng nghe luồng ngân sách của groupId theo vòng đời màn hình
        viewModel.observeGroupBudgets(groupId)
    }.collectAsStateWithLifecycle()

    BudgetManagementContent( // Dựng giao diện và ủy quyền các thao tác xuống BudgetViewModel
        uiState = uiState,
        onBackClicked = {
            viewModel.clearMessages() // Xóa thông báo tạm thời trước khi rời màn hình
            onBackClicked()
        },
        onUpsertBudget = { budgetId, name, limitAmount, category, onDone ->
            viewModel.upsertBudget(
                groupId = groupId,
                budgetId = budgetId,
                name = name,
                limitAmount = limitAmount,
                category = category,
                createdBy = currentUserId,
                onSuccess = onDone
            )
        },
        onDeleteBudget = { budgetId ->
            viewModel.deleteBudget(groupId = groupId, budgetId = budgetId)
        },
        onDismissMessage = viewModel::clearMessages,
        modifier = modifier
    )
}

/**
 * Giao diện thuần trạng thái cho màn hình Quản lý Ngân sách 4 cấp độ.
 */
@Composable // Dựng toàn bộ bố cục, danh sách ngân sách và các hộp thoại thêm/sửa/xóa
fun BudgetManagementContent(
    uiState: BudgetUiState,
    onBackClicked: () -> Unit = {},
    onUpsertBudget: (
        budgetId: String?,
        name: String,
        limitAmount: Long,
        category: SpendlyCategory?,
        onSuccess: () -> Unit
    ) -> Unit = { _, _, _, _, _ -> },
    onDeleteBudget: (String) -> Unit = {},
    onDismissMessage: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.spendlyColors // Lấy bảng màu theo theme hiện tại
    val hazeState = rememberHazeState() // Tạo state làm mờ nền cho các thẻ kính mờ

    var showEditorDialog by remember { mutableStateOf(false) } // Điều khiển mở/đóng dialog thêm hoặc sửa ngân sách
    var editingBudget by remember { mutableStateOf<SpendlyBudget?>(null) } // Lưu ngân sách đang sửa (null nếu tạo mới)
    var deletingBudget by remember { mutableStateOf<SpendlyBudget?>(null) } // Lưu ngân sách đang chờ xác nhận xóa

    OrganicBackground( // Vẽ nền trang trí phía sau toàn màn hình
        modifier = modifier.fillMaxSize(),
        hazeState = hazeState
    ) {
        if (uiState.isLoading) { // Hiển thị vòng xoay khi đang tải dữ liệu ngân sách
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = colors.primaryLavender)
            }
        } else {
            LazyColumn( // Danh sách cuộn dọc chứa toàn bộ các khối nội dung
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "top_bar") { // Thanh tiêu đề kèm nút quay lại và nút '+' thêm ngân sách
                    BudgetTopBar(
                        title = "Quản lý Ngân sách",
                        subtitle = uiState.groupName.ifBlank { "Quỹ chi tiêu Spendly" },
                        onBackClicked = onBackClicked,
                        onAddClick = {
                            editingBudget = null
                            showEditorDialog = true
                        },
                        hazeState = hazeState
                    )
                }

                item(key = "hero_summary") { // Thẻ nổi bật tổng quan ngân sách nhóm và vòng tiến độ
                    OverallBudgetHeroCard(
                        summary = uiState.overallSummary,
                        onEditOverallClick = {
                            editingBudget = uiState.overallSummary.budget
                            showEditorDialog = true
                        }
                    )
                }

                val feedbackMessage = uiState.errorMessage ?: uiState.successMessage
                if (!feedbackMessage.isNullOrBlank()) { // Banner hiển thị thông báo lỗi hoặc thành công (nếu có)
                    item(key = "feedback_banner") {
                        BudgetFeedbackBanner(
                            message = feedbackMessage,
                            isError = uiState.errorMessage != null,
                            onDismiss = onDismissMessage
                        )
                    }
                }

                item(key = "threshold_guide") { // Thẻ giải thích hệ thống cảnh báo 4 cấp độ và tô nổi cấp độ hiện tại
                    BudgetThresholdsExplainerCard(
                        overallLevel = uiState.overallSummary.level,
                        overallPercent = uiState.overallSummary.usagePercent,
                        hazeState = hazeState
                    )
                }

                item(key = "section_header") { // Tiêu đề khu vực danh sách ngân sách đã thiết lập
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Ngân sách đã thiết lập",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${uiState.budgetSummaries.size} cấu hình đang theo dõi",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                    }
                }

                if (uiState.budgetSummaries.isEmpty()) { // Trạng thái rỗng khi nhóm chưa có cấu hình ngân sách nào
                    item(key = "empty_budgets") {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            hazeState = hazeState,
                            contentPadding = PaddingValues(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = colors.primaryLavender,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = "Chưa có ngân sách riêng theo danh mục",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Thêm ngân sách cho Toàn nhóm hoặc từng danh mục (Ăn uống, Di chuyển...) để nhận cảnh báo sớm theo 4 cấp độ.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items( // Hiển thị từng thẻ ngân sách kèm nút sửa và xóa
                        items = uiState.budgetSummaries,
                        key = { it.budget.budgetId.ifBlank { it.budget.name + "_" + it.budget.category?.name } }
                    ) { summary ->
                        BudgetSummaryCard(
                            summary = summary,
                            hazeState = hazeState,
                            onEditClick = {
                                editingBudget = summary.budget
                                showEditorDialog = true
                            },
                            onDeleteClick = {
                                deletingBudget = summary.budget
                            }
                        )
                    }
                }

                item(key = "add_budget_cta") { // Nút lớn ở cuối danh sách để thêm ngân sách mới
                    SpendlyButton(
                        text = "+ Thêm ngân sách",
                        onClick = {
                            editingBudget = null
                            showEditorDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = Icons.Rounded.Add
                    )
                }
            }
        }
    }

    if (showEditorDialog) { // Hộp thoại thêm mới hoặc chỉnh sửa ngân sách
        UpsertBudgetDialog(
            initialBudget = editingBudget,
            isSaving = uiState.isSaving,
            onDismiss = {
                if (!uiState.isSaving) showEditorDialog = false
            },
            onSave = { budgetId, name, limitAmount, category ->
                onUpsertBudget(budgetId, name, limitAmount, category) {
                    showEditorDialog = false
                    editingBudget = null
                }
            }
        )
    }

    val targetDelete = deletingBudget
    if (targetDelete != null) { // Hộp thoại xác nhận trước khi xóa ngân sách
        AlertDialog(
            onDismissRequest = {
                if (!uiState.isSaving) deletingBudget = null
            },
            containerColor = colors.surfaceElevated,
            title = {
                Text(
                    text = "Xóa ngân sách?",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
            },
            text = {
                Text(
                    text = "Bạn muốn xóa cấu hình \"${targetDelete.name}\"? Lịch sử các khoản chi đã ghi nhận sẽ không bị ảnh hưởng.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
            },
            confirmButton = { // Nút xác nhận xóa ngân sách
                TextButton(
                    enabled = !uiState.isSaving,
                    onClick = {
                        deletingBudget = null
                        onDeleteBudget(targetDelete.budgetId)
                    }
                ) {
                    Text(
                        text = "Xóa ngân sách",
                        color = colors.coralDeep,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = { // Nút giữ lại, hủy thao tác xóa
                TextButton(
                    enabled = !uiState.isSaving,
                    onClick = { deletingBudget = null }
                ) {
                    Text("Giữ lại", color = colors.textMuted)
                }
            }
        )
    }
}

@Composable // Thanh tiêu đề màn hình ngân sách: nút quay lại, tiêu đề + tên quỹ, nút thêm nhanh
private fun BudgetTopBar(
    title: String,
    subtitle: String,
    onBackClicked: () -> Unit,
    onAddClick: () -> Unit,
    hazeState: HazeState
) {
    val colors = MaterialTheme.spendlyColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlassCard( // Nút quay lại dạng kính mờ tròn
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onBackClicked),
            hazeState = hazeState,
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Quay lại",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) { // Tiêu đề màn hình và tên nhóm/quỹ
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box( // Nút '+' tròn mở hộp thoại tạo ngân sách mới
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.lavenderContainer)
                .clickable(role = Role.Button, onClick = onAddClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Thêm ngân sách",
                tint = colors.deepLavender,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable // Thẻ nổi bật hiển thị ngân sách tổng nhóm, số tiền đã chi/còn lại/vượt mức và vòng tiến độ
private fun OverallBudgetHeroCard(
    summary: BudgetStatusSummary,
    onEditOverallClick: () -> Unit
) {
    val colors = MaterialTheme.spendlyColors
    val progressRatio = (summary.usagePercent / 100f).coerceAtLeast(0f) // Tỷ lệ phần trăm quy về [0f..1f+] cho vòng tiến độ
    val isExceeded = summary.remainingAmount < 0L // True nếu số tiền đã chi vượt quá hạn mức

    GradientCard(modifier = Modifier.fillMaxWidth()) {
        Row( // Hàng đầu: nhãn ngân sách tổng nhóm bên trái, huy hiệu cấp độ sức khỏe bên phải
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "NGÂN SÁCH TỔNG NHÓM",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White.copy(alpha = 0.85f)
            )
            BudgetHealthBadge(level = summary.level)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row( // Thông tin hạn mức, đã chi, còn lại/vượt mức bên trái và vòng tròn tiến độ bên phải
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Hạn mức tháng",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.82f)
                )
                Text(
                    text = FintechAlgorithm.formatVnd(summary.budget.limitAmount),
                    style = SpendlyTextStyles.moneyHero,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Đã chi: ${FintechAlgorithm.formatVnd(summary.spentAmount)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.92f)
                )
                Text(
                    text = if (isExceeded) {
                        "Vượt hạn mức: ${FintechAlgorithm.formatVnd(-summary.remainingAmount)}"
                    } else {
                        "Còn lại: ${FintechAlgorithm.formatVnd(summary.remainingAmount)}"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isExceeded) colors.coral else colors.mint
                )
            }

            Box( // Khung nền trắng mờ chứa vòng tiến độ BudgetProgressRing
                modifier = Modifier
                    .size(82.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center
            ) {
                BudgetProgressRing(
                    progress = progressRatio,
                    size = 70.dp,
                    strokeWidth = 7.dp
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row( // Nút bấm mở hộp thoại điều chỉnh hạn mức tổng
            modifier = Modifier
                .clip(SpendlyShapeTokens.Pill)
                .background(Color.White.copy(alpha = 0.22f))
                .border(1.dp, Color.White.copy(alpha = 0.30f), SpendlyShapeTokens.Pill)
                .clickable(onClick = onEditOverallClick)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "Điều chỉnh hạn mức tổng",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable // Thẻ giải thích 4 cấp độ cảnh báo và làm nổi bật cấp độ đang áp dụng của tổng ngân sách
private fun BudgetThresholdsExplainerCard(
    overallLevel: BudgetHealthLevel,
    overallPercent: Float,
    hazeState: HazeState
) {
    val colors = MaterialTheme.spendlyColors
    val activeStyle = healthStyleFor(overallLevel)

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        hazeState = hazeState,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row( // Hàng mô tả cấp độ cảnh báo hiện tại và phần trăm đã dùng
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(activeStyle.containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = activeStyle.icon,
                    contentDescription = null,
                    tint = activeStyle.contentColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hệ thống cảnh báo 4 cấp độ (${overallPercent.roundToInt()}%)",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
                Text(
                    text = healthDescriptionFor(overallLevel),
                    style = MaterialTheme.typography.bodySmall,
                    color = activeStyle.contentColor
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow( // Danh sách 4 nhãn ngưỡng (0–50%, 50–80%, 80–100%, >100%); viền đậm cấp độ hiện tại
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BudgetHealthLevel.entries.forEach { level ->
                val style = healthStyleFor(level)
                val isCurrent = level == overallLevel
                Row(
                    modifier = Modifier
                        .clip(SpendlyShapeTokens.Pill)
                        .background(style.containerColor)
                        .then(
                            if (isCurrent) {
                                Modifier.border(1.2.dp, style.accentColor, SpendlyShapeTokens.Pill)
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(style.accentColor)
                    )
                    Text(
                        text = "${level.label} (${style.thresholdLabel})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = style.contentColor
                    )
                }
            }
        }
    }
}

@Composable // Thẻ hiển thị từng cấu hình ngân sách kèm thanh tiến độ có animation, số tiền và nút Sửa/Xóa
private fun BudgetSummaryCard(
    summary: BudgetStatusSummary,
    hazeState: HazeState,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val colors = MaterialTheme.spendlyColors
    val budget = summary.budget
    val style = healthStyleFor(summary.level)
    val clampedProgress = (summary.usagePercent / 100f).coerceIn(0f, 1f) // Giới hạn chiều rộng thanh tiến độ trong khoảng [0f..1f]
    val animatedFraction by animateFloatAsState( // Chạy animation mượt khi tỷ lệ sử dụng thay đổi
        targetValue = clampedProgress,
        animationSpec = tween(durationMillis = 450),
        label = "budget_bar_progress"
    )
    val isExceeded = summary.remainingAmount < 0L

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        hazeState = hazeState,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row( // Hàng đầu: icon danh mục/quỹ + tên ngân sách & phạm vi + huy hiệu cấp độ cảnh báo
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(SpendlyShapeTokens.CardSmall)
                    .background(colors.lavenderContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = budget.category?.icon() ?: Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = colors.deepLavender,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = budget.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = budget.category?.label ?: "Toàn nhóm",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
            }

            BudgetHealthBadge(level = summary.level)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row( // Dòng số tiền đã chi / hạn mức bên trái và phần trăm đã dùng bên phải
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Đã chi ${FintechAlgorithm.formatVnd(summary.spentAmount)} / ${FintechAlgorithm.formatVnd(budget.limitAmount)}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary
            )
            Text(
                text = "${summary.usagePercent.roundToInt()}%",
                style = SpendlyTextStyles.moneySmall,
                color = style.contentColor
            )
        }

        Spacer(modifier = Modifier.height(7.dp))

        Box( // Thanh nền xám nhạt của thanh tiến độ
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(SpendlyShapeTokens.Pill)
                .background(colors.divider.copy(alpha = 0.55f))
        ) {
            if (animatedFraction > 0f) { // Thanh màu thể hiện mức độ đã chi theo cấp độ cảnh báo
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedFraction)
                        .fillMaxHeight()
                        .clip(SpendlyShapeTokens.Pill)
                        .background(style.accentColor)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row( // Hàng cuối: số tiền còn lại / vượt hạn mức bên trái và 2 nút Sửa / Xóa bên phải
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isExceeded) {
                    "Vượt ${FintechAlgorithm.formatVnd(-summary.remainingAmount)}"
                } else {
                    "Còn lại ${FintechAlgorithm.formatVnd(summary.remainingAmount)}"
                },
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (isExceeded) colors.coralDeep else colors.textMuted
            )

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Sửa ngân sách",
                        tint = colors.deepLavender,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Xóa ngân sách",
                        tint = colors.coralDeep,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable // Nhãn hiển thị tên cấp độ sức khỏe ngân sách kèm icon tương ứng
private fun BudgetHealthBadge(level: BudgetHealthLevel) {
    val style = healthStyleFor(level)
    Row(
        modifier = Modifier
            .clip(SpendlyShapeTokens.Pill)
            .background(style.containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = style.icon,
            contentDescription = null,
            tint = style.contentColor,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = level.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = style.contentColor
        )
    }
}

@Composable // Banner phản hồi trạng thái (lỗi màu san hô hoặc thành công màu bạc hà) có nút đóng
private fun BudgetFeedbackBanner(
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.spendlyColors
    val bg = if (isError) colors.coralContainer else colors.mintContainer
    val border = if (isError) colors.coral else colors.mint
    val fg = if (isError) colors.coralDeep else colors.mintDeep
    val icon = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SpendlyShapeTokens.CardMedium)
            .background(bg)
            .border(1.dp, border, SpendlyShapeTokens.CardMedium)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = fg,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(28.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Đóng",
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable // Hộp thoại thêm mới hoặc chỉnh sửa ngân sách với preset hạn mức và chọn danh mục
private fun UpsertBudgetDialog(
    initialBudget: SpendlyBudget?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        budgetId: String?,
        name: String,
        limitAmount: Long,
        category: SpendlyCategory?
    ) -> Unit
) {
    val colors = MaterialTheme.spendlyColors
    val isEdit = initialBudget != null && initialBudget.budgetId.isNotBlank() // Phân biệt đang sửa ngân sách đã có ID hay tạo mới

    var selectedCategory by remember(initialBudget) { // Danh mục được chọn (null = Toàn nhóm)
        mutableStateOf(initialBudget?.category)
    }
    var nameText by remember(initialBudget) { // Tên ngân sách mặc định hoặc tên hiện có
        mutableStateOf(
            initialBudget?.name?.takeIf { it.isNotBlank() }
                ?: initialBudget?.category?.let { "Ngân sách ${it.label}" }
                ?: "Ngân sách tổng tháng"
        )
    }
    var hasCustomName by remember(initialBudget) { // Đánh dấu người dùng đã tự gõ tên chưa để tránh ghi đè khi đổi danh mục
        mutableStateOf(isEdit)
    }
    var limitDigits by remember(initialBudget) { // Chuỗi chữ số hạn mức ngân sách
        mutableStateOf(
            initialBudget?.limitAmount?.takeIf { it > 0L }?.toString() ?: "5000000"
        )
    }
    var localError by remember(initialBudget) { mutableStateOf<String?>(null) } // Lỗi kiểm tra dữ liệu nhập ngay trên dialog

    val parsedLimit = limitDigits.toLongOrNull() ?: 0L // Chuyển hạn mức sang Long an toàn

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        title = {
            Text(
                text = if (isEdit) "Sửa ngân sách" else "+ Thêm / Sửa ngân sách",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField( // Ô nhập tên ngân sách
                    value = nameText,
                    onValueChange = {
                        nameText = it
                        hasCustomName = true
                        localError = null
                    },
                    label = { Text("Tên ngân sách *") },
                    placeholder = { Text("VD: Ngân sách Ăn uống tháng 11") },
                    singleLine = true,
                    shape = SpendlyShapeTokens.CardSmall,
                    colors = budgetTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Hạn mức nhanh",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textPrimary
                )

                FlowRow( // Các nút chọn nhanh 2 tr, 5 tr, 10 tr, 20 tr
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BUDGET_LIMIT_PRESETS.forEach { preset ->
                        val selected = parsedLimit == preset.amount
                        Box(
                            modifier = Modifier
                                .clip(SpendlyShapeTokens.Pill)
                                .background(if (selected) colors.deepLavender else colors.lavenderContainer)
                                .clickable {
                                    limitDigits = preset.amount.toString()
                                    localError = null
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) Color.White else colors.onLavenderContainer
                            )
                        }
                    }
                }

                OutlinedTextField( // Ô nhập hạn mức tùy chỉnh (chỉ lọc giữ tối đa 12 chữ số)
                    value = limitDigits,
                    onValueChange = { raw ->
                        limitDigits = raw.filter { it.isDigit() }.take(12)
                        localError = null
                    },
                    label = { Text("Hạn mức tùy chỉnh (đ) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = SpendlyShapeTokens.CardSmall,
                    colors = budgetTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (parsedLimit > 0L) { // Hiển thị số tiền định dạng VNĐ và cách đọc bằng chữ khi hạn mức > 0
                    Text(
                        text = "${FintechAlgorithm.formatVnd(parsedLimit)} (${FintechAlgorithm.convertNumberToWords(parsedLimit)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.deepLavender
                    )
                }

                Text(
                    text = "Phạm vi danh mục",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textPrimary
                )

                FlowRow( // Chọn "Toàn nhóm" hoặc một trong 9 danh mục SpendlyCategory
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryFilterChip(
                        label = "Toàn nhóm",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        selected = selectedCategory == null,
                        onClick = {
                            selectedCategory = null
                            if (!hasCustomName) {
                                nameText = "Ngân sách tổng tháng"
                            }
                        }
                    )
                    SpendlyCategory.entries.forEach { cat ->
                        CategoryFilterChip(
                            label = cat.label,
                            icon = cat.icon(),
                            selected = selectedCategory == cat,
                            onClick = {
                                selectedCategory = cat
                                if (!hasCustomName) {
                                    nameText = "Ngân sách ${cat.label}"
                                }
                            }
                        )
                    }
                }

                if (!localError.isNullOrBlank()) { // Báo lỗi nhập liệu ngay trong dialog nếu tên rỗng hoặc hạn mức <= 0
                    Text(
                        text = localError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.coralDeep
                    )
                }
            }
        },
        confirmButton = { // Nút lưu ngân sách sau khi kiểm tra tên và hạn mức hợp lệ
            TextButton(
                enabled = !isSaving,
                onClick = {
                    val trimmedName = nameText.trim()
                    when {
                        trimmedName.isBlank() -> localError = "Vui lòng nhập tên ngân sách"
                        parsedLimit <= 0L -> localError = "Hạn mức ngân sách phải lớn hơn 0 đ"
                        else -> onSave(
                            initialBudget?.budgetId?.takeIf { it.isNotBlank() },
                            trimmedName,
                            parsedLimit,
                            selectedCategory
                        )
                    }
                }
            ) {
                Text(
                    text = if (isSaving) "Đang lưu..." else "Lưu ngân sách",
                    color = colors.deepLavender,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = { // Nút hủy đóng dialog
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text("Hủy", color = colors.textMuted)
            }
        }
    )
}

@Composable // Chip chọn phạm vi ngân sách (Toàn nhóm / từng danh mục)
private fun CategoryFilterChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.spendlyColors
    val bg = if (selected) colors.deepLavender else colors.surface
    val fg = if (selected) Color.White else colors.textPrimary
    val border = if (selected) colors.deepLavender else colors.divider

    Row(
        modifier = Modifier
            .clip(SpendlyShapeTokens.Pill)
            .background(bg)
            .border(1.dp, border, SpendlyShapeTokens.Pill)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = fg
        )
    }
}

@Composable // Ánh xạ từng BudgetHealthLevel sang bộ màu nền, màu chữ, màu nhấn, icon và nhãn ngưỡng tương ứng
private fun healthStyleFor(level: BudgetHealthLevel): BudgetHealthStyle {
    val colors = MaterialTheme.spendlyColors
    return when (level) {
        BudgetHealthLevel.NORMAL -> BudgetHealthStyle(
            containerColor = colors.mintContainer,
            contentColor = colors.mintDeep,
            accentColor = colors.mintDeep,
            icon = Icons.Rounded.CheckCircle,
            thresholdLabel = "0–50%"
        )
        BudgetHealthLevel.WATCH -> BudgetHealthStyle(
            containerColor = if (colors.isDark) Color(0xFF184159) else SpendlySkyTint,
            contentColor = if (colors.isDark) colors.sky else Color(0xFF1B577B),
            accentColor = colors.sky,
            icon = Icons.Rounded.Info,
            thresholdLabel = "50–80%"
        )
        BudgetHealthLevel.WARNING -> BudgetHealthStyle(
            containerColor = colors.amberContainer,
            contentColor = colors.amberDeep,
            accentColor = colors.amberDeep,
            icon = Icons.Rounded.WarningAmber,
            thresholdLabel = "80–100%"
        )
        BudgetHealthLevel.EXCEEDED -> BudgetHealthStyle(
            containerColor = colors.coralContainer,
            contentColor = colors.coralDeep,
            accentColor = colors.coralDeep,
            icon = Icons.Rounded.NotificationsActive,
            thresholdLabel = ">100%"
        )
    }
}

private fun healthDescriptionFor(level: BudgetHealthLevel): String = when (level) { // Câu giải thích chi tiết cho từng cấp độ cảnh báo
    BudgetHealthLevel.NORMAL -> "Chi tiêu đang trong vùng an toàn (dưới 50% hạn mức)."
    BudgetHealthLevel.WATCH -> "Đã sử dụng 50–80% ngân sách, cần theo dõi tiến độ chi tiêu."
    BudgetHealthLevel.WARNING -> "Sắp chạm trần ngân sách tháng (80–100%), hãy cân nhắc cắt giảm."
    BudgetHealthLevel.EXCEEDED -> "Chi tiêu đã vượt quá 100% hạn mức ngân sách thiết lập!"
}

private fun SpendlyCategory.icon(): ImageVector = when (this) { // Ánh xạ từng danh mục SpendlyCategory sang icon tương ứng
    SpendlyCategory.FOOD -> Icons.Rounded.Restaurant
    SpendlyCategory.TRANSPORT -> Icons.Rounded.DirectionsCar
    SpendlyCategory.HOUSING -> Icons.Rounded.Home
    SpendlyCategory.SHOPPING -> Icons.Rounded.ShoppingBag
    SpendlyCategory.ENTERTAINMENT -> Icons.Rounded.Celebration
    SpendlyCategory.HEALTH -> Icons.Rounded.MedicalServices
    SpendlyCategory.EDUCATION -> Icons.Rounded.School
    SpendlyCategory.UTILITIES -> Icons.Rounded.Bolt
    SpendlyCategory.OTHER -> Icons.Rounded.Category
}

@Composable // Bộ màu chuẩn cho các ô OutlinedTextField trong dialog ngân sách
private fun budgetTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.spendlyColors.primaryLavender,
    unfocusedBorderColor = MaterialTheme.spendlyColors.divider,
    focusedLabelColor = MaterialTheme.spendlyColors.deepLavender,
    unfocusedLabelColor = MaterialTheme.spendlyColors.textMuted,
    focusedTextColor = MaterialTheme.spendlyColors.textPrimary,
    unfocusedTextColor = MaterialTheme.spendlyColors.textPrimary,
    cursorColor = MaterialTheme.spendlyColors.deepLavender
)

// Xem trước màn hình quản lý ngân sách trong Android Studio
@Preview(name = "BudgetManagementScreen Preview", showBackground = true, widthDp = 412, heightDp = 900)
@Composable
private fun BudgetManagementScreenPreview() {
    val overall = SpendlyBudget(
        budgetId = "b_all",
        groupId = "grp_1",
        name = "Ngân sách tổng tháng 11",
        limitAmount = 10_000_000L,
        category = null
    )
    val food = SpendlyBudget(
        budgetId = "b_food",
        groupId = "grp_1",
        name = "Ngân sách Ăn uống",
        limitAmount = 3_000_000L,
        category = SpendlyCategory.FOOD
    )
    val transport = SpendlyBudget(
        budgetId = "b_trans",
        groupId = "grp_1",
        name = "Ngân sách Di chuyển",
        limitAmount = 1_000_000L,
        category = SpendlyCategory.TRANSPORT
    )
    val sampleState = BudgetUiState(
        groupId = "grp_1",
        groupName = "Quỹ Chi Tiêu Nhóm 08",
        monthlyBudgetLimit = 10_000_000L,
        overallSummary = BudgetStatusSummary(
            budget = overall,
            spentAmount = 6_450_000L,
            remainingAmount = 3_550_000L,
            usagePercent = 64.5f,
            level = BudgetHealthLevel.WATCH
        ),
        budgetSummaries = listOf(
            BudgetStatusSummary(
                budget = overall,
                spentAmount = 6_450_000L,
                remainingAmount = 3_550_000L,
                usagePercent = 64.5f,
                level = BudgetHealthLevel.WATCH
            ),
            BudgetStatusSummary(
                budget = food,
                spentAmount = 2_700_000L,
                remainingAmount = 300_000L,
                usagePercent = 90f,
                level = BudgetHealthLevel.WARNING
            ),
            BudgetStatusSummary(
                budget = transport,
                spentAmount = 1_150_000L,
                remainingAmount = -150_000L,
                usagePercent = 115f,
                level = BudgetHealthLevel.EXCEEDED
            )
        ),
        isLoading = false
    )

    SpendlyTheme {
        BudgetManagementContent(uiState = sampleState)
    }
}