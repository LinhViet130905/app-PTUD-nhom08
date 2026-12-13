package com.example.nhoms8.feature.transactions // File này nằm trong nhóm màn hình xử lý giao dịch

import androidx.compose.foundation.background // Tô màu nền cho giao diện
import androidx.compose.foundation.border // Vẽ đường viền cho giao diện
import androidx.compose.foundation.clickable // Bắt sự kiện chạm vào giao diện
import androidx.compose.foundation.layout.Arrangement // Quy định cách sắp xếp và giãn cách phần tử con
import androidx.compose.foundation.layout.Box // Khung chứa xếp chồng các phần tử
import androidx.compose.foundation.layout.Column // Khung chứa xếp các phần tử từ trên xuống dưới
import androidx.compose.foundation.layout.ExperimentalLayoutApi // Cho phép dùng FlowRow (tự xuống hàng khi hết chỗ ngang)
import androidx.compose.foundation.layout.FlowRow // Xếp phần tử theo hàng ngang và tự rớt dòng khi đầy
import androidx.compose.foundation.layout.PaddingValues // Quy định khoảng cách đệm bên trong theo 4 hướng
import androidx.compose.foundation.layout.Row // Khung chứa xếp các phần tử từ trái sang phải
import androidx.compose.foundation.layout.Spacer // Tạo khoảng trống giãn cách giữa các phần tử
import androidx.compose.foundation.layout.fillMaxSize // Kéo rộng hết cả chiều ngang lẫn chiều dọc
import androidx.compose.foundation.layout.fillMaxWidth // Kéo rộng hết chiều ngang
import androidx.compose.foundation.layout.height // Đặt chiều cao cố định
import androidx.compose.foundation.layout.imePadding // Tự đẩy giao diện lên khi bàn phím ảo bật lên
import androidx.compose.foundation.layout.navigationBarsPadding // Tránh bị thanh điều hướng hệ thống ở đáy che
import androidx.compose.foundation.layout.padding // Tạo khoảng cách đệm xung quanh phần tử
import androidx.compose.foundation.layout.size // Đặt kích thước vuông (rộng bằng cao)
import androidx.compose.foundation.layout.statusBarsPadding // Tránh bị thanh trạng thái trên cùng che
import androidx.compose.foundation.layout.width // Đặt chiều rộng cố định
import androidx.compose.foundation.rememberScrollState // Lưu trạng thái cuộn dọc cho màn hình
import androidx.compose.foundation.shape.CircleShape // Bo tròn thành hình tròn
import androidx.compose.foundation.shape.RoundedCornerShape // Bo góc theo bán kính tùy chọn
import androidx.compose.foundation.text.BasicTextField // Ô nhập liệu cơ bản, dễ tùy biến giao diện hơn OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions // Cấu hình loại bàn phím (như bàn phím số)
import androidx.compose.foundation.verticalScroll // Cho phép cuộn dọc nội dung khi dài quá màn hình
import androidx.compose.material.icons.Icons // Kho biểu tượng mặc định của Material
import androidx.compose.material.icons.automirrored.rounded.ArrowBack // Biểu tượng mũi tên quay lại
import androidx.compose.material.icons.automirrored.rounded.ArrowForward // Biểu tượng mũi tên đi tiếp
import androidx.compose.material.icons.automirrored.rounded.Notes // Biểu tượng ghi chú
import androidx.compose.material.icons.rounded.Bolt // Biểu tượng tia sét (dùng cho danh mục tiện ích)
import androidx.compose.material.icons.rounded.CalendarToday // Biểu tượng lịch ngày
import androidx.compose.material.icons.rounded.CameraAlt // Biểu tượng máy ảnh
import androidx.compose.material.icons.rounded.Category // Biểu tượng danh mục
import androidx.compose.material.icons.rounded.Celebration // Biểu tượng giải trí/lễ hội
import androidx.compose.material.icons.rounded.Check // Biểu tượng dấu tích chọn
import androidx.compose.material.icons.rounded.CheckCircle // Biểu tượng dấu tích trong vòng tròn
import androidx.compose.material.icons.rounded.DeleteOutline // Biểu tượng thùng rác xóa
import androidx.compose.material.icons.rounded.DirectionsCar // Biểu tượng xe cộ (di chuyển)
import androidx.compose.material.icons.rounded.DocumentScanner // Biểu tượng quét hóa đơn/tài liệu
import androidx.compose.material.icons.rounded.ErrorOutline // Biểu tượng dấu chấm than báo lỗi
import androidx.compose.material.icons.rounded.Home // Biểu tượng ngôi nhà (nhà ở)
import androidx.compose.material.icons.rounded.Link // Biểu tượng đường dẫn liên kết
import androidx.compose.material.icons.rounded.MedicalServices // Biểu tượng y tế/sức khỏe
import androidx.compose.material.icons.rounded.Restaurant // Biểu tượng nhà hàng/ăn uống
import androidx.compose.material.icons.rounded.School // Biểu tượng giáo dục/học tập
import androidx.compose.material.icons.rounded.ShoppingBag // Biểu tượng túi mua sắm
import androidx.compose.material.icons.rounded.ZoomIn // Biểu tượng kính lúp phóng to
import androidx.compose.material3.CircularProgressIndicator // Vòng xoay báo đang tải dữ liệu
import androidx.compose.material3.DatePicker // Lịch chọn ngày của Material 3
import androidx.compose.material3.DatePickerDialog // Hộp thoại chứa lịch chọn ngày
import androidx.compose.material3.ExperimentalMaterial3Api // Cho phép dùng các API Material 3 mới
import androidx.compose.material3.Icon // Vẽ biểu tượng
import androidx.compose.material3.MaterialTheme // Truy cập kiểu chữ, bảng màu, shape chung của app
import androidx.compose.material3.OutlinedTextField // Ô nhập liệu có đường viền xung quanh
import androidx.compose.material3.OutlinedTextFieldDefaults // Các giá trị màu/style mặc định cho OutlinedTextField
import androidx.compose.material3.Text // Hiển thị chữ lên màn hình
import androidx.compose.material3.TextButton // Nút bấm dạng chữ
import androidx.compose.material3.TextFieldColors // Kiểu dữ liệu cấu hình màu cho ô nhập liệu
import androidx.compose.material3.rememberDatePickerState // Lưu trạng thái ngày đang chọn trên DatePicker
import androidx.compose.runtime.Composable // Đánh dấu hàm dựng giao diện Compose
import androidx.compose.runtime.getValue // Cho phép đọc giá trị State qua từ khóa `by`
import androidx.compose.runtime.mutableStateOf // Tạo biến trạng thái thay đổi được trên UI
import androidx.compose.runtime.remember // Giữ giá trị qua các lần vẽ lại giao diện
import androidx.compose.runtime.setValue // Cho phép gán giá trị mới cho biến State qua từ khóa `by`
import androidx.compose.ui.Alignment // Quy định cách căn chỉnh vị trí bên trong khung chứa
import androidx.compose.ui.Modifier // Gắn các thuộc tính giao diện và tương tác cho composable
import androidx.compose.ui.draw.clip // Cắt giao diện theo hình dạng (bo góc, hình tròn)
import androidx.compose.ui.focus.FocusRequester // Dùng để yêu cầu trỏ chuột/con trỏ nhập liệu vào một ô cụ thể
import androidx.compose.ui.focus.focusRequester // Gắn FocusRequester vào composable
import androidx.compose.ui.graphics.Brush // Tạo màu chuyển sắc (gradient)
import androidx.compose.ui.graphics.Color // Đại diện một màu sắc
import androidx.compose.ui.graphics.SolidColor // Brush một màu đơn sắc (dùng cho con trỏ nhập liệu)
import androidx.compose.ui.graphics.vector.ImageVector // Kiểu dữ liệu biểu tượng vector
import androidx.compose.ui.layout.ContentScale // Cách căn chỉnh/cắt ảnh khi đưa vào khung chứa
import androidx.compose.ui.semantics.Role // Khai báo vai trò phần tử (nút bấm, radio button...)
import androidx.compose.ui.text.AnnotatedString // Chuỗi văn bản có thể gắn định dạng/kiểu
import androidx.compose.ui.text.font.FontWeight // Độ đậm nhạt của chữ
import androidx.compose.ui.text.input.KeyboardType // Loại bàn phím (số, chữ...)
import androidx.compose.ui.text.input.OffsetMapping // Quy đổi vị trí con trỏ giữa chuỗi gốc và chuỗi đã định dạng
import androidx.compose.ui.text.input.TransformedText // Kết quả sau khi biến đổi hiển thị text và mapping con trỏ
import androidx.compose.ui.text.input.VisualTransformation // Biến đổi cách hiển thị text (ví dụ thêm dấu chấm ngăn cách nghìn)
import androidx.compose.ui.text.style.TextAlign // Căn lề chữ (giữa, trái, phải)
import androidx.compose.ui.text.style.TextOverflow // Xử lý khi chữ dài quá khung (hiện "...")
import androidx.compose.ui.tooling.preview.Preview // Xem trước giao diện ngay trong Android Studio
import androidx.compose.ui.unit.Dp // Kiểu dữ liệu kích thước dp
import androidx.compose.ui.unit.dp // Đơn vị đo kích thước giao diện
import androidx.lifecycle.compose.collectAsStateWithLifecycle // Lắng nghe StateFlow từ ViewModel theo vòng đời màn hình
import coil3.compose.AsyncImage // Tải và hiển thị ảnh bất đồng bộ (từ file, URL...) bằng thư viện Coil 3
import com.example.nhoms8.algorithm.FintechAlgorithm // Các hàm tiện ích tài chính (đọc số thành chữ, định dạng tiền/ngày)
import com.example.nhoms8.core.designsystem.GlassCard // Thẻ kính mờ dùng chung
import com.example.nhoms8.core.designsystem.GradientCard // Thẻ nền chuyển sắc dùng chung
import com.example.nhoms8.core.designsystem.OrganicBackground // Nền trang trí dùng chung
import com.example.nhoms8.core.designsystem.SpendlyButton // Nút bấm chuẩn của app Spendly
import com.example.nhoms8.core.designsystem.spendlyGlassSurface // Modifier tạo bề mặt kính mờ
import com.example.nhoms8.domain.model.GroupRole // Vai trò thành viên trong nhóm (OWNER, ADMIN, MEMBER)
import com.example.nhoms8.domain.model.SpendlyCategory // Danh sách 9 danh mục chi tiêu của app
import com.example.nhoms8.domain.model.SpendlyGroupMember // Model thông tin một thành viên trong quỹ/nhóm
import com.example.nhoms8.feature.receipt.ReceiptFullImageDialog // Hộp thoại xem phóng to ảnh hóa đơn
import com.example.nhoms8.ui.theme.SpendlyIndigo // Màu tím chàm của theme
import com.example.nhoms8.ui.theme.SpendlyLavender // Màu oải hương của theme
import com.example.nhoms8.ui.theme.SpendlyShapeTokens // Bộ kiểu bo góc dùng chung
import com.example.nhoms8.ui.theme.SpendlySky // Màu xanh da trời của theme
import com.example.nhoms8.ui.theme.SpendlyTextStyles // Bộ kiểu chữ đặc thù (như tiền tệ lớn)
import com.example.nhoms8.ui.theme.SpendlyTheme // Theme gốc của app
import com.example.nhoms8.ui.theme.spendlyColors // Lấy bảng màu sáng/tối riêng của Spendly
import dev.chrisbanes.haze.HazeState // State hiệu ứng làm mờ nền
import dev.chrisbanes.haze.rememberHazeState // Tạo và nhớ HazeState
import java.io.File // Làm việc với đường dẫn file trên bộ nhớ thiết bị
import java.math.BigDecimal // Số thập phân độ chính xác cao
import java.math.RoundingMode // Quy tắc làm tròn số (như HALF_UP)
import java.text.SimpleDateFormat // Định dạng ngày tháng theo mẫu
import java.util.Calendar // Tính toán ngày/tháng/năm/giờ
import java.util.Date // Đối tượng ngày giờ
import java.util.Locale // Quy chuẩn ngôn ngữ/vùng miền (như vi-VN)
import java.util.TimeZone // Múi giờ (như UTC)

/**
 * Màn hình tạo mới hoặc chỉnh sửa khoản chi trước khi sang bước chia tiền (SplitBillV2).
 */
@Composable // Hàm màn hình chính nhận ViewModel
fun AddEditExpenseScreen(
    viewModel: TransactionViewModel, // ViewModel quản lý dữ liệu nháp khoản chi
    onContinueToSplit: () -> Unit, // Chuyển sang màn hình chia tiền khi bấm tiếp tục
    onBackClicked: () -> Unit, // Quay lại màn hình trước
    modifier: Modifier = Modifier,
    onScanReceiptClicked: (() -> Unit)? = null // Mở màn hình quét hóa đơn AI (tùy chọn)
) {
    // Lấy trạng thái bản nháp khoản chi từ ViewModel và tự động cập nhật khi có thay đổi
    val draft by viewModel.draftState.collectAsStateWithLifecycle()

    // Gọi composable giao diện chính và nối các thay đổi lên viewModel.updateDraft(...)
    AddEditExpenseContent(
        draft = draft,
        onUpdateDraft = { title, amount, category, payerId, payerName, description, receiptUrl, dateMillis ->
            viewModel.updateDraft(
                title = title,
                amount = amount,
                category = category,
                payerId = payerId,
                payerName = payerName,
                description = description,
                receiptUrl = receiptUrl,
                expenseDateMillis = dateMillis
            )
        },
        onContinueToSplit = onContinueToSplit,
        onBackClicked = onBackClicked,
        modifier = modifier,
        onScanReceiptClicked = onScanReceiptClicked
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class) // Cho phép dùng FlowRow và DatePicker/DatePickerDialog
@Composable // Hàm giao diện chính của màn hình tạo/sửa khoản chi
fun AddEditExpenseContent(
    draft: ExpenseDraftUiState, // Toàn bộ dữ liệu hiện tại của khoản chi đang tạo/sửa
    onUpdateDraft: ( // Hàm báo lên trên mỗi khi người dùng sửa một trường nào đó (trường nào giữ nguyên thì truyền null)
        title: String?,
        amount: Long?,
        category: SpendlyCategory?,
        payerId: String?,
        payerName: String?,
        description: String?,
        receiptUrl: String?,
        expenseDateMillis: Long?
    ) -> Unit,
    onContinueToSplit: () -> Unit, // Hành động khi bấm "Tiếp tục chia tiền"
    onBackClicked: () -> Unit, // Hành động khi bấm nút quay lại
    modifier: Modifier = Modifier,
    onScanReceiptClicked: (() -> Unit)? = null // Hành động khi bấm "Quét hóa đơn bằng AI"
) {
    val colors = MaterialTheme.spendlyColors // Lấy bảng màu sáng/tối hiện tại
    val hazeState = rememberHazeState() // Tạo state làm mờ nền cho các thành phần kính mờ
    var localValidationMessage by remember { mutableStateOf<String?>(null) } // Lưu câu báo lỗi kiểm tra dữ liệu ngay tại màn hình này
    var showDatePicker by remember { mutableStateOf(false) } // Điều khiển bật/tắt hộp thoại chọn ngày
    var showFullReceiptImage by remember { mutableStateOf(false) } // Điều khiển bật/tắt hộp thoại xem phóng to ảnh hóa đơn
    // Tìm đường dẫn file ảnh hóa đơn có thật trên máy (nếu draft.receiptUrl trỏ tới file nội bộ)
    val localReceiptPath = remember(draft.receiptUrl) { resolveExistingLocalReceiptPath(draft.receiptUrl) }

    val nowMillis = remember { System.currentTimeMillis() } // Lưu mốc thời gian hiện tại (ms)
    val yesterdayMillis = remember(nowMillis) { nowMillis - 86_400_000L } // Lưu mốc thời gian 24h trước (hôm qua)
    val isTodaySelected = isSameCalendarDay(draft.expenseDateMillis, nowMillis) // Kiểm tra ngày đang chọn có phải hôm nay không
    val isYesterdaySelected = !isTodaySelected && isSameCalendarDay(draft.expenseDateMillis, yesterdayMillis) // Kiểm tra có phải hôm qua không

    Box(modifier = modifier.fillMaxSize()) { // Khung gốc phủ kín màn hình
        OrganicBackground( // Vẽ nền trang trí phía sau
            modifier = Modifier.fillMaxSize(),
            hazeState = hazeState
        )

        Column( // Xếp thanh tiêu đề ở trên, phần nội dung cuộn ở giữa và nút tiếp tục ở dưới cùng
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding() // Không để thanh trạng thái hệ thống đè lên đầu
                .navigationBarsPadding() // Không để thanh điều hướng đáy che nút dưới cùng
                .imePadding() // Đẩy nội dung lên khi bàn phím mở ra
                .padding(horizontal = 16.dp) // Cách lề trái/phải 16dp
        ) {
            Spacer(modifier = Modifier.height(10.dp)) // Khoảng cách từ mép trên xuống thanh tiêu đề

            TransactionTopBar( // Thanh tiêu đề trên cùng có nút quay lại
                title = if (draft.isEditMode) "Chỉnh sửa khoản chi" else "Tạo khoản chi", // Đổi tiêu đề theo chế độ sửa hay tạo mới
                subtitle = draft.groupName.ifBlank { "Quỹ chi tiêu Spendly" }, // Hiện tên quỹ; nếu rỗng thì dùng tên mặc định
                onBackClicked = onBackClicked,
                hazeState = hazeState
            )

            Spacer(modifier = Modifier.height(14.dp)) // Khoảng cách giữa top bar và nội dung chính

            if (draft.isLoading) { // Nếu đang tải dữ liệu khoản chi
                Box( // Căn vòng xoay tải ở giữa phần thân màn hình
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colors.primaryLavender) // Vòng xoay báo đang tải
                }
            } else { // Khi đã có dữ liệu để hiển thị
                Column( // Cột nội dung có thể cuộn dọc
                    modifier = Modifier
                        .weight(1f) // Chiếm phần không gian giữa top bar và nút bấm đáy
                        .verticalScroll(rememberScrollState()), // Cho phép cuộn khi nội dung dài hơn màn hình
                    verticalArrangement = Arrangement.spacedBy(14.dp) // Các thẻ cách nhau 14dp
                ) {
                    // Chỉ hiện thẻ lối tắt quét hóa đơn AI khi đang tạo mới và có truyền callback quét hóa đơn
                    if (!draft.isEditMode && onScanReceiptClicked != null) {
                        AiReceiptScanShortcutCard(
                            onClick = onScanReceiptClicked,
                            hazeState = hazeState
                        )
                    }

                    AmountEntryHeroCard( // Thẻ nổi bật ở trên cùng để nhập số tiền chi
                        label = if (draft.isEditMode) "SỐ TIỀN KHOẢN CHI (CHỈNH SỬA)" else "SỐ TIỀN CHI",
                        amount = draft.amount,
                        onAmountChange = { newAmount ->
                            localValidationMessage = null // Xóa lỗi cũ khi người dùng bắt đầu sửa số tiền
                            onUpdateDraft(null, newAmount, null, null, null, null, null, null) // Cập nhật số tiền mới lên draft
                        },
                        badgeText = draft.category.label // Hiển thị tên danh mục đang chọn trên góc thẻ
                    )

                    GlassCard( // Thẻ kính mờ chứa các ô nhập thông tin chi tiết của khoản chi
                        modifier = Modifier.fillMaxWidth(),
                        hazeState = hazeState,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Text( // Nhãn mục tên khoản chi
                            text = "Tên khoản chi",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField( // Ô nhập tên khoản chi
                            value = draft.title,
                            onValueChange = { text ->
                                localValidationMessage = null // Xóa thông báo lỗi cũ khi người dùng gõ
                                onUpdateDraft(text, null, null, null, null, null, null, null) // Cập nhật tên mới
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text("Ví dụ: Lẩu Thái cuối tuần, Tiền điện...") // Chữ gợi ý khi ô còn trống
                            },
                            singleLine = true, // Chỉ cho phép nhập trên 1 dòng
                            shape = SpendlyShapeTokens.CardSmall,
                            colors = spendlyOutlinedFieldColors()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text( // Nhãn mục chọn danh mục
                            text = "Danh mục chi tiêu",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        CategorySelectorFlow( // Danh sách các chip danh mục để chọn
                            selectedCategory = draft.category,
                            onCategorySelected = { category ->
                                onUpdateDraft(null, null, category, null, null, null, null, null) // Đổi danh mục trong draft
                            }
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text( // Nhãn mục chọn người trả tiền trước
                            text = "Người trả tiền",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        if (draft.members.isEmpty()) { // Nếu nhóm chưa có thành viên nào
                            Text(
                                text = "Chưa có thành viên trong quỹ này",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        } else { // Nếu có danh sách thành viên thì hiển thị từng chip để chọn
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                draft.members.forEach { member -> // Lặp qua từng thành viên trong quỹ
                                    val selected = member.userId == draft.payerId // Kiểm tra thành viên này có đang là người trả tiền không
                                    MemberSelectionChip(
                                        member = member,
                                        selected = selected,
                                        onClick = {
                                            localValidationMessage = null // Xóa lỗi cũ (nếu trước đó báo thiếu người trả)
                                            onUpdateDraft(
                                                null,
                                                null,
                                                null,
                                                member.userId, // Lưu ID người trả tiền
                                                member.displayName, // Lưu tên hiển thị người trả tiền
                                                null,
                                                null,
                                                null
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row( // Hàng tiêu đề "Ngày chi" bên trái và ngày đang chọn định dạng tiếng Việt bên phải
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ngày chi",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            Text(
                                text = formatDateVietnamese(draft.expenseDateMillis),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.deepLavender
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow( // Các nút chọn nhanh ngày: Hôm nay, Hôm qua, hoặc mở lịch chọn ngày khác
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DateOptionChip( // Nút chọn nhanh "Hôm nay"
                                label = "Hôm nay",
                                selected = isTodaySelected,
                                onClick = {
                                    onUpdateDraft(
                                        null, null, null, null, null, null, null,
                                        System.currentTimeMillis() // Gán thời điểm hiện tại
                                    )
                                }
                            )
                            DateOptionChip( // Nút chọn nhanh "Hôm qua"
                                label = "Hôm qua",
                                selected = isYesterdaySelected,
                                onClick = {
                                    onUpdateDraft(
                                        null, null, null, null, null, null, null,
                                        System.currentTimeMillis() - 86_400_000L // Trừ đi đúng 24 giờ (86.400.000 ms)
                                    )
                                }
                            )
                            DateOptionChip( // Nút mở hộp thoại lịch để chọn ngày bất kỳ
                                label = if (!isTodaySelected && !isYesterdaySelected) {
                                    formatDateShort(draft.expenseDateMillis) // Nếu đã chọn ngày khác thì hiện dd/MM/yyyy ngay trên nút
                                } else {
                                    "Chọn ngày..."
                                },
                                selected = !isTodaySelected && !isYesterdaySelected,
                                leadingIcon = Icons.Rounded.CalendarToday,
                                onClick = { showDatePicker = true } // Mở DatePickerDialog
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text( // Nhãn mục ghi chú và hóa đơn
                            text = "Ghi chú & hóa đơn (tùy chọn)",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField( // Ô nhập ghi chú/mô tả chi tiết
                            value = draft.description,
                            onValueChange = { text ->
                                onUpdateDraft(null, null, null, null, null, text, null, null) // Cập nhật phần mô tả
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Mô tả chi tiết") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Notes,
                                    contentDescription = null,
                                    tint = colors.textMuted
                                )
                            },
                            minLines = 2, // Chiều cao tối thiểu tương đương 2 dòng
                            maxLines = 4, // Mở rộng tối đa 4 dòng rồi cuộn bên trong ô
                            shape = SpendlyShapeTokens.CardSmall,
                            colors = spendlyOutlinedFieldColors()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        if (localReceiptPath != null) { // Nếu có file ảnh hóa đơn nằm trên máy thì hiện thẻ ảnh thu nhỏ
                            LocalReceiptThumbnailCard(
                                imagePath = localReceiptPath,
                                onPreviewClick = { showFullReceiptImage = true }, // Bấm vào ảnh để xem phóng to
                                onRescanClick = onScanReceiptClicked, // Bấm "Quét lại" để mở luồng quét hóa đơn
                                onClearClick = {
                                    onUpdateDraft(null, null, null, null, null, null, "", null) // Xóa receiptUrl (gán chuỗi rỗng)
                                }
                            )
                        } else { // Nếu không phải file ảnh cục bộ thì hiện ô nhập link ảnh hóa đơn (URL)
                            OutlinedTextField(
                                value = draft.receiptUrl,
                                onValueChange = { text ->
                                    onUpdateDraft(null, null, null, null, null, null, text, null) // Cập nhật receiptUrl
                                },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Link ảnh hóa đơn (Receipt URL)") },
                                placeholder = { Text("https://...") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Link,
                                        contentDescription = null,
                                        tint = colors.textMuted
                                    )
                                },
                                singleLine = true,
                                shape = SpendlyShapeTokens.CardSmall,
                                colors = spendlyOutlinedFieldColors()
                            )
                        }
                    }

                    // Ưu tiên hiển thị lỗi kiểm tra tại màn hình hiện tại; nếu không có thì lấy lỗi từ draft/ViewModel
                    val displayError = localValidationMessage ?: draft.errorMessage
                    if (!displayError.isNullOrBlank()) { // Nếu có thông báo lỗi thì vẽ banner cảnh báo đỏ
                        StatusFeedbackBanner(
                            message = displayError,
                            isValid = false
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp)) // Khoảng đệm cuối phần cuộn
                }
            }

            Spacer(modifier = Modifier.height(10.dp)) // Khoảng cách trước nút bấm chính ở đáy

            SpendlyButton( // Nút tiếp tục chuyển sang màn hình chia tiền
                text = "Tiếp tục chia tiền",
                onClick = {
                    // Kiểm tra tính hợp lệ của dữ liệu trước khi cho chuyển sang bước chia tiền
                    when {
                        !draft.isEditable -> {
                            localValidationMessage = "Khoản chi đã bị hủy không thể chỉnh sửa"
                        }
                        draft.amount <= 0L -> {
                            localValidationMessage = "Vui lòng nhập số tiền lớn hơn 0 đ"
                        }
                        draft.title.trim().isEmpty() -> {
                            localValidationMessage = "Vui lòng nhập tên khoản chi"
                        }
                        draft.payerId.isBlank() -> {
                            localValidationMessage = "Vui lòng chọn người trả tiền"
                        }
                        draft.members.isEmpty() -> {
                            localValidationMessage = "Nhóm chưa có thành viên để chia tiền"
                        }
                        else -> {
                            localValidationMessage = null // Dữ liệu hợp lệ, xóa lỗi (nếu có)
                            onContinueToSplit() // Chuyển sang màn hình chia tiền
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !draft.isLoading && draft.isEditable, // Vô hiệu hóa nút khi đang tải hoặc khoản chi đã bị hủy
                trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward
            )

            Spacer(modifier = Modifier.height(14.dp)) // Khoảng đệm dưới cùng
        }
    }

    if (showDatePicker) { // Khi bật cờ showDatePicker thì hiển thị hộp thoại chọn ngày
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = draft.expenseDateMillis // Khởi tạo lịch với ngày đang chọn của khoản chi
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false }, // Đóng lịch nếu bấm ra ngoài/nút back
            confirmButton = { // Nút xác nhận ngày đã chọn
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { pickedUtc -> // Nếu người dùng có chọn ngày
                            onUpdateDraft(
                                null, null, null, null, null, null, null,
                                utcDatePickerMillisToLocalNoon(pickedUtc) // Đổi sang 12h trưa giờ địa phương để tránh lệch ngày
                            )
                        }
                        showDatePicker = false // Đóng hộp thoại chọn ngày
                    }
                ) {
                    Text("Chọn", color = colors.deepLavender, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = { // Nút hủy chọn ngày
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Hủy", color = colors.textMuted)
                }
            }
        ) {
            DatePicker(state = datePickerState) // Đặt lịch chọn ngày bên trong dialog
        }
    }

    if (showFullReceiptImage && localReceiptPath != null) { // Khi bấm xem lớn ảnh hóa đơn thì mở dialog phóng to
        ReceiptFullImageDialog(
            imagePath = localReceiptPath,
            onDismiss = { showFullReceiptImage = false }
        )
    }
}

@Composable // Thẻ lối tắt mở nhanh tính năng quét hóa đơn bằng AI
private fun AiReceiptScanShortcutCard(
    onClick: () -> Unit,
    hazeState: HazeState?
) {
    val colors = MaterialTheme.spendlyColors
    val shape = SpendlyShapeTokens.CardMedium
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        hazeState = hazeState,
        shape = shape,
        tintColor = colors.lavenderContainer.copy(alpha = if (colors.isDark) 0.28f else 0.56f),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row( // Xếp [Icon tròn quét hóa đơn] - [Tiêu đề & mô tả] - [Mũi tên phải] theo hàng ngang
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box( // Vòng tròn nền gradient chứa icon quét hóa đơn
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(SpendlyLavender, SpendlyIndigo))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DocumentScanner,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) { // Phần chữ chiếm diện tích còn lại
                Text(
                    text = "Quét hóa đơn bằng AI",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary
                )
                Text(
                    text = "Chụp hóa đơn để tự điền tiền, tên quán & danh mục",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon( // Mũi tên báo hiệu bấm để đi tiếp
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = colors.deepLavender,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable // Thẻ hiển thị ảnh hóa đơn đã lưu cục bộ trên máy, kèm nút quét lại hoặc xóa ảnh
private fun LocalReceiptThumbnailCard(
    imagePath: String, // Đường dẫn file ảnh trên thiết bị
    onPreviewClick: () -> Unit, // Bấm vào ảnh để phóng to
    onRescanClick: (() -> Unit)?, // Bấm "Quét lại" (nếu có)
    onClearClick: () -> Unit // Bấm "Xóa ảnh"
) {
    val colors = MaterialTheme.spendlyColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SpendlyShapeTokens.CardSmall)
            .background(colors.surface.copy(alpha = if (colors.isDark) 0.45f else 0.72f))
            .border(1.dp, colors.divider, SpendlyShapeTokens.CardSmall)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box( // Khung ảnh nhỏ 64x80dp có thể bấm để xem toàn màn hình
            modifier = Modifier
                .size(width = 64.dp, height = 80.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, colors.divider, RoundedCornerShape(10.dp))
                .clickable(onClick = onPreviewClick)
        ) {
            AsyncImage( // Hiển thị ảnh hóa đơn từ file trên máy
                model = File(imagePath),
                contentDescription = "Ảnh hóa đơn đã đính kèm",
                contentScale = ContentScale.Crop, // Cắt vừa khung hình chữ nhật đứng
                modifier = Modifier.fillMaxSize()
            )
            Box( // Huy hiệu kính lúp nhỏ ở góc dưới bên phải ảnh báo hiệu bấm để zoom được
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(3.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ZoomIn,
                    contentDescription = "Xem lớn",
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        Column( // Phần thông tin và các nút thao tác với ảnh bên cạnh thumbnail
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Ảnh hóa đơn đã đính kèm",
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary
            )
            Text(
                text = "Chạm ảnh để phóng to xem chi tiết",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { // Hàng nút "Quét lại" và "Xóa ảnh"
                if (onRescanClick != null) { // Chỉ hiện nút "Quét lại" nếu có truyền callback
                    TextButton(
                        onClick = onRescanClick,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = colors.deepLavender,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Quét lại", color = colors.deepLavender)
                    }
                }
                TextButton( // Nút xóa ảnh hóa đơn khỏi bản nháp
                    onClick = onClearClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = colors.coralDeep,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Xóa ảnh", color = colors.coralDeep)
                }
            }
        }
    }
}

// Kiểm tra xem rawUrl có phải là đường dẫn file ảnh có thật trên máy hay không
private fun resolveExistingLocalReceiptPath(rawUrl: String): String? {
    val trimmed = rawUrl.trim() // Cắt khoảng trắng thừa hai đầu
    if (trimmed.isEmpty()) return null // Chuỗi rỗng thì không có file
    // Nếu là link web (http/https) thì không coi là file cục bộ
    if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    ) {
        return null
    }
    val filePath = trimmed.removePrefix("file://") // Bỏ tiền tố "file://" nếu có để lấy đường dẫn chuẩn
    return filePath.takeIf { File(it).exists() } // Chỉ trả về đường dẫn nếu file thực sự tồn tại trên bộ nhớ
}

// ============================================================================
// SHARED TRANSACTION UI COMPONENTS (internal across feature.transactions)
// ============================================================================

@Composable // Thanh tiêu đề dùng chung cho các màn hình giao dịch trong package này
internal fun TransactionTopBar(
    title: String, // Tiêu đề chính
    subtitle: String?, // Phụ đề nhỏ bên dưới (có thể null)
    onBackClicked: () -> Unit, // Hành động khi bấm nút quay lại
    hazeState: HazeState? = null,
    trailingAction: (@Composable () -> Unit)? = null // Thành phần bổ sung ở góc phải (nếu có)
) {
    val colors = MaterialTheme.spendlyColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row( // Cụm nút quay lại + tiêu đề/phụ đề
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box( // Nút tròn kính mờ để quay lại màn hình trước
                modifier = Modifier
                    .size(42.dp)
                    .spendlyGlassSurface(
                        hazeState = hazeState,
                        shape = CircleShape,
                        tintColor = colors.glassContainer
                    )
                    .clickable(role = Role.Button, onClick = onBackClicked),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Quay lại",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) { // Tiêu đề và phụ đề của màn hình
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) { // Chỉ hiển thị phụ đề nếu có nội dung
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (trailingAction != null) { // Nếu có truyền thêm nút/icon bên phải thì hiển thị
            Spacer(modifier = Modifier.width(8.dp))
            trailingAction()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable // Thẻ lớn màu gradient dùng để nhập số tiền, hiển thị chữ đọc số và các mốc tiền gợi ý nhanh
internal fun AmountEntryHeroCard(
    label: String, // Nhãn nhỏ phía trên (ví dụ "SỐ TIỀN CHI")
    amount: Long, // Số tiền hiện tại (đơn vị đồng)
    onAmountChange: (Long) -> Unit, // Hàm trả số tiền mới khi người dùng nhập hoặc bấm gợi ý
    modifier: Modifier = Modifier,
    badgeText: String? = null, // Nhãn nhỏ bên phải (ví dụ tên danh mục)
    gradientColors: List<Color> = listOf(SpendlyLavender, SpendlyIndigo, SpendlySky), // Dải màu chuyển sắc của thẻ
    quickPresetAmounts: List<Long> = listOf(50_000L, 100_000L, 200_000L, 500_000L) // Các mức tiền bấm chọn nhanh
) {
    val focusRequester = remember { FocusRequester() } // Dùng để tự động focus vào ô số khi bấm vào thẻ
    val digitsValue = if (amount <= 0L) "" else amount.toString() // Nếu tiền <= 0 thì để rỗng để hiện số "0" mờ; ngược lại chuyển sang chuỗi số
    val visualTransformation = remember { ThousandSeparatorVisualTransformation() } // Bộ định dạng thêm dấu chấm phân tách hàng nghìn khi hiển thị

    GradientCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable { focusRequester.requestFocus() }, // Chạm vào bất kỳ chỗ nào trên thẻ cũng bật con trỏ nhập số tiền
        gradientColors = gradientColors,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp)
    ) {
        Row( // Hàng trên cùng: nhãn bên trái và badge danh mục bên phải
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White.copy(alpha = 0.85f)
            )
            if (!badgeText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(SpendlyShapeTokens.Pill)
                        .background(Color.White.copy(alpha = 0.20f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row( // Hàng giữa: ô nhập số tiền lớn + chữ "đ" bên cạnh
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            BasicTextField( // Ô nhập số tiền
                value = digitsValue,
                onValueChange = { input ->
                    val cleaned = input.filter { it.isDigit() }.take(12) // Chỉ giữ ký tự số và giới hạn tối đa 12 chữ số
                    val parsed = cleaned.toLongOrNull() ?: 0L // Đổi sang Long; nếu rỗng/lỗi thì về 0L
                    onAmountChange(parsed)
                },
                modifier = Modifier.focusRequester(focusRequester),
                singleLine = true,
                textStyle = SpendlyTextStyles.moneyHero.copy(
                    color = Color.White,
                    textAlign = TextAlign.Center
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), // Mở bàn phím số
                cursorBrush = SolidColor(Color.White), // Con trỏ nhập màu trắng
                visualTransformation = visualTransformation, // Hiển thị dạng có dấu chấm ngăn cách nghìn (ví dụ 850.000)
                decorationBox = { innerTextField -> // Tùy biến khung hiển thị bên trong ô nhập
                    Box(contentAlignment = Alignment.Center) {
                        if (digitsValue.isEmpty()) { // Khi chưa nhập số nào thì hiện số "0" làm placeholder
                            Text(
                                text = "0",
                                style = SpendlyTextStyles.moneyHero,
                                color = Color.White.copy(alpha = 0.50f)
                            )
                        }
                        innerTextField() // Vẽ phần text/con trỏ thực tế của người dùng
                    }
                }
            )

            Spacer(modifier = Modifier.width(6.dp))

            Text( // Ký hiệu đơn vị tiền tệ "đ"
                text = "đ",
                style = SpendlyTextStyles.moneyLarge,
                color = Color.White.copy(alpha = 0.85f)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text( // Hiển thị số tiền đọc bằng chữ tiếng Việt
            text = FintechAlgorithm.convertNumberToWords(amount),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.90f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        if (quickPresetAmounts.isNotEmpty()) { // Nếu có danh sách số tiền gợi ý nhanh thì vẽ các nút bấm nhanh
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickPresetAmounts.forEach { preset -> // Tạo từng nút gợi ý số tiền (ví dụ 50k, 100k...)
                    Box(
                        modifier = Modifier
                            .clip(SpendlyShapeTokens.Pill)
                            .background(Color.White.copy(alpha = 0.18f))
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.30f),
                                shape = SpendlyShapeTokens.Pill
                            )
                            .clickable { onAmountChange(preset) } // Bấm vào là điền ngay mức tiền này
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = FintechAlgorithm.formatShortVnd(preset), // Hiển thị dạng rút gọn như "50k", "100k"
                            style = SpendlyTextStyles.moneyCaption.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable // Hiển thị toàn bộ các danh mục chi tiêu dạng chip để người dùng chọn một mục
internal fun CategorySelectorFlow(
    selectedCategory: SpendlyCategory, // Danh mục đang được chọn
    onCategorySelected: (SpendlyCategory) -> Unit // Hàm gọi khi người dùng chọn một danh mục
) {
    val colors = MaterialTheme.spendlyColors
    FlowRow( // Tự động xuống dòng nếu các chip vượt quá chiều ngang màn hình
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SpendlyCategory.entries.forEach { category -> // Duyệt qua tất cả các danh mục trong enum SpendlyCategory
            val selected = category == selectedCategory // Kiểm tra có phải danh mục đang chọn không
            val bg = if (selected) {
                colors.deepLavender // Nền đậm khi được chọn
            } else {
                colors.surface.copy(alpha = if (colors.isDark) 0.55f else 0.78f) // Nền nhạt khi chưa chọn
            }
            val fg = if (selected) Color.White else colors.textPrimary // Màu chữ/icon tương phản theo trạng thái chọn
            val borderColor = if (selected) colors.deepLavender else colors.divider // Màu viền chip

            Row( // Nội dung bên trong 1 chip danh mục: icon + tên danh mục
                modifier = Modifier
                    .clip(SpendlyShapeTokens.Pill)
                    .background(bg)
                    .border(width = 1.dp, color = borderColor, shape = SpendlyShapeTokens.Pill)
                    .clickable(role = Role.RadioButton) { onCategorySelected(category) } // Bấm để chọn danh mục này
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = category.icon(), // Lấy icon tương ứng với từng danh mục
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = category.label, // Hiển thị tên tiếng Việt của danh mục
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = fg,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable // Chip hiển thị một thành viên để chọn người trả tiền
internal fun MemberSelectionChip(
    member: SpendlyGroupMember, // Thông tin thành viên
    selected: Boolean, // Có đang được chọn làm người trả tiền không
    onClick: () -> Unit // Hành động khi bấm chọn thành viên này
) {
    val colors = MaterialTheme.spendlyColors
    val bg = if (selected) {
        colors.lavenderContainer // Nền nổi bật khi được chọn
    } else {
        colors.surface.copy(alpha = if (colors.isDark) 0.55f else 0.78f) // Nền thường khi chưa chọn
    }
    val borderColor = if (selected) colors.primaryLavender else colors.divider

    Row( // Xếp [Vòng tròn chữ viết tắt] - [Tên thành viên] - [Dấu tích nếu đang chọn]
        modifier = Modifier
            .clip(SpendlyShapeTokens.Pill)
            .background(bg)
            .border(width = if (selected) 1.5.dp else 1.dp, color = borderColor, shape = SpendlyShapeTokens.Pill)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MemberInitialsCircle( // Avatar tròn chứa chữ viết tắt tên thành viên
            displayName = member.displayName,
            initials = member.initials,
            highlighted = selected,
            size = 26.dp
        )
        Text(
            text = member.displayName, // Tên hiển thị của thành viên
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) colors.onLavenderContainer else colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (selected) { // Chỉ hiện dấu tích khi thành viên này đang được chọn
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.deepLavender,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable // Vòng tròn hiển thị chữ viết tắt tên thành viên
internal fun MemberInitialsCircle(
    displayName: String, // Tên đầy đủ của thành viên
    initials: String = "", // Chữ viết tắt có sẵn (nếu có)
    highlighted: Boolean = false, // Có đang được làm nổi bật không
    size: Dp = 36.dp // Đường kính vòng tròn
) {
    val colors = MaterialTheme.spendlyColors
    val bg = if (highlighted) colors.deepLavender else colors.lavenderContainer
    val fg = if (highlighted) Color.White else colors.onLavenderContainer
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initialsFor(displayName, initials), // Tính ra tối đa 2 chữ cái viết tắt
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1
        )
    }
}

@Composable // Chip chọn ngày chi (Hôm nay, Hôm qua, hoặc ngày tùy chọn)
private fun DateOptionChip(
    label: String, // Chữ hiển thị trên nút ngày
    selected: Boolean, // Có đang được chọn không
    onClick: () -> Unit, // Hành động khi bấm chọn
    leadingIcon: ImageVector? = null // Icon nhỏ đứng trước chữ (nếu có)
) {
    val colors = MaterialTheme.spendlyColors
    val bg = if (selected) colors.deepLavender else colors.surface.copy(alpha = if (colors.isDark) 0.55f else 0.78f)
    val fg = if (selected) Color.White else colors.textPrimary
    val border = if (selected) colors.deepLavender else colors.divider

    Row(
        modifier = Modifier
            .clip(SpendlyShapeTokens.Pill)
            .background(bg)
            .border(width = 1.dp, color = border, shape = SpendlyShapeTokens.Pill)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = fg
        )
    }
}

@Composable // Banner thông báo trạng thái (xanh nếu hợp lệ, đỏ nếu có lỗi)
internal fun StatusFeedbackBanner(
    message: String, // Nội dung thông báo
    isValid: Boolean, // true = hợp lệ (màu xanh mint), false = lỗi (màu đỏ coral)
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.spendlyColors
    val bg = if (isValid) colors.mintContainer else colors.coralContainer
    val border = if (isValid) colors.mint else colors.coral
    val fg = if (isValid) colors.mintDeep else colors.coralDeep
    val icon = if (isValid) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SpendlyShapeTokens.CardMedium)
            .background(bg)
            .border(width = 1.dp, color = border, shape = SpendlyShapeTokens.CardMedium)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = fg,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable // Cấu hình bộ màu thống nhất cho các ô OutlinedTextField theo theme Spendly
internal fun spendlyOutlinedFieldColors(): TextFieldColors {
    val colors = MaterialTheme.spendlyColors
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.primaryLavender, // Viền khi đang gõ vào ô
        unfocusedBorderColor = colors.divider, // Viền khi không focus
        focusedLabelColor = colors.deepLavender, // Màu label khi đang focus
        unfocusedLabelColor = colors.textMuted, // Màu label khi không focus
        focusedTextColor = colors.textPrimary, // Màu chữ đang nhập
        unfocusedTextColor = colors.textPrimary, // Màu chữ khi không focus
        cursorColor = colors.deepLavender, // Màu con trỏ soạn thảo
        focusedContainerColor = colors.surface.copy(alpha = if (colors.isDark) 0.35f else 0.55f), // Nền ô khi focus
        unfocusedContainerColor = colors.surface.copy(alpha = if (colors.isDark) 0.25f else 0.40f) // Nền ô khi bình thường
    )
}

// Ánh xạ từng danh mục chi tiêu (SpendlyCategory) sang biểu tượng icon tương ứng
internal fun SpendlyCategory.icon(): ImageVector = when (this) {
    SpendlyCategory.FOOD -> Icons.Rounded.Restaurant // Ăn uống
    SpendlyCategory.TRANSPORT -> Icons.Rounded.DirectionsCar // Di chuyển
    SpendlyCategory.HOUSING -> Icons.Rounded.Home // Nhà ở
    SpendlyCategory.SHOPPING -> Icons.Rounded.ShoppingBag // Mua sắm
    SpendlyCategory.ENTERTAINMENT -> Icons.Rounded.Celebration // Giải trí
    SpendlyCategory.HEALTH -> Icons.Rounded.MedicalServices // Sức khỏe
    SpendlyCategory.EDUCATION -> Icons.Rounded.School // Giáo dục
    SpendlyCategory.UTILITIES -> Icons.Rounded.Bolt // Tiện ích (điện, nước, mạng...)
    SpendlyCategory.OTHER -> Icons.Rounded.Category // Khác
}

// Tạo chữ viết tắt (tối đa 2 ký tự in hoa) từ initials có sẵn hoặc từ họ tên người dùng
internal fun initialsFor(name: String, explicitInitials: String = ""): String {
    if (explicitInitials.isNotBlank()) return explicitInitials.take(2).uppercase() // Dùng chữ viết tắt có sẵn nếu đã khai báo
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() } // Tách tên thành từng từ theo khoảng trắng
    return parts.mapNotNull { it.firstOrNull()?.toString() } // Lấy chữ cái đầu của mỗi từ
        .takeLast(2) // Lấy tối đa 2 chữ cái cuối (ví dụ tên + tên đệm)
        .joinToString("")
        .uppercase()
        .ifBlank { "TV" } // Nếu tên rỗng/không lấy được thì mặc định "TV" (Thành viên)
}

// Định dạng mốc thời gian (ms) thành chuỗi tiếng Việt kiểu "13 tháng 12, 2026"
internal fun formatDateVietnamese(millis: Long): String {
    if (millis <= 0L) return FintechAlgorithm.getTodayFormatted() // Nếu chưa có mốc thời gian hợp lệ thì lấy ngày hôm nay
    val sdf = SimpleDateFormat("dd 'tháng' MM, yyyy", Locale.forLanguageTag("vi-VN"))
    return sdf.format(Date(millis))
}

// Định dạng mốc thời gian (ms) thành dạng ngắn gọn "dd/MM/yyyy"
internal fun formatDateShort(millis: Long): String {
    if (millis <= 0L) return ""
    val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    return sdf.format(Date(millis))
}

// Kiểm tra xem hai mốc thời gian có rơi vào cùng một ngày trên lịch hay không
internal fun isSameCalendarDay(millis1: Long, millis2: Long): Boolean {
    if (millis1 <= 0L || millis2 <= 0L) return false
    val c1 = Calendar.getInstance().apply { timeInMillis = millis1 }
    val c2 = Calendar.getInstance().apply { timeInMillis = millis2 }
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
}

// Đổi ngày chọn từ DatePicker (theo UTC) sang 12:00 trưa theo múi giờ máy để không bị lùi/tiến 1 ngày
private fun utcDatePickerMillisToLocalNoon(utcMillis: Long): Long {
    val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    return Calendar.getInstance().apply {
        set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        set(Calendar.HOUR_OF_DAY, 12) // Đặt 12h trưa
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

// Định dạng số phần trăm gọn gàng (bỏ số 0 dư sau dấu thập phân, thêm dấu '%')
internal fun formatPercentageLabel(percentage: Double): String {
    val bd = BigDecimal.valueOf(percentage)
        .setScale(2, RoundingMode.HALF_UP)
        .stripTrailingZeros()
    return "${bd.toPlainString()}%"
}

// Bộ biến đổi hiển thị số tiền: giữ giá trị nhập là chuỗi số thuần, nhưng hiển thị có dấu chấm ngăn cách hàng nghìn
private class ThousandSeparatorVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text // Chuỗi chữ số gốc người dùng nhập
        if (digits.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity) // Rỗng thì giữ nguyên
        }
        val len = digits.length
        val sb = StringBuilder()
        val origToTrans = IntArray(len + 1) // Ánh xạ vị trí con trỏ từ chuỗi gốc sang chuỗi đã chèn dấu chấm
        for (i in 0 until len) {
            origToTrans[i] = sb.length
            sb.append(digits[i])
            val remaining = len - 1 - i // Số chữ số còn lại phía sau chữ số hiện tại
            if (remaining > 0 && remaining % 3 == 0) { // Cứ đủ bội số 3 số còn lại thì chèn dấu '.'
                sb.append('.')
            }
        }
        origToTrans[len] = sb.length
        val transformed = sb.toString() // Chuỗi số đã có dấu chấm (ví dụ "850.000")

        val offsetMapping = object : OffsetMapping {
            // Đổi vị trí con trỏ từ chuỗi gốc sang chuỗi đã hiển thị
            override fun originalToTransformed(offset: Int): Int {
                return origToTrans[offset.coerceIn(0, len)]
            }

            // Đổi vị trí con trỏ từ chuỗi đã hiển thị ngược về chuỗi gốc (bỏ qua dấu '.')
            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, transformed.length)
                var count = 0
                for (idx in 0 until clamped) {
                    if (transformed[idx] != '.') count++
                }
                return count.coerceIn(0, len)
            }
        }
        return TransformedText(AnnotatedString(transformed), offsetMapping)
    }
}

@Preview(name = "AddEditExpenseScreen Preview", showBackground = true, widthDp = 412, heightDp = 860) // Xem trước màn hình trên khung 412x860dp
@Composable // Hàm preview chỉ dùng xem giao diện trong Android Studio
private fun AddEditExpenseScreenPreview() {
    val sampleMembers = listOf( // Danh sách thành viên mẫu để xem trước
        SpendlyGroupMember("u1", "Lê Văn Hùng", "VH", role = GroupRole.OWNER),
        SpendlyGroupMember("u2", "Lý Việt Linh", "VL", role = GroupRole.ADMIN),
        SpendlyGroupMember("u3", "Nguyễn Phan Tấn Đạt", "TĐ", role = GroupRole.MEMBER),
        SpendlyGroupMember("u4", "Lê Trung Bình", "TB", role = GroupRole.MEMBER)
    )
    SpendlyTheme { // Áp dụng theme Spendly cho bản xem trước
        AddEditExpenseContent(
            draft = ExpenseDraftUiState( // Dữ liệu khoản chi mẫu
                groupId = "grp_1",
                groupName = "Quỹ Chi Tiêu Nhóm 08",
                title = "Lẩu Thái liên hoan tuần 3",
                amount = 850_000L,
                category = SpendlyCategory.FOOD,
                payerId = "u1",
                payerName = "Lê Văn Hùng",
                description = "Thanh toán tại quán Kichi",
                members = sampleMembers
            ),
            onUpdateDraft = { _, _, _, _, _, _, _, _ -> }, // Hàm rỗng cho preview
            onContinueToSplit = {},
            onBackClicked = {}
        )
    }
}
