package com.example.nhoms8.feature.transactions // Xác định file nằm trong gói màn hình giao dịch

import android.content.ClipData // Đóng gói dữ liệu text để đưa vào Clipboard của Android
import android.content.ClipboardManager // Dịch vụ hệ thống quản lý bộ nhớ tạm (copy/paste)
import android.content.Context // Ngữ cảnh ứng dụng/màn hình của Android
import android.widget.Toast // Hiển thị thông báo nổi ngắn gọn ở đáy màn hình
import androidx.compose.foundation.background // Tô màu nền cho composable
import androidx.compose.foundation.border // Vẽ đường viền xung quanh composable
import androidx.compose.foundation.clickable // Bắt sự kiện chạm/bấm vào composable
import androidx.compose.foundation.layout.Arrangement // Quy định cách sắp xếp và giãn cách phần tử con
import androidx.compose.foundation.layout.Box // Khung chứa xếp chồng phần tử
import androidx.compose.foundation.layout.Column // Khung chứa xếp phần tử từ trên xuống dưới
import androidx.compose.foundation.layout.ExperimentalLayoutApi // Cho phép dùng FlowRow (tự xuống dòng khi hết hàng ngang)
import androidx.compose.foundation.layout.FlowRow // Xếp phần tử ngang và tự rớt dòng khi đầy
import androidx.compose.foundation.layout.PaddingValues // Quy định khoảng cách đệm bên trong theo 4 hướng
import androidx.compose.foundation.layout.Row // Khung chứa xếp phần tử từ trái sang phải
import androidx.compose.foundation.layout.Spacer // Tạo khoảng trống giãn cách giữa các phần tử
import androidx.compose.foundation.layout.fillMaxSize // Kéo rộng hết cả chiều ngang lẫn chiều dọc
import androidx.compose.foundation.layout.fillMaxWidth // Kéo rộng hết chiều ngang
import androidx.compose.foundation.layout.height // Đặt chiều cao cố định
import androidx.compose.foundation.layout.navigationBarsPadding // Chừa khoảng trống tránh thanh điều hướng hệ thống che
import androidx.compose.foundation.layout.padding // Tạo khoảng cách đệm xung quanh phần tử
import androidx.compose.foundation.layout.size // Đặt kích thước vuông (rộng = cao)
import androidx.compose.foundation.layout.statusBarsPadding // Chừa khoảng trống tránh thanh trạng thái trên cùng che
import androidx.compose.foundation.layout.width // Đặt chiều rộng cố định
import androidx.compose.foundation.rememberScrollState // Nhớ trạng thái cuộn dọc của màn hình
import androidx.compose.foundation.shape.RoundedCornerShape // Bo góc theo bán kính tùy chọn
import androidx.compose.foundation.verticalScroll // Cho phép cuộn dọc khi nội dung dài hơn màn hình
import androidx.compose.material.icons.Icons // Kho biểu tượng mặc định của Material
import androidx.compose.material.icons.automirrored.rounded.OpenInNew // Icon mở liên kết ra ngoài
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong // Icon hóa đơn
import androidx.compose.material.icons.rounded.CalendarToday // Icon lịch ngày
import androidx.compose.material.icons.rounded.Cancel // Icon dấu X hủy/đã hủy
import androidx.compose.material.icons.rounded.CheckCircle // Icon dấu tích trong vòng tròn
import androidx.compose.material.icons.rounded.ContentCopy // Icon sao chép
import androidx.compose.material.icons.rounded.DeleteOutline // Icon thùng rác xóa/hủy
import androidx.compose.material.icons.rounded.Edit // Icon cây bút chỉnh sửa
import androidx.compose.material.icons.rounded.Info // Icon chữ "i" thông tin
import androidx.compose.material.icons.rounded.Person // Icon người dùng
import androidx.compose.material.icons.rounded.PieChart // Icon biểu đồ tròn (chia phần)
import androidx.compose.material.icons.rounded.ZoomIn // Icon kính lúp phóng to
import androidx.compose.material3.AlertDialog // Hộp thoại cảnh báo/xác nhận chuẩn Material 3
import androidx.compose.material3.ButtonDefaults // Các màu/kiểu mặc định của Button Material 3
import androidx.compose.material3.CircularProgressIndicator // Vòng xoay báo đang tải
import androidx.compose.material3.HorizontalDivider // Đường kẻ ngang phân cách
import androidx.compose.material3.Icon // Vẽ biểu tượng
import androidx.compose.material3.MaterialTheme // Truy cập kiểu chữ, bảng màu, shape của app
import androidx.compose.material3.OutlinedButton // Nút có đường viền xung quanh
import androidx.compose.material3.Text // Hiển thị văn bản
import androidx.compose.material3.TextButton // Nút dạng chữ
import androidx.compose.runtime.Composable // Đánh dấu hàm dựng giao diện Compose
import androidx.compose.runtime.LaunchedEffect // Chạy tác dụng phụ khi tham số đổi hoặc khi vào màn hình
import androidx.compose.runtime.getValue // Đọc State qua từ khóa `by`
import androidx.compose.runtime.mutableStateOf // Tạo biến trạng thái thay đổi được trên UI
import androidx.compose.runtime.remember // Giữ giá trị qua các lần vẽ lại giao diện
import androidx.compose.runtime.setValue // Gán giá trị mới cho State qua từ khóa `by`
import androidx.compose.ui.Alignment // Quy định cách căn chỉnh vị trí bên trong khung chứa
import androidx.compose.ui.Modifier // Gắn thuộc tính giao diện và tương tác cho composable
import androidx.compose.ui.draw.clip // Cắt giao diện theo hình dạng (bo góc...)
import androidx.compose.ui.graphics.Color // Đại diện một màu sắc
import androidx.compose.ui.graphics.vector.ImageVector // Kiểu dữ liệu vector icon
import androidx.compose.ui.layout.ContentScale // Cách căn chỉnh/cắt ảnh khi đưa vào khung
import androidx.compose.ui.platform.LocalContext // Lấy Context hiện tại trong Compose
import androidx.compose.ui.platform.LocalUriHandler // Lấy trình mở URI/link bên ngoài trong Compose
import androidx.compose.ui.semantics.Role // Khai báo vai trò ngữ nghĩa (nút bấm...)
import androidx.compose.ui.text.font.FontWeight // Độ đậm nhạt của chữ
import androidx.compose.ui.text.style.TextDecoration // Kiểu trang trí chữ (như gạch ngang LineThrough)
import androidx.compose.ui.text.style.TextOverflow // Xử lý khi chữ quá dài (hiện "...")
import androidx.compose.ui.tooling.preview.Preview // Xem trước giao diện ngay trong Android Studio
import androidx.compose.ui.unit.dp // Đơn vị đo kích thước giao diện
import androidx.lifecycle.compose.collectAsStateWithLifecycle // Lắng nghe Flow/StateFlow theo vòng đời màn hình
import coil3.compose.AsyncImage // Tải và hiển thị ảnh bất đồng bộ bằng Coil 3
import com.example.nhoms8.algorithm.FintechAlgorithm // Các hàm định dạng tiền tệ và đọc số thành chữ
import com.example.nhoms8.core.designsystem.GlassCard // Thẻ kính mờ dùng chung
import com.example.nhoms8.core.designsystem.GradientCard // Thẻ nền chuyển sắc dùng chung
import com.example.nhoms8.core.designsystem.OrganicBackground // Nền trang trí dùng chung
import com.example.nhoms8.core.designsystem.SpendlyButton // Nút bấm chuẩn của app Spendly
import com.example.nhoms8.core.designsystem.SpendlyButtonStyle // Các kiểu nút của SpendlyButton
import com.example.nhoms8.domain.model.ExpenseParticipant // Thông tin phần chia tiền của từng thành viên
import com.example.nhoms8.domain.model.RecordStatus // Trạng thái bản ghi sổ cái (ACTIVE / CANCELLED)
import com.example.nhoms8.domain.model.SpendlyCategory // Danh sách 9 danh mục chi tiêu
import com.example.nhoms8.domain.model.SpendlyExpense // Model chi tiết một khoản chi
import com.example.nhoms8.domain.model.SplitMethod // Phương thức chia tiền (EQUAL, PERCENTAGE...)
import com.example.nhoms8.feature.receipt.ReceiptFullImageDialog // Hộp thoại xem phóng to ảnh hóa đơn
import com.example.nhoms8.ui.theme.SpendlyCoralDeep // Màu đỏ san hô đậm
import com.example.nhoms8.ui.theme.SpendlyShapeTokens // Bộ quy định bo góc dùng chung
import com.example.nhoms8.ui.theme.SpendlyTextStyles // Bộ kiểu chữ tiền tệ đặc thù
import com.example.nhoms8.ui.theme.SpendlyTheme // Theme gốc của app
import com.example.nhoms8.ui.theme.spendlyColors // Bảng màu sáng/tối riêng của Spendly
import dev.chrisbanes.haze.rememberHazeState // Tạo và nhớ HazeState cho hiệu ứng kính mờ
import java.io.File // Làm việc với file trên bộ nhớ máy

/**
 * Màn hình Chi tiết khoản chi hiển thị trạng thái sổ cái (`ACTIVE` / `CANCELLED`),
 * hóa đơn đính kèm, chi tiết phần chia từng thành viên và hỗ trợ Sửa / Hủy mềm khoản chi.
 */
@@Composable // Hàm màn hình chính nối với ViewModel
fun ExpenseDetailScreen(
    viewModel: TransactionViewModel, // ViewModel quản lý chi tiết và hủy khoản chi
    groupId: String, // ID nhóm/quỹ chứa khoản chi
    expenseId: String, // ID khoản chi cần xem chi tiết
    onBackClicked: () -> Unit, // Việc cần làm khi bấm quay lại
    onEditExpenseClicked: (String) -> Unit, // Việc cần làm khi bấm chỉnh sửa (truyền kèm expenseId)
    modifier: Modifier = Modifier,
    currentUserId: String = "", // ID người dùng hiện tại (nếu có)
    currentUserName: String = "" // Tên người dùng hiện tại (nếu có)
) {
    // Theo dõi dữ liệu chi tiết khoản chi theo groupId và expenseId; tự ngắt/nối lại đúng vòng đời màn hình
    val detailState by viewModel.observeExpenseDetail(groupId, expenseId).collectAsStateWithLifecycle()

    // Mỗi khi mở màn hình hoặc đổi groupId / expenseId thì xóa thông báo lỗi chi tiết cũ
    LaunchedEffect(groupId, expenseId) {
        viewModel.clearDetailError()
    }

    // Dựng giao diện chính và nối các nút quay lại, chỉnh sửa, xác nhận hủy khoản chi
    ExpenseDetailContent(
        detailState = detailState,
        onBackClicked = onBackClicked,
        onEditExpenseClicked = { onEditExpenseClicked(expenseId) }, // Gửi expenseId sang màn hình chỉnh sửa
        onConfirmCancelExpense = { // Khi người dùng xác nhận hủy mềm khoản chi:
            val exp = detailState.expense
            val resolvedActorId = currentUserId.ifBlank { exp?.createdBy.orEmpty() } // Dùng currentUserId; nếu trống thì lấy người tạo khoản chi
            val resolvedActorName = currentUserName.ifBlank { exp?.payerName.orEmpty() } // Dùng currentUserName; nếu trống thì lấy tên người trả tiền
            viewModel.cancelExpense( // Gọi ViewModel đánh dấu hủy khoản chi (CANCELLED)
                groupId = groupId,
                expenseId = expenseId,
                actorId = resolvedActorId,
                actorName = resolvedActorName
            )
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class) // Cho phép dùng FlowRow
@Composable // Hàm giao diện chính hiển thị chi tiết khoản chi
fun ExpenseDetailContent(
    detailState: ExpenseDetailUiState, // Trạng thái dữ liệu của màn hình chi tiết
    onBackClicked: () -> Unit, // Hành động khi bấm quay lại
    onEditExpenseClicked: () -> Unit, // Hành động khi bấm chỉnh sửa
    onConfirmCancelExpense: () -> Unit, // Hành động khi xác nhận hủy khoản chi
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.spendlyColors // Lấy bảng màu sáng/tối hiện tại
    val hazeState = rememberHazeState() // Tạo state làm mờ nền cho hiệu ứng kính mờ
    val context = LocalContext.current // Lấy Context hiện tại (dùng cho copy clipboard và hiện Toast)
    val uriHandler = LocalUriHandler.current // Lấy trình mở link bên ngoài
    var showCancelDialog by remember { mutableStateOf(false) } // Điều khiển bật/tắt hộp thoại hỏi lại trước khi hủy khoản chi
    var showFullReceiptImage by remember { mutableStateOf(false) } // Điều khiển bật/tắt hộp thoại xem phóng to ảnh hóa đơn

    val expense = detailState.expense // Lấy thông tin khoản chi (có thể null nếu chưa tải xong hoặc không tồn tại)
    val isActive = expense?.status == RecordStatus.ACTIVE // Kiểm tra khoản chi có còn hiệu lực (ACTIVE) hay đã bị hủy (CANCELLED)
    // Kiểm tra xem receiptUrl có phải là đường dẫn file ảnh có thật trên máy hay không
    val localReceiptPath = remember(expense?.receiptUrl) {
        val raw = expense?.receiptUrl?.trim().orEmpty()
        if (raw.isEmpty() ||
            raw.startsWith("http://", ignoreCase = true) ||
            raw.startsWith("https://", ignoreCase = true)
        ) {
            null
        } else {
            val path = raw.removePrefix("file://")
            path.takeIf { File(it).exists() }
        }
    }

    Box(modifier = modifier.fillMaxSize()) { // Khung gốc phủ kín màn hình
        OrganicBackground( // Vẽ nền trang trí phía sau
            modifier = Modifier.fillMaxSize(),
            hazeState = hazeState
        )

        Column( // Xếp thanh tiêu đề ở trên và phần nội dung bên dưới
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding() // Không để thanh trạng thái trên cùng đè vào giao diện
                .navigationBarsPadding() // Không để thanh điều hướng ở đáy che mất nút
                .padding(horizontal = 16.dp) // Cách lề trái/phải 16dp
        ) {
            Spacer(modifier = Modifier.height(10.dp)) // Khoảng cách từ mép trên xuống thanh tiêu đề

            TransactionTopBar( // Thanh tiêu đề trên cùng kèm nút quay lại
                title = "Chi tiết khoản chi",
                subtitle = expense?.category?.label ?: "Sổ cái giao dịch", // Hiện tên danh mục; nếu chưa có thì hiện "Sổ cái giao dịch"
                onBackClicked = onBackClicked,
                hazeState = hazeState
            )

            Spacer(modifier = Modifier.height(14.dp)) // Khoảng cách giữa thanh tiêu đề và nội dung chính

            when { // Chia màn hình thành 3 trường hợp hiển thị
                // TRƯỜNG HỢP 1: Đang tải dữ liệu khoản chi
                detailState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colors.primaryLavender) // Vòng xoay báo đang tải
                    }
                }

                // TRƯỜNG HỢP 2: Không tìm thấy khoản chi
                expense == null -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            hazeState = hazeState,
                            contentPadding = PaddingValues(24.dp)
                        ) {
                            Text(
                                text = "Không tìm thấy khoản chi",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = detailState.errorMessage
                                    ?: "Khoản chi này không tồn tại hoặc đã bị xóa khỏi nhóm.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            SpendlyButton(
                                text = "Quay lại",
                                onClick = onBackClicked,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // TRƯỜNG HỢP 3: Đã có khoản chi -> hiển thị đầy đủ thông tin, hóa đơn, phần chia và nút thao tác
                else -> {
                    Column( // Phần nội dung cuộn dọc
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 1. Thẻ nổi bật trên cùng: trạng thái, danh mục, tên khoản chi, số tiền và chữ đọc số
                        GradientCard(
                            modifier = Modifier.fillMaxWidth(),
                            gradientColors = if (isActive) {
                                listOf(colors.primaryLavender, colors.indigo, colors.sky) // Màu tím-xanh tươi khi còn hiệu lực
                            } else {
                                listOf(Color(0xFF6E657E), Color(0xFF534C63), Color(0xFF423D50)) // Màu xám trầm khi đã hủy
                            },
                            contentPadding = PaddingValues(20.dp)
                        ) {
                            Row( // Hàng trên: nhãn trạng thái bên trái, nhãn danh mục bên phải
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ExpenseStatusBadge(status = expense.status) // Hiện "Đang hiệu lực" hoặc "Đã hủy / CANCELLED"

                                Row( // Nhãn danh mục kèm icon
                                    modifier = Modifier
                                        .clip(SpendlyShapeTokens.Pill)
                                        .background(Color.White.copy(alpha = 0.20f))
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = expense.category.icon(),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = expense.category.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text( // Tên khoản chi
                                text = expense.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text( // Số tiền định dạng VND; gạch ngang nếu khoản chi đã bị hủy
                                text = FintechAlgorithm.formatVnd(expense.amount),
                                style = SpendlyTextStyles.moneyHero.copy(
                                    textDecoration = if (isActive) TextDecoration.None else TextDecoration.LineThrough
                                ),
                                color = Color.White
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text( // Số tiền đọc bằng chữ tiếng Việt
                                text = FintechAlgorithm.convertNumberToWords(expense.amount),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.86f)
                            )
                        }

                        if (!isActive) { // Nếu khoản chi đã hủy (CANCELLED) thì hiện banner giải thích lưu lịch sử sổ cái nhưng không tính nợ
                            StatusFeedbackBanner(
                                message = "Khoản chi đã bị hủy (CANCELLED) theo quy tắc sổ cái. Bản ghi vẫn được lưu lịch sử nhưng không còn tính vào số dư nợ.",
                                isValid = false
                            )
                        }

                        // 2. Thẻ thông tin chi tiết: Người trả tiền, Ngày chi, Phương thức chia, Ghi chú
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            hazeState = hazeState,
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Text(
                                text = "Thông tin khoản chi",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(12.dp))

                            DetailMetadataRow( // Hiển thị người trả tiền
                                icon = Icons.Rounded.Person,
                                label = "Người trả tiền",
                                value = expense.payerName.ifBlank { expense.payerId }
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                thickness = 0.8.dp,
                                color = colors.divider
                            )
                            DetailMetadataRow( // Hiển thị ngày chi theo định dạng tiếng Việt
                                icon = Icons.Rounded.CalendarToday,
                                label = "Ngày chi",
                                value = formatDateVietnamese(expense.expenseDateMillis)
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                thickness = 0.8.dp,
                                color = colors.divider
                            )
                            DetailMetadataRow( // Hiển thị phương thức chia tiền
                                icon = Icons.Rounded.PieChart,
                                label = "Phương thức chia",
                                value = expense.splitType.label
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 10.dp),
                                thickness = 0.8.dp,
                                color = colors.divider
                            )
                            DetailMetadataRow( // Hiển thị ghi chú hoặc báo không có ghi chú
                                icon = Icons.Rounded.Info,
                                label = "Ghi chú",
                                value = expense.description.ifBlank { "Không có ghi chú" },
                                isMutedValue = expense.description.isBlank()
                            )
                        }

                        // 3. Thẻ hóa đơn đính kèm (chỉ hiện nếu có receiptUrl)
                        if (expense.receiptUrl.isNotBlank()) {
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                hazeState = hazeState,
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Row( // Phần đầu thẻ hóa đơn: icon + tiêu đề + đường dẫn/mô tả
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(SpendlyShapeTokens.CardSmall)
                                            .background(colors.lavenderContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                            contentDescription = null,
                                            tint = colors.onLavenderContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Hóa đơn đính kèm",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = if (localReceiptPath != null) {
                                                "Ảnh chụp hóa đơn lưu trong ứng dụng"
                                            } else {
                                                expense.receiptUrl
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (localReceiptPath != null) colors.textMuted else colors.deepLavender,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                if (localReceiptPath != null) { // Nếu là ảnh lưu cục bộ trên máy: hiện ảnh + nút xem toàn màn hình
                                    AsyncImage(
                                        model = File(localReceiptPath),
                                        contentDescription = "Ảnh hóa đơn đính kèm",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(1.dp, colors.divider, RoundedCornerShape(14.dp))
                                            .clickable { showFullReceiptImage = true } // Bấm vào ảnh để mở hộp thoại phóng to
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ReceiptActionPill(
                                            icon = Icons.Rounded.ZoomIn,
                                            label = "Xem toàn màn hình",
                                            onClick = { showFullReceiptImage = true }
                                        )
                                    }
                                } else { // Nếu là link hóa đơn: hiện nút sao chép link và mở liên kết
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ReceiptActionPill(
                                            icon = Icons.Rounded.ContentCopy,
                                            label = "Sao chép link",
                                            onClick = {
                                                copyToClipboard(context, expense.receiptUrl) // Copy link vào clipboard
                                                Toast.makeText(
                                                    context,
                                                    "Đã sao chép link hóa đơn",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        )
                                        ReceiptActionPill(
                                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                                            label = "Mở liên kết",
                                            onClick = {
                                                runCatching { // Mở link an toàn, tránh crash nếu link lỗi hoặc không mở được
                                                    uriHandler.openUri(expense.receiptUrl)
                                                }.onFailure {
                                                    Toast.makeText(
                                                        context,
                                                        "Không thể mở đường dẫn hóa đơn này",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // 4. Thẻ bảng phân bổ phần chia cho từng thành viên
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            hazeState = hazeState,
                            contentPadding = PaddingValues(18.dp)
                        ) {
                            Row( // Hàng tiêu đề: số người tham gia chia bên trái, tổng tiền chia bên phải
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Chi tiết phần chia (${detailState.participants.size} người)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = FintechAlgorithm.formatVnd(detailState.participants.sumOf { it.shareAmount }), // Cộng tổng tiền chia của các thành viên
                                    style = SpendlyTextStyles.moneySmall,
                                    color = colors.deepLavender
                                )
                            }

                            // Nếu người trả tiền không có trong danh sách chia thì ghi rõ họ trả hộ toàn bộ hóa đơn
                            val payerParticipates = detailState.participants.any { it.userId == expense.payerId }
                            if (!payerParticipates && expense.payerName.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(SpendlyShapeTokens.CardSmall)
                                        .background(colors.lavenderContainer.copy(alpha = 0.65f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "${expense.payerName} trả hộ toàn bộ hóa đơn và không tham gia chia phần.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onLavenderContainer
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (detailState.participants.isEmpty()) { // Nếu chưa có dữ liệu chia thành viên
                                Text(
                                    text = "Chưa có dữ liệu phân bổ thành viên.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            } else { // Hiển thị từng người tham gia chia tiền
                                detailState.participants.forEachIndexed { index, participant ->
                                    val isPayer = participant.userId == expense.payerId // Kiểm tra người này có phải người trả tiền không
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row( // Bên trái: vòng tròn chữ viết tắt + tên + nhãn "Người thanh toán" (nếu có)
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            MemberInitialsCircle(
                                                displayName = participant.displayName,
                                                highlighted = isPayer,
                                                size = 36.dp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = participant.displayName.ifBlank { participant.userId },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = colors.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (isPayer) {
                                                    Text(
                                                        text = "Người thanh toán",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.deepLavender
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        Column(horizontalAlignment = Alignment.End) { // Bên phải: số tiền phải chia và tỷ lệ %
                                            Text(
                                                text = FintechAlgorithm.formatVnd(participant.shareAmount),
                                                style = SpendlyTextStyles.moneyMedium,
                                                color = colors.textPrimary
                                            )
                                            Text(
                                                text = formatPercentageLabel(participant.percentage),
                                                style = SpendlyTextStyles.moneyCaption,
                                                color = colors.textMuted
                                            )
                                        }
                                    }

                                    if (index < detailState.participants.lastIndex) { // Vẽ đường kẻ ngăn giữa các thành viên (trừ người cuối)
                                        HorizontalDivider(
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            thickness = 0.8.dp,
                                            color = colors.divider
                                        )
                                    }
                                }
                            }
                        }

                        if (!detailState.errorMessage.isNullOrBlank()) { // Nếu có thông báo lỗi từ detailState thì hiện banner đỏ
                            StatusFeedbackBanner(
                                message = detailState.errorMessage,
                                isValid = false
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    // 5. Cụm nút Hủy khoản chi & Chỉnh sửa — CHỈ hiển thị khi khoản chi còn hiệu lực (ACTIVE)
                    if (isActive) {
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton( // Nút Hủy khoản chi (hủy mềm)
                                onClick = { showCancelDialog = true }, // Mở hộp thoại xác nhận trước khi hủy
                                enabled = !detailState.isCancelling, // Khóa nút khi đang xử lý hủy
                                shape = SpendlyShapeTokens.Pill,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = colors.coralDeep,
                                    containerColor = colors.coralContainer.copy(alpha = 0.45f)
                                ),
                                border = androidx.compose.foundation.BorderStroke(
                                    width = 1.2.dp,
                                    color = colors.coralDeep.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Hủy khoản chi",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }

                            SpendlyButton( // Nút Chỉnh sửa khoản chi
                                text = "Chỉnh sửa",
                                onClick = onEditExpenseClicked, // Mở màn hình chỉnh sửa khoản chi
                                modifier = Modifier.weight(1f),
                                style = SpendlyButtonStyle.PRIMARY,
                                enabled = !detailState.isCancelling, // Khóa nút khi đang xử lý hủy
                                leadingIcon = Icons.Rounded.Edit
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                    } else { // Nếu khoản chi đã hủy (CANCELLED) thì ẩn cụm nút Sửa/Hủy
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }
            }
        }
    }

    if (showCancelDialog && expense != null) { // Hộp thoại hỏi xác nhận trước khi hủy khoản chi
        AlertDialog(
            onDismissRequest = {
                if (!detailState.isCancelling) showCancelDialog = false // Chỉ cho đóng hộp thoại khi không đang hủy
            },
            containerColor = colors.surfaceElevated,
            title = {
                Text(
                    text = "Xác nhận hủy khoản chi?",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
            },
            text = {
                Text(
                    text = "Khoản chi \"${expense.title}\" (${FintechAlgorithm.formatVnd(expense.amount)}) sẽ được đánh dấu Đã hủy (CANCELLED) theo nguyên tắc sổ cái và số dư công nợ nhóm sẽ được tính lại tự động.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
            },
            confirmButton = { // Nút đồng ý hủy khoản chi
                TextButton(
                    enabled = !detailState.isCancelling,
                    onClick = {
                        showCancelDialog = false // Đóng hộp thoại xác nhận
                        onConfirmCancelExpense() // Gọi hàm thực hiện hủy khoản chi
                    }
                ) {
                    Text(
                        text = if (detailState.isCancelling) "Đang hủy..." else "Xác nhận hủy",
                        color = SpendlyCoralDeep,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = { // Nút giữ lại, không hủy khoản chi
                TextButton(
                    enabled = !detailState.isCancelling,
                    onClick = { showCancelDialog = false }
                ) {
                    Text("Giữ lại", color = colors.textMuted)
                }
            }
        )
    }

    if (showFullReceiptImage && localReceiptPath != null) { // Hộp thoại xem phóng to ảnh hóa đơn
        ReceiptFullImageDialog(
            imagePath = localReceiptPath,
            onDismiss = { showFullReceiptImage = false }
        )
    }
}

@Composable // Nhãn hiển thị trạng thái khoản chi: Đang hiệu lực hoặc Đã hủy / CANCELLED
private fun ExpenseStatusBadge(status: RecordStatus) {
    val colors = MaterialTheme.spendlyColors
    val isActive = status == RecordStatus.ACTIVE
    val bg = if (isActive) colors.mintContainer else colors.coralContainer
    val fg = if (isActive) colors.mintDeep else colors.coralDeep
    val icon = if (isActive) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel
    val label = if (isActive) "Đang hiệu lực" else "Đã hủy / CANCELLED"

    Row(
        modifier = Modifier
            .clip(SpendlyShapeTokens.Pill)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp),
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
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg
        )
    }
}

@Composable // Một hàng hiển thị thông tin chi tiết gồm icon, nhãn và giá trị
private fun DetailMetadataRow(
    icon: ImageVector,
    label: String,
    value: String,
    isMutedValue: Boolean = false
) {
    val colors = MaterialTheme.spendlyColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(SpendlyShapeTokens.CardSmall)
                .background(colors.lavenderContainer.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.deepLavender,
                modifier = Modifier.size(17.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = if (isMutedValue) colors.textMuted else colors.textPrimary
            )
        }
    }
}

@Composable // Nút bấm nhỏ dạng viên thuốc cho các thao tác với hóa đơn (xem lớn, sao chép link, mở link)
private fun ReceiptActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.spendlyColors
    Row(
        modifier = Modifier
            .clip(SpendlyShapeTokens.Pill)
            .background(colors.lavenderContainer.copy(alpha = 0.75f))
            .border(1.dp, colors.primaryLavender.copy(alpha = 0.35f), SpendlyShapeTokens.Pill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.onLavenderContainer,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.onLavenderContainer
        )
    }
}

// Sao chép chuỗi văn bản vào bộ nhớ tạm (Clipboard) của máy
private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Receipt URL", text))
}

@Preview(name = "ExpenseDetailScreen Active Preview", showBackground = true, widthDp = 412, heightDp = 880) // Xem trước màn hình khi khoản chi đang hiệu lực
@Composable
private fun ExpenseDetailActivePreview() {
    val expense = SpendlyExpense(
        expenseId = "exp_1",
        groupId = "grp_1",
        title = "Lẩu Thái liên hoan đồ án",
        amount = 850_000L,
        category = SpendlyCategory.FOOD,
        payerId = "u1",
        payerName = "Lê Văn Hùng",
        createdBy = "u1",
        splitType = SplitMethod.PERCENTAGE,
        description = "Bao gồm nước ngọt và tráng miệng",
        receiptUrl = "https://spendly.vn/receipts/bill_850k.jpg",
        expenseDateMillis = 1_700_000_000_000L,
        status = RecordStatus.ACTIVE
    )
    val participants = listOf(
        ExpenseParticipant("u1", "Lê Văn Hùng", 340_000L, 40.0),
        ExpenseParticipant("u2", "Lý Việt Linh", 255_000L, 30.0),
        ExpenseParticipant("u3", "Nguyễn Phan Tấn Đạt", 255_000L, 30.0)
    )
    SpendlyTheme {
        ExpenseDetailContent(
            detailState = ExpenseDetailUiState(
                isLoading = false,
                expense = expense,
                participants = participants
            ),
            onBackClicked = {},
            onEditExpenseClicked = {},
            onConfirmCancelExpense = {}
        )
    }
}

@Preview(name = "ExpenseDetailScreen Cancelled Preview", showBackground = true, widthDp = 412, heightDp = 840) // Xem trước màn hình khi khoản chi đã bị hủy
@Composable
private fun ExpenseDetailCancelledPreview() {
    val expense = SpendlyExpense(
        expenseId = "exp_2",
        groupId = "grp_1",
        title = "Vé xem phim cuối tuần",
        amount = 600_000L,
        category = SpendlyCategory.ENTERTAINMENT,
        payerId = "u1",
        payerName = "Lê Văn Hùng",
        createdBy = "u1",
        splitType = SplitMethod.EQUAL,
        expenseDateMillis = 1_700_000_000_000L,
        status = RecordStatus.CANCELLED
    )
    val participants = listOf(
        ExpenseParticipant("u2", "Lý Việt Linh", 300_000L, 50.0),
        ExpenseParticipant("u3", "Nguyễn Phan Tấn Đạt", 300_000L, 50.0)
    )
    SpendlyTheme {
        ExpenseDetailContent(
            detailState = ExpenseDetailUiState(
                isLoading = false,
                expense = expense,
                participants = participants
            ),
            onBackClicked = {},
            onEditExpenseClicked = {},
            onConfirmCancelExpense = {}
        )
    }
}
