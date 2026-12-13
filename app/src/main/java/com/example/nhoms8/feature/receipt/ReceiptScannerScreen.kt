package com.example.nhoms8.feature.receipt // Xác định file này nằm trong gói tính năng quét hóa đơn

import android.Manifest // Chứa hằng số các quyền hệ thống của Android (như Manifest.permission.CAMERA)
import android.content.Context // Ngữ cảnh màn hình/ứng dụng của Android
import android.content.Intent // Dùng để mở màn hình hệ thống khác (như Cài đặt quyền của app)
import android.content.pm.PackageManager // Kiểm tra trạng thái cấp quyền của ứng dụng
import android.net.Uri // Đại diện đường dẫn URI (dùng khi mở Cài đặt theo package name)
import android.provider.Settings // Chứa hằng số hành động mở trang Cài đặt hệ thống
import androidx.activity.compose.rememberLauncherForActivityResult // Tạo bộ khởi chạy nhận kết quả từ Activity/Permission trong Compose
import androidx.activity.result.PickVisualMediaRequest // Cấu hình yêu cầu chọn ảnh/media từ thư viện hệ thống
import androidx.activity.result.contract.ActivityResultContracts // Các contract chuẩn như xin quyền hoặc chọn ảnh
import androidx.camera.core.Camera // Đối tượng camera đã bind vào lifecycle (dùng điều khiển đèn flash/torch)
import androidx.camera.core.CameraSelector // Chọn camera trước hoặc camera sau
import androidx.camera.core.ImageCapture // Use case của CameraX dùng để chụp lưu ảnh
import androidx.camera.core.ImageCaptureException // Ngoại lệ khi chụp ảnh bằng CameraX thất bại
import androidx.camera.core.Preview as CameraPreview // Use case xem trước khung hình camera (đặt bí danh tránh trùng tên @Preview Compose)
import androidx.camera.lifecycle.ProcessCameraProvider // Quản lý vòng đời và kết nối CameraX với LifecycleOwner
import androidx.camera.view.PreviewView // View gốc của CameraX hiển thị luồng hình ảnh camera trực tiếp
import androidx.compose.animation.core.LinearEasing // Kiểu nội suy chuyển động đều tuyến tính
import androidx.compose.animation.core.RepeatMode // Quy định cách lặp lại animation (như Reverse chạy qua chạy lại)
import androidx.compose.animation.core.animateFloat // Tạo giá trị float biến thiên mượt mà theo animation
import androidx.compose.animation.core.infiniteRepeatable // Lặp animation vô hạn
import androidx.compose.animation.core.rememberInfiniteTransition // Tạo transition chạy lặp liên tục theo vòng đời composable
import androidx.compose.animation.core.tween // Cấu hình thời lượng và đường cong cho một nhịp animation
import androidx.compose.foundation.BorderStroke // Định nghĩa độ dày và màu của đường viền
import androidx.compose.foundation.Canvas // Vùng vẽ đồ họa 2D tùy chỉnh (dùng vẽ khung ngắm và tia quét)
import androidx.compose.foundation.background // Tô màu nền cho composable
import androidx.compose.foundation.border // Vẽ viền quanh composable
import androidx.compose.foundation.clickable // Bắt sự kiện chạm/bấm vào composable
import androidx.compose.foundation.layout.Arrangement // Quy định cách sắp xếp và giãn cách phần tử con
import androidx.compose.foundation.layout.Box // Khung chứa xếp chồng nhiều phần tử
import androidx.compose.foundation.layout.Column // Khung chứa xếp phần tử theo chiều dọc
import androidx.compose.foundation.layout.ExperimentalLayoutApi // Cho phép dùng FlowRow
import androidx.compose.foundation.layout.FlowRow // Sắp xếp phần tử ngang và tự xuống dòng khi hết chỗ
import androidx.compose.foundation.layout.PaddingValues // Quy định khoảng cách đệm bên trong theo 4 hướng
import androidx.compose.foundation.layout.Row // Khung chứa xếp phần tử theo chiều ngang
import androidx.compose.foundation.layout.Spacer // Tạo khoảng trống giãn cách giữa các phần tử
import androidx.compose.foundation.layout.fillMaxSize // Kéo rộng hết cả chiều ngang lẫn chiều dọc
import androidx.compose.foundation.layout.fillMaxWidth // Kéo rộng hết chiều ngang
import androidx.compose.foundation.layout.height // Đặt chiều cao cố định
import androidx.compose.foundation.layout.imePadding // Tự động đẩy giao diện lên khi bàn phím ảo (IME) bật lên
import androidx.compose.foundation.layout.navigationBarsPadding // Chừa khoảng trống ở đáy tránh thanh điều hướng hệ thống che
import androidx.compose.foundation.layout.padding // Tạo khoảng cách đệm xung quanh composable
import androidx.compose.foundation.layout.size // Đặt kích thước vuông (rộng = cao)
import androidx.compose.foundation.layout.statusBarsPadding // Chừa khoảng trống trên cùng tránh thanh trạng thái che
import androidx.compose.foundation.layout.width // Đặt chiều rộng cố định
import androidx.compose.foundation.rememberScrollState // Nhớ vị trí cuộn dọc của màn hình
import androidx.compose.foundation.shape.CircleShape // Hình tròn khép kín
import androidx.compose.foundation.shape.RoundedCornerShape // Bo góc theo bán kính chỉ định
import androidx.compose.foundation.text.KeyboardOptions // Cấu hình bàn phím (như bàn phím số)
import androidx.compose.foundation.verticalScroll // Cho phép cuộn dọc nội dung khi dài hơn màn hình
import androidx.compose.material.icons.Icons // Kho biểu tượng Material mặc định
import androidx.compose.material.icons.automirrored.rounded.ArrowBack // Biểu tượng mũi tên quay lại (tự đảo chiều theo ngôn ngữ RTL nếu cần)
import androidx.compose.material.icons.automirrored.rounded.ArrowForward // Biểu tượng mũi tên đi tiếp
import androidx.compose.material.icons.rounded.AutoAwesome // Biểu tượng lấp lánh đại diện tính năng AI
import androidx.compose.material.icons.rounded.CameraAlt // Biểu tượng máy ảnh
import androidx.compose.material.icons.rounded.Check // Biểu tượng dấu tích chọn
import androidx.compose.material.icons.rounded.Close // Biểu tượng dấu X đóng
import androidx.compose.material.icons.rounded.DocumentScanner // Biểu tượng quét tài liệu/hóa đơn
import androidx.compose.material.icons.rounded.Edit // Biểu tượng cây bút chỉnh sửa / nhập tay
import androidx.compose.material.icons.rounded.ErrorOutline // Biểu tượng dấu chấm than lỗi trong vòng tròn
import androidx.compose.material.icons.rounded.FlashOff // Biểu tượng tắt đèn flash
import androidx.compose.material.icons.rounded.FlashOn // Biểu tượng bật đèn flash
import androidx.compose.material.icons.rounded.PhotoLibrary // Biểu tượng thư viện ảnh
import androidx.compose.material.icons.rounded.Refresh // Biểu tượng làm mới / thử lại
import androidx.compose.material.icons.rounded.Settings // Biểu tượng bánh răng cài đặt
import androidx.compose.material.icons.rounded.WarningAmber // Biểu tượng tam giác cảnh báo
import androidx.compose.material.icons.rounded.ZoomIn // Biểu tượng kính lúp phóng to
import androidx.compose.material3.ButtonDefaults // Thiết lập mặc định cho nút bấm Material 3
import androidx.compose.material3.CircularProgressIndicator // Vòng xoay báo đang xử lý / tải
import androidx.compose.material3.Icon // Vẽ biểu tượng vector
import androidx.compose.material3.IconButton // Nút bấm chỉ chứa icon
import androidx.compose.material3.MaterialTheme // Truy cập bảng màu, kiểu chữ, shape của ứng dụng
import androidx.compose.material3.OutlinedButton // Nút bấm có đường viền
import androidx.compose.material3.OutlinedTextField // Ô nhập văn bản có đường viền
import androidx.compose.material3.OutlinedTextFieldDefaults // Tùy chỉnh màu sắc cho OutlinedTextField
import androidx.compose.material3.Text // Hiển thị văn bản
import androidx.compose.material3.TextButton // Nút bấm dạng chữ
import androidx.compose.runtime.Composable // Đánh dấu hàm dựng giao diện Compose
import androidx.compose.runtime.DisposableEffect // Chạy tác dụng phụ có dọn dẹp tài nguyên khi rời màn hình hoặc đổi key
import androidx.compose.runtime.LaunchedEffect // Chạy tác dụng phụ bất đồng bộ khi vào màn hình hoặc đổi key
import androidx.compose.runtime.getValue // Đọc giá trị State thông qua từ khóa `by`
import androidx.compose.runtime.mutableStateOf // Tạo biến trạng thái thay đổi được trên UI
import androidx.compose.runtime.remember // Nhớ giá trị/đối tượng qua các lần recompose
import androidx.compose.runtime.rememberCoroutineScope // Tạo CoroutineScope gắn với vòng đời composable để gọi hàm suspend từ sự kiện UI
import androidx.compose.runtime.saveable.rememberSaveable // Nhớ state tồn tại qua cấu hình/tái tạo trạng thái màn hình
import androidx.compose.runtime.setValue // Cập nhật giá trị mới cho State qua từ khóa `by`
import androidx.compose.ui.Alignment // Quy định cách căn chỉnh bên trong khung chứa
import androidx.compose.ui.Modifier // Gắn thuộc tính giao diện và sự kiện cho composable
import androidx.compose.ui.draw.alpha // Điều chỉnh độ trong suốt/mờ của composable
import androidx.compose.ui.draw.clip // Cắt giao diện theo hình dạng
import androidx.compose.ui.geometry.CornerRadius // Bán kính bo góc cho hình chữ nhật trong Canvas
import androidx.compose.ui.geometry.Offset // Tọa độ điểm (x, y) trên Canvas
import androidx.compose.ui.geometry.Rect // Hình chữ nhật giới hạn tọa độ trên Canvas
import androidx.compose.ui.geometry.Size // Kích thước (rộng, cao) trên Canvas
import androidx.compose.ui.graphics.BlendMode // Chế độ hòa trộn màu khi vẽ trên Canvas (như Clear khoét lỗ)
import androidx.compose.ui.graphics.Brush // Dải màu chuyển sắc (linearGradient, horizontalGradient)
import androidx.compose.ui.graphics.Color // Đại diện một màu sắc
import androidx.compose.ui.graphics.CompositingStrategy // Chiến lược dựng lớp đồ họa (như Offscreen để dùng BlendMode.Clear)
import androidx.compose.ui.graphics.Path // Đường vẽ hình học tùy chỉnh trên Canvas
import androidx.compose.ui.graphics.StrokeCap // Kiểu đầu nét vẽ (như Round bo tròn đầu nét)
import androidx.compose.ui.graphics.drawscope.Stroke // Kiểu nét vẽ viền thay vì tô đặc
import androidx.compose.ui.graphics.graphicsLayer // Áp dụng biến đổi/hiệu ứng lớp đồ họa cho composable
import androidx.compose.ui.hapticfeedback.HapticFeedbackType // Kiểu rung phản hồi xúc giác khi bấm
import androidx.compose.ui.layout.ContentScale // Quy định cách co giãn/cắt ảnh trong khung
import androidx.compose.ui.platform.LocalContext // Lấy Context hiện tại trong Compose
import androidx.compose.ui.platform.LocalHapticFeedback // Lấy bộ rung phản hồi xúc giác của thiết bị
import androidx.compose.ui.text.font.FontWeight // Độ đậm nhạt của chữ
import androidx.compose.ui.text.input.KeyboardType // Kiểu bàn phím nhập liệu (như Number)
import androidx.compose.ui.text.style.TextAlign // Căn lề văn bản (giữa, trái, phải)
import androidx.compose.ui.text.style.TextOverflow // Cách xử lý khi chữ vượt quá độ dài tối đa
import androidx.compose.ui.tooling.preview.Preview // Xem trước giao diện trực tiếp trong Android Studio
import androidx.compose.ui.unit.dp // Đơn vị đo kích thước giao diện
import androidx.compose.ui.unit.sp // Đơn vị đo cỡ chữ
import androidx.compose.ui.viewinterop.AndroidView // Nhúng View truyền thống của Android (như PreviewView) vào Compose
import androidx.compose.ui.window.Dialog // Khung hộp thoại tùy chỉnh
import androidx.compose.ui.window.DialogProperties // Cấu hình thuộc tính cho Dialog
import androidx.core.content.ContextCompat // Hỗ trợ kiểm tra quyền và lấy Executor tương thích ngược
import androidx.lifecycle.Lifecycle // Đại diện vòng đời của thành phần Android
import androidx.lifecycle.LifecycleEventObserver // Lắng nghe các sự kiện vòng đời (ON_RESUME, ON_PAUSE...)
import androidx.lifecycle.compose.LocalLifecycleOwner // Lấy LifecycleOwner hiện tại trong Compose
import androidx.lifecycle.compose.collectAsStateWithLifecycle // Lắng nghe StateFlow theo vòng đời màn hình
import coil3.compose.AsyncImage // Tải và hiển thị ảnh bất đồng bộ từ File hoặc URL
import com.example.nhoms8.algorithm.FintechAlgorithm // Tiện ích định dạng tiền tệ VNĐ
import com.example.nhoms8.core.designsystem.GlassCard // Thẻ giao diện kính mờ dùng chung
import com.example.nhoms8.core.designsystem.OrganicBackground // Hình nền trang trí dùng chung
import com.example.nhoms8.core.designsystem.SpendlyButton // Nút bấm chuẩn của ứng dụng Spendly
import com.example.nhoms8.core.designsystem.SpendlyButtonStyle // Các kiểu hiển thị của SpendlyButton
import com.example.nhoms8.core.designsystem.spendlyGlassSurface // Tiện ích bề mặt kính mờ dùng chung
import com.example.nhoms8.domain.model.SpendlyCategory // Enum các danh mục chi tiêu
import com.example.nhoms8.ui.theme.SpendlyCoralDeep // Màu đỏ san hô đậm
import com.example.nhoms8.ui.theme.SpendlyIndigo // Màu chàm
import com.example.nhoms8.ui.theme.SpendlyLavender // Màu oải hương chính
import com.example.nhoms8.ui.theme.SpendlyLavenderLight // Màu oải hương sáng
import com.example.nhoms8.ui.theme.SpendlyMintDeep // Màu xanh bạc hà đậm
import com.example.nhoms8.ui.theme.SpendlyShapeTokens // Bộ quy định bo góc chung
import com.example.nhoms8.ui.theme.SpendlySky // Màu xanh da trời
import com.example.nhoms8.ui.theme.SpendlyTheme // Theme gốc của ứng dụng
import com.example.nhoms8.ui.theme.spendlyColors // Bảng màu sáng/tối riêng của Spendly
import dev.chrisbanes.haze.HazeState // State làm mờ nền kính mờ
import dev.chrisbanes.haze.rememberHazeState // Tạo và nhớ HazeState
import kotlinx.coroutines.launch // Khởi chạy coroutine bất đồng bộ
import java.io.File // Làm việc với tệp tin trên bộ nhớ máy
import java.text.SimpleDateFormat // Định dạng ngày tháng theo mẫu
import java.util.Date // Đại diện ngày/giờ từ epoch millis
import java.util.Locale // Quy định vùng ngôn ngữ/định dạng ngày tháng
import java.util.concurrent.Executors // Tạo executor chạy tác vụ camera

/**
 * Màn hình AI Quét hóa đơn bằng CameraX hoặc Thư viện ảnh, dùng Gemini 2.5 Flash Vision
 * trích xuất thông tin hóa đơn rồi rà soát trước khi thêm vào khoản chi nhóm.
 */
@Composable // Hàm màn hình chính điều phối 4 bước quét hóa đơn theo ReceiptScannerViewModel
fun ReceiptScannerScreen(
    groupId: String, // ID quỹ nhóm hiện tại
    currentUserId: String, // ID người dùng hiện tại
    targetMode: String, // Chế độ đích sau khi quét ("chat" hoặc luồng khoản chi)
    viewModel: ReceiptScannerViewModel, // ViewModel quản lý trạng thái và phân tích hóa đơn
    onBackClick: () -> Unit, // Hành động quay lại màn hình trước
    onContinueWithReceipt: (ScannedReceiptResult, payerId: String, payerName: String) -> Unit, // Chuyển kết quả đã rà soát sang màn hình tiếp theo
    onQuickSaved: (String) -> Unit, // Callback khi lưu chia đều nhanh thành công
    onManualEntryClick: (savedReceiptPath: String) -> Unit, // Chuyển sang nhập khoản chi thủ công (kèm đường dẫn ảnh nếu có)
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current // Lấy Context hiện tại
    val coroutineScope = rememberCoroutineScope() // Tạo scope để xử lý ảnh bất đồng bộ khi chọn/chụp ảnh
    val uiState by viewModel.uiState.collectAsStateWithLifecycle() // Theo dõi trạng thái quét hóa đơn theo vòng đời màn hình

    LaunchedEffect(groupId, currentUserId) { // Gắn ngữ cảnh nhóm và người dùng hiện tại mỗi khi groupId hoặc currentUserId đổi
        viewModel.bindContext(groupId = groupId, currentUserId = currentUserId)
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult( // Launcher mở bộ chọn ảnh từ thư viện thiết bị
        contract = ActivityResultContracts.PickVisualMedia()
    ) { selectedUri ->
        if (selectedUri == null) return@rememberLauncherForActivityResult // Người dùng hủy chọn ảnh thì thoát
        coroutineScope.launch { // Tiền xử lý ảnh từ Uri rồi gửi cho ViewModel phân tích AI
            ReceiptImageProcessor.prepareFromUri(context, selectedUri)
                .onSuccess { prepared ->
                    viewModel.analyzePreparedImage(prepared)
                }
                .onFailure { error ->
                    viewModel.reportImagePreparationError(
                        error.message ?: "Không thể đọc ảnh hóa đơn đã chọn"
                    )
                }
        }
    }

    val openGalleryPicker: () -> Unit = { // Hàm tiện ích mở trình chọn ảnh chỉ định dạng hình ảnh
        galleryPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    when (uiState.step) { // Rẽ nhánh giao diện theo từng bước của quá trình quét hóa đơn
        //Bước 1: Chụp ảnh hóa đơn bằng camera hoặc chọn từ thư viện
        ReceiptScanStep.CAMERA -> {
            ReceiptCameraCaptureStep(
                groupName = uiState.groupName,
                onBackClick = onBackClick,
                onPickFromGalleryClick = openGalleryPicker,
                onManualEntryClick = { onManualEntryClick("") },
                onPhotoCaptured = { tempFile -> // Sau khi chụp ra file tạm: tiền xử lý ảnh rồi phân tích AI
                    coroutineScope.launch {
                        ReceiptImageProcessor.prepareFromFile(context, tempFile, deleteSourceAfter = true)
                            .onSuccess { prepared ->
                                viewModel.analyzePreparedImage(prepared)
                            }
                            .onFailure { error ->
                                viewModel.reportImagePreparationError(
                                    error.message ?: "Không thể xử lý ảnh vừa chụp"
                                )
                            }
                    }
                },
                modifier = modifier
            )
        }

        // Bước 2: Đang hiển thị trạng thái AI phân tích hóa đơn
        ReceiptScanStep.ANALYZING -> {
            ReceiptAnalyzingStep(
                imagePath = uiState.capturedImagePath,
                groupName = uiState.groupName,
                onCancelClick = { viewModel.resetToCamera() }, // Hủy phân tích và quay lại camera
                modifier = modifier
            )
        }

        // Bước 3: Rà soát và chỉnh sửa dữ liệu hóa đơn AI bóc tách được
        ReceiptScanStep.REVIEW -> {
            ReceiptReviewStep(
                uiState = uiState,
                targetMode = targetMode,
                onBackClick = { viewModel.resetToCamera() },
                onTitleChange = viewModel::updateEditableTitle,
                onAmountChange = viewModel::updateEditableAmount,
                onCategorySelect = viewModel::updateEditableCategory,
                onPayerSelect = viewModel::updateEditablePayer,
                onDescriptionChange = viewModel::updateEditableDescription,
                onRetakeClick = { viewModel.resetToCamera() },
                onContinueClick = { // Đóng gói dữ liệu đã chỉnh sửa và chuyển sang bước tiếp theo
                    val reviewed = viewModel.buildReviewedResult()
                    val payerId = uiState.editablePayerId
                    val payerName = viewModel.selectedPayerName()
                    onContinueWithReceipt(reviewed, payerId, payerName)
                },
                onQuickSaveClick = { // Lưu nhanh và chia đều ngay trong ViewModel
                    viewModel.saveQuickEqualSplit(
                        currentUserId = currentUserId,
                        onSuccess = onQuickSaved
                    )
                },
                modifier = modifier
            )
        }

        // Bước 4: Xử lý lỗi khi chụp/đọc/phân tích hóa đơn thất bại
        ReceiptScanStep.ERROR -> {
            ReceiptErrorStep(
                imagePath = uiState.capturedImagePath,
                errorMessage = uiState.errorMessage ?: "Không thể phân tích ảnh hóa đơn",
                canRetry = uiState.canRetry,
                onBackClick = onBackClick,
                onRetakeClick = { viewModel.resetToCamera() },
                onRetryClick = { viewModel.retryLastImage(context) },
                onPickFromGalleryClick = openGalleryPicker,
                onManualWithPhotoClick = { onManualEntryClick(uiState.capturedImagePath) },
                modifier = modifier
            )
        }
    }
}

@Composable // Giao diện chụp ảnh hóa đơn bằng CameraX kèm khung ngắm, flash, thư viện và nhập tay
private fun ReceiptCameraCaptureStep(
    groupName: String,
    onBackClick: () -> Unit,
    onPickFromGalleryClick: () -> Unit,
    onManualEntryClick: () -> Unit,
    onPhotoCaptured: (File) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current // Context hiện tại
    val lifecycleOwner = LocalLifecycleOwner.current // Vòng đời màn hình để gắn CameraX
    val haptic = LocalHapticFeedback.current // Bộ rung phản hồi khi nhấn nút chụp

    var hasCameraPermission by remember { mutableStateOf(context.hasReceiptCameraPermission()) } // Trạng thái đã có quyền CAMERA hay chưa
    var hasRequestedPermissionOnce by rememberSaveable { mutableStateOf(false) } // Ghi nhớ đã từng xin quyền CAMERA chưa
    var cameraUnavailableMessage by remember { mutableStateOf<String?>(null) } // Thông báo nếu camera không khả dụng
    var isTakingPhoto by remember { mutableStateOf(false) } // Cờ báo đang chụp ảnh để tránh bấm lặp

    var boundCamera by remember { mutableStateOf<Camera?>(null) } // Instance CameraX sau khi bind thành công
    var hasFlashUnit by remember { mutableStateOf(false) } // Thiết bị có hỗ trợ đèn flash/torch không
    var isTorchEnabled by remember { mutableStateOf(false) } // Trạng thái đang bật/tắt đèn flash
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) } // Use case chụp ảnh của CameraX

    val permissionLauncher = rememberLauncherForActivityResult( // Launcher xin quyền CAMERA runtime
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) { // Lần đầu vào bước camera: nếu chưa có quyền và chưa xin lần nào thì xin quyền ngay
        if (!hasCameraPermission && !hasRequestedPermissionOnce) {
            hasRequestedPermissionOnce = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    DisposableEffect(lifecycleOwner) { // Khi người dùng đi vào Cài đặt cấp quyền rồi quay lại (ON_RESUME), kiểm tra lại quyền
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = context.hasReceiptCameraPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (!hasCameraPermission) { // Nếu chưa được cấp quyền CAMERA thì hiển thị màn hình yêu cầu quyền + phương án thay thế
        ReceiptCameraPermissionRequiredContent(
            hasRequestedOnce = hasRequestedPermissionOnce,
            onBackClick = onBackClick,
            onRequestPermissionClick = {
                hasRequestedPermissionOnce = true
                permissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onOpenSettingsClick = { context.openReceiptAppPermissionSettings() },
            onPickFromGalleryClick = onPickFromGalleryClick,
            onManualEntryClick = onManualEntryClick,
            modifier = modifier
        )
        return
    }

    val previewView = remember(context) { // Khởi tạo PreviewView hiển thị hình ảnh camera trực tiếp
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, previewView, hasCameraPermission) { // Khởi tạo và gắn CameraX vào vòng đời; dọn dẹp khi thoát
        val cameraExecutor = Executors.newSingleThreadExecutor() // Executor riêng cho tác vụ CameraX
        val mainExecutor = ContextCompat.getMainExecutor(context) // Executor chạy callback trên Main thread
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context) // Lấy ProcessCameraProvider bất đồng bộ
        var isDisposed = false // Cờ đánh dấu composable đã bị hủy để tránh thao tác muộn
        var activeProvider: ProcessCameraProvider? = null

        cameraProviderFuture.addListener(
            {
                if (isDisposed) return@addListener
                runCatching {
                    val provider = cameraProviderFuture.get()
                    activeProvider = provider
                    val previewUseCase = CameraPreview.Builder() // Cấu hình luồng xem trước camera
                        .build()
                        .also { it.surfaceProvider = previewView.surfaceProvider }

                    val captureUseCase = ImageCapture.Builder() // Cấu hình ưu tiên tốc độ chụp tối thiểu độ trễ
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()

                    provider.unbindAll() // Gỡ mọi use case cũ trước khi bind mới
                    val camera = provider.bindToLifecycle( // Gắn preview + imageCapture với camera sau theo vòng đời
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        previewUseCase,
                        captureUseCase
                    )
                    imageCapture = captureUseCase
                    boundCamera = camera
                    hasFlashUnit = camera.cameraInfo.hasFlashUnit() // Kiểm tra có đèn flash hay không
                    cameraUnavailableMessage = null
                }.onFailure { error ->
                    cameraUnavailableMessage = error.message
                        ?: "Không thể khởi động camera. Bạn có thể chọn ảnh hóa đơn từ thư viện."
                }
            },
            mainExecutor
        )

        onDispose { // Dọn dẹp tài nguyên camera khi rời màn hình hoặc đổi trạng thái
            isDisposed = true
            isTorchEnabled = false
            runCatching {
                boundCamera?.cameraControl?.enableTorch(false) // Tắt đèn flash nếu đang bật
                activeProvider?.unbindAll() // Giải phóng use case của CameraX
            }
            cameraExecutor.shutdown() // Tắt executor của camera
        }
    }

    Box( // Khung nền đen toàn màn hình cho giao diện camera
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView( // Nhúng PreviewView của CameraX vào Compose
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        ReceiptViewfinderOverlay(modifier = Modifier.fillMaxSize()) // Vẽ lớp phủ khung ngắm hóa đơn và tia quét chuyển động

        // Thanh điều khiển phía trên: nút quay lại, tiêu đề Quét hóa đơn AI + tên quỹ, nút bật/tắt flash
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircleOverlayIconButton( // Nút quay lại ở góc trên trái
                onClick = onBackClick,
                contentDescription = "Quay lại"
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Quay lại",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column( // Tiêu đề "Quét hóa đơn AI" và tên quỹ nhóm ở giữa
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .clip(SpendlyShapeTokens.Pill)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), SpendlyShapeTokens.Pill)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = SpendlyLavenderLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Quét hóa đơn AI",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White
                    )
                }
                if (groupName.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Quỹ: $groupName",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (hasFlashUnit) { // Chỉ hiện nút flash nếu camera có đèn flash
                CircleOverlayIconButton(
                    onClick = {
                        val next = !isTorchEnabled
                        isTorchEnabled = next
                        boundCamera?.cameraControl?.enableTorch(next)
                    },
                    contentDescription = "Bật tắt đèn flash"
                ) {
                    Icon(
                        imageVector = if (isTorchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                        contentDescription = "Đèn flash",
                        tint = if (isTorchEnabled) SpendlyLavenderLight else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(44.dp)) // Giữ cân bằng bố cục hàng ngang khi không có flash
            }
        }

        // Khu vực dưới cùng: dòng hướng dẫn / cảnh báo lỗi camera + 3 nút Thư viện, Chụp, Nhập tay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (!cameraUnavailableMessage.isNullOrBlank()) { // Nếu có cảnh báo lỗi camera thì hiện banner đỏ cam
                Box(
                    modifier = Modifier
                        .clip(SpendlyShapeTokens.Pill)
                        .background(SpendlyCoralDeep.copy(alpha = 0.90f))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = cameraUnavailableMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            } else { // Hướng dẫn căn chỉnh hóa đơn khi camera hoạt động bình thường
                Text(
                    text = "Đưa toàn bộ hóa đơn vào khung chữ nhật & giữ chắc tay",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = Color.White.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
            }

            Row( // Hàng 3 nút chính: Thư viện ảnh bên trái, nút Chụp lớn ở giữa, Nhập tay bên phải
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Nút chọn ảnh từ thư viện
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onPickFromGalleryClick)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "Chọn từ thư viện",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Thư viện",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }

                // Nút chụp ảnh lớn ở giữa
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.25f))
                        .border(3.dp, Color.White, CircleShape)
                        .clickable(enabled = !isTakingPhoto && imageCapture != null) {
                            val capture = imageCapture ?: return@clickable
                            isTakingPhoto = true // Khóa tránh chụp chồng khi đang lưu ảnh
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress) // Rung phản hồi nhẹ
                            val tempFile = ReceiptImageProcessor.createTempCaptureFile(context) // Tạo file tạm lưu ảnh chụp
                            val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                            capture.takePicture( // Thực hiện chụp ảnh bất đồng bộ bằng CameraX
                                outputOptions,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        isTakingPhoto = false
                                        isTorchEnabled = false
                                        boundCamera?.cameraControl?.enableTorch(false) // Tắt đèn flash sau khi chụp xong
                                        onPhotoCaptured(tempFile) // Gửi file ảnh vừa chụp lên màn hình cha xử lý
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        isTakingPhoto = false
                                        cameraUnavailableMessage = exception.message
                                            ?: "Không thể chụp ảnh, hãy thử lại hoặc chọn ảnh từ thư viện"
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isTakingPhoto) { // Khi đang chụp thì hiện vòng xoay nhỏ thay cho lõi nút trắng
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = Color.White,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(Color.White, SpendlyLavenderLight))
                                )
                        )
                    }
                }

                // Nút chuyển sang nhập khoản chi thủ công
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onManualEntryClick)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Nhập thủ công",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Nhập tay",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable // Vẽ lớp phủ làm tối vùng ngoài, khoét lỗ khung chữ nhật hóa đơn, vẽ 4 góc và tia quét chạy lên xuống
private fun ReceiptViewfinderOverlay(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "receipt_scan_line")
    val lineProgress by infiniteTransition.animateFloat( // Tiến trình tia quét chạy từ 0f -> 1f -> 0f lặp lại
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_progress"
    )

    Canvas( // Dùng Offscreen compositing để BlendMode.Clear khoét trong suốt vùng khung ngắm trên lớp nền mờ
        modifier = modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    ) {
        drawRect(Color.Black.copy(alpha = 0.56f)) // Phủ nền đen mờ 56% toàn màn hình

        val boxWidth = (size.width * 0.78f).coerceAtMost(size.width - 48.dp.toPx()) // Chiều rộng khung ngắm (~78% màn hình)
        val boxHeight = (boxWidth * 1.28f).coerceAtMost(size.height * 0.62f) // Chiều cao khung ngắm theo tỷ lệ hóa đơn dọc
        val left = (size.width - boxWidth) / 2f // Tọa độ cạnh trái khung ngắm
        val top = (size.height - boxHeight) / 2f - 24.dp.toPx() // Tọa độ cạnh trên khung ngắm (nhích lên nhẹ để chừa chỗ nút đáy)
        val cornerRadius = 22.dp.toPx() // Bán kính bo góc khung ngắm

        drawRoundRect( // Khoét trong suốt vùng bên trong khung chữ nhật để nhìn rõ hóa đơn
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(boxWidth, boxHeight),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            blendMode = BlendMode.Clear
        )

        drawRoundRect( // Vẽ đường viền mảnh bao quanh khung ngắm
            color = Color.White.copy(alpha = 0.32f),
            topLeft = Offset(left, top),
            size = Size(boxWidth, boxHeight),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            style = Stroke(width = 1.5.dp.toPx())
        )

        val scanY = top + cornerRadius + (boxHeight - cornerRadius * 2f) * lineProgress // Tính vị trí Y hiện tại của tia quét
        drawLine( // Vẽ đường tia quét ngang chuyển sắc tím - xanh
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, SpendlyLavender, SpendlySky, Color.Transparent)
            ),
            start = Offset(left + 12.dp.toPx(), scanY),
            end = Offset(left + boxWidth - 12.dp.toPx(), scanY),
            strokeWidth = 2.5.dp.toPx()
        )

        // Vẽ 4 góc bo tròn nổi bật ở 4 đỉnh khung chữ nhật
        val cornerLen = 28.dp.toPx()
        val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        val right = left + boxWidth
        val bottom = top + boxHeight

        val tl = Path().apply { // Góc trên trái
            moveTo(left, top + cornerLen)
            lineTo(left, top + cornerRadius)
            arcTo(Rect(left, top, left + cornerRadius * 2, top + cornerRadius * 2), 180f, 90f, false)
            lineTo(left + cornerLen, top)
        }
        val tr = Path().apply { // Góc trên phải
            moveTo(right - cornerLen, top)
            lineTo(right - cornerRadius, top)
            arcTo(Rect(right - cornerRadius * 2, top, right, top + cornerRadius * 2), 270f, 90f, false)
            lineTo(right, top + cornerLen)
        }
        val bl = Path().apply { // Góc dưới trái
            moveTo(left, bottom - cornerLen)
            lineTo(left, bottom - cornerRadius)
            arcTo(Rect(left, bottom - cornerRadius * 2, left + cornerRadius * 2, bottom), 180f, -90f, false)
            lineTo(left + cornerLen, bottom)
        }
        val br = Path().apply { // Góc dưới phải
            moveTo(right - cornerLen, bottom)
            lineTo(right - cornerRadius, bottom)
            arcTo(Rect(right - cornerRadius * 2, bottom - cornerRadius * 2, right, bottom), 90f, -90f, false)
            lineTo(right, bottom - cornerLen)
        }
        listOf(tl, tr, bl, br).forEach { path ->
            drawPath(path = path, color = SpendlyLavenderLight, style = stroke)
        }
    }
}

@Composable // Màn hình chờ khi AI đang phân tích ảnh hóa đơn
private fun ReceiptAnalyzingStep(
    imagePath: String,
    groupName: String,
    onCancelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.spendlyColors
    val hazeState = rememberHazeState()

    Box(modifier = modifier.fillMaxSize()) {
        if (imagePath.isNotBlank()) { // Hiển thị ảnh hóa đơn mờ làm nền phía sau nếu có đường dẫn ảnh
            AsyncImage(
                model = File(imagePath),
                contentDescription = "Ảnh hóa đơn đang quét",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.32f)
            )
        }

        OrganicBackground( // Lớp nền trang trí phủ lên trên ảnh nền
            modifier = Modifier
                .fillMaxSize()
                .alpha(if (imagePath.isNotBlank()) 0.80f else 1f),
            hazeState = hazeState
        )

        Column( // Thẻ trạng thái AI đang đọc hóa đơn nằm giữa màn hình
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                hazeState = hazeState,
                shape = SpendlyShapeTokens.HeroCard,
                contentPadding = PaddingValues(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box( // Vòng tròn gradient chứa vòng xoay loading và icon AI ở giữa
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(SpendlyLavender, SpendlyIndigo, SpendlySky))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(44.dp),
                            color = Color.White,
                            strokeWidth = 3.dp
                        )
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Text( // Tiêu đề đang phân tích
                        text = "FinSprout AI đang đọc hóa đơn...",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text( // Mô tả chi tiết những trường AI đang bóc tách (kèm tên quỹ nếu có)
                        text = if (groupName.isNotBlank()) {
                            "Đang bóc tách tên quán, tổng tiền, ngày chi và các món cho quỹ $groupName"
                        } else {
                            "Đang bóc tách tên quán, tổng tiền, danh mục và chi tiết mặt hàng"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    TextButton(onClick = onCancelClick) { // Nút hủy quá trình quét và quay lại chụp ảnh khác
                        Text(
                            text = "Hủy & chụp ảnh khác",
                            color = colors.deepLavender,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable // Màn hình rà soát và chỉnh sửa thông tin hóa đơn sau khi AI trích xuất
private fun ReceiptReviewStep(
    uiState: ReceiptScannerUiState,
    targetMode: String,
    onBackClick: () -> Unit,
    onTitleChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onCategorySelect: (SpendlyCategory) -> Unit,
    onPayerSelect: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onRetakeClick: () -> Unit,
    onContinueClick: () -> Unit,
    onQuickSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.spendlyColors
    val hazeState = rememberHazeState()
    var showFullImagePreview by remember { mutableStateOf(false) } // Điều khiển bật/tắt dialog xem ảnh hóa đơn phóng to

    val scanned = uiState.scannedResult // Kết quả thô/đã phân tích từ AI (nếu có)
    val confidence = scanned?.confidence ?: ReceiptConfidence.MEDIUM // Mức độ tin cậy của kết quả AI
    val amountPreview = if (uiState.parsedAmount > 0L) { // Hiển thị tổng tiền đã parse ra VNĐ
        FintechAlgorithm.formatVnd(uiState.parsedAmount)
    } else {
        "0 đ"
    }

    Box(modifier = modifier.fillMaxSize()) {
        OrganicBackground(
            modifier = Modifier.fillMaxSize(),
            hazeState = hazeState
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding() // Đẩy nội dung lên khi bàn phím mở để không che ô nhập
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Thanh tiêu đề trên cùng: nút quay lại, tiêu đề "Kiểm tra hóa đơn AI" + tên quỹ, nút "Chụp lại"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = colors.textPrimary
                        )
                    }
                    Column {
                        Text(
                            text = "Kiểm tra hóa đơn AI",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        if (uiState.groupName.isNotBlank()) {
                            Text(
                                text = "Quỹ: ${uiState.groupName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                TextButton(onClick = onRetakeClick) { // Nút chụp lại hóa đơn khác
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = colors.deepLavender,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Chụp lại", color = colors.deepLavender, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column( // Vùng nội dung cuộn dọc gồm ảnh+độ tin cậy, danh sách món, form sửa và thông báo lỗi
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Thẻ hiển thị ảnh thu nhỏ (bấm xem lớn), mức độ tin cậy, số tiền, ngày hóa đơn và cảnh báo (nếu có)
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    hazeState = hazeState,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (uiState.capturedImagePath.isNotBlank() && File(uiState.capturedImagePath).exists()) {
                            Box(
                                modifier = Modifier
                                    .size(width = 76.dp, height = 96.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, colors.divider, RoundedCornerShape(14.dp))
                                    .clickable { showFullImagePreview = true } // Mở ảnh hóa đơn toàn màn hình
                            ) {
                                AsyncImage(
                                    model = File(uiState.capturedImagePath),
                                    contentDescription = "Ảnh hóa đơn vừa chụp",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box( // Icon kính lúp nhỏ ở góc ảnh báo hiệu có thể phóng to
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(4.dp)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ZoomIn,
                                        contentDescription = "Phóng to",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        Column( // Cột thông tin tổng quan bên cạnh ảnh
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ConfidenceBadge(confidence = confidence) // Nhãn mức độ tin cậy AI
                            Text( // Số tiền tổng hợp định dạng VNĐ
                                text = amountPreview,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.deepLavender
                            )
                            Text( // Ngày lập hóa đơn định dạng dd/MM/yyyy
                                text = "Ngày hóa đơn: ${formatReceiptDate(uiState.editableDateMillis)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted
                            )
                        }
                    }

                    val warningText = scanned?.warningMessage
                    if (!warningText.isNullOrBlank()) { // Nếu AI có cảnh báo (như ảnh hơi mờ hoặc thiếu dữ liệu) thì hiện khối cảnh báo
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(SpendlyShapeTokens.CardSmall)
                                .background(colors.coralContainer.copy(alpha = 0.65f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = SpendlyCoralDeep,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = warningText,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                // Danh sách các món/mặt hàng trích xuất được từ hóa đơn (tối đa 8 dòng đầu)
                if (scanned != null && scanned.items.isNotEmpty()) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        hazeState = hazeState,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Text(
                            text = "Các mục trích xuất (${scanned.items.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        scanned.items.take(8).forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text( // Hiện số lượng nếu > 1 kèm tên món
                                    text = if (item.quantity > 1) "${item.quantity}x ${item.name}" else item.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.amount > 0L) { // Hiện giá món nếu có số tiền > 0
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = FintechAlgorithm.formatVnd(item.amount),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // Form chỉnh sửa tên cửa hàng/nội dung, tổng tiền, danh mục, người trả hóa đơn và ghi chú
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    hazeState = hazeState,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = "Thông tin khoản chi",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField( // Ô sửa tên quán / nội dung chi
                        value = uiState.editableTitle,
                        onValueChange = onTitleChange,
                        label = { Text("Tên cửa hàng / Nội dung chi") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = SpendlyShapeTokens.CardSmall,
                        colors = reviewFieldColors()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField( // Ô sửa tổng tiền thanh toán (bàn phím số)
                        value = uiState.editableAmountText,
                        onValueChange = onAmountChange,
                        label = { Text("Tổng tiền thanh toán (VNĐ)") },
                        suffix = { Text("đ", color = colors.textMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = SpendlyShapeTokens.CardSmall,
                        colors = reviewFieldColors()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text( // Nhóm chip chọn danh mục trong SpendlyCategory
                        text = "Danh mục",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpendlyCategory.entries.forEach { category ->
                            val selected = category == uiState.editableCategory
                            SelectableReviewChip(
                                label = category.label,
                                selected = selected,
                                onClick = { onCategorySelect(category) }
                            )
                        }
                    }

                    if (uiState.members.isNotEmpty()) { // Nhóm chip chọn người trả hóa đơn nếu có danh sách thành viên nhóm
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Người trả hóa đơn",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.members.forEach { member ->
                                SelectableReviewChip(
                                    label = member.displayName,
                                    selected = member.userId == uiState.editablePayerId,
                                    onClick = { onPayerSelect(member.userId) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField( // Ô sửa ghi chú và chi tiết món
                        value = uiState.editableDescription,
                        onValueChange = onDescriptionChange,
                        label = { Text("Ghi chú & chi tiết món") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        shape = SpendlyShapeTokens.CardSmall,
                        colors = reviewFieldColors()
                    )
                }

                if (!uiState.errorMessage.isNullOrBlank()) { // Hiển thị thông báo lỗi nếu có
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SpendlyShapeTokens.CardSmall)
                            .background(colors.coralContainer)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = SpendlyCoralDeep,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = SpendlyCoralDeep
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2 nút hành động cố định ở cuối màn hình rà soát
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpendlyButton( // Nút chính: đưa sang Chat hoặc tiếp tục sang bước chia tiền chi tiết
                    text = if (targetMode == "chat") "Đưa vào FinSprout Chat" else "Tiếp tục chia tiền",
                    onClick = onContinueClick,
                    enabled = !uiState.isSaving,
                    trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton( // Nút phụ: lưu và chia đều ngay lập tức (chỉ bật khi đủ tên, số tiền > 0 và không đang lưu)
                    onClick = onQuickSaveClick,
                    enabled = !uiState.isSaving && uiState.parsedAmount > 0L && uiState.editableTitle.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = SpendlyShapeTokens.Pill,
                    border = BorderStroke(1.2.dp, colors.deepLavender.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = colors.deepLavender
                    )
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = colors.deepLavender,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (uiState.isSaving) "Đang lưu vào quỹ..." else "Lưu & Chia đều ngay",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }

    if (showFullImagePreview && uiState.capturedImagePath.isNotBlank()) { // Mở dialog phóng to ảnh hóa đơn khi người dùng bấm vào ảnh
        ReceiptFullImageDialog(
            imagePath = uiState.capturedImagePath,
            onDismiss = { showFullImagePreview = false }
        )
    }
}

@Composable // Màn hình báo lỗi khi không trích xuất được hóa đơn và cung cấp các cách xử lý tiếp theo
private fun ReceiptErrorStep(
    imagePath: String,
    errorMessage: String,
    canRetry: Boolean,
    onBackClick: () -> Unit,
    onRetakeClick: () -> Unit,
    onRetryClick: () -> Unit,
    onPickFromGalleryClick: () -> Unit,
    onManualWithPhotoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.spendlyColors
    val hazeState = rememberHazeState()

    OrganicBackground(
        modifier = modifier.fillMaxSize(),
        hazeState = hazeState
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            IconButton(onClick = onBackClick) { // Nút quay lại ở góc trên trái
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Quay lại",
                    tint = colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                hazeState = hazeState,
                shape = SpendlyShapeTokens.HeroCard,
                contentPadding = PaddingValues(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (imagePath.isNotBlank() && File(imagePath).exists()) { // Hiện ảnh hóa đơn đã chụp nếu có, ngược lại hiện icon lỗi
                        AsyncImage(
                            model = File(imagePath),
                            contentDescription = "Ảnh hóa đơn",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 110.dp, height = 135.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, colors.divider, RoundedCornerShape(16.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(colors.coralContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = SpendlyCoralDeep,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Text(
                        text = "Chưa trích xuất được hóa đơn",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Text( // Nội dung chi tiết nguyên nhân lỗi
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    SpendlyButton( // Nút chụp lại hóa đơn
                        text = "Chụp lại hóa đơn",
                        onClick = onRetakeClick,
                        trailingIcon = Icons.Rounded.CameraAlt,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (canRetry) { // Nút thử phân tích lại với AI nếu ViewModel cho phép retry
                        OutlinedButton(
                            onClick = onRetryClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = SpendlyShapeTokens.Pill,
                            border = BorderStroke(1.2.dp, colors.deepLavender.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = colors.deepLavender,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Thử phân tích lại với AI",
                                color = colors.deepLavender,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (imagePath.isNotBlank() && File(imagePath).exists()) { // Cho phép chuyển sang nhập tay kèm giữ ảnh hóa đơn này
                        SpendlyButton(
                            text = "Tự nhập thông tin kèm ảnh này",
                            onClick = onManualWithPhotoClick,
                            style = SpendlyButtonStyle.SECONDARY_GLASS,
                            trailingIcon = Icons.Rounded.Edit,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row( // Các tùy chọn phụ: chọn ảnh khác từ thư viện hoặc nhập thủ công
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TextButton(
                            onClick = onPickFromGalleryClick,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Chọn ảnh khác", color = colors.textPrimary)
                        }
                        if (imagePath.isBlank() || !File(imagePath).exists()) {
                            TextButton(
                                onClick = onManualWithPhotoClick,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Nhập thủ công", color = colors.deepLavender, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable // Giao diện hướng dẫn khi chưa có quyền Camera và cho phép chọn ảnh từ thư viện hoặc nhập tay
private fun ReceiptCameraPermissionRequiredContent(
    hasRequestedOnce: Boolean,
    onBackClick: () -> Unit,
    onRequestPermissionClick: () -> Unit,
    onOpenSettingsClick: () -> Unit,
    onPickFromGalleryClick: () -> Unit,
    onManualEntryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.spendlyColors
    val hazeState = rememberHazeState()

    OrganicBackground(
        modifier = modifier.fillMaxSize(),
        hazeState = hazeState
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            IconButton(onClick = onBackClick) { // Nút quay lại
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Quay lại",
                    tint = colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                hazeState = hazeState,
                shape = SpendlyShapeTokens.HeroCard,
                contentPadding = PaddingValues(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box( // Icon máy quét trong vòng tròn nền lavender
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(colors.lavenderContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = null,
                            tint = colors.deepLavender,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Text(
                        text = "Cần quyền truy cập Camera",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Spendly dùng Camera để chụp ảnh hóa đơn và nhờ FinSprout AI đọc giúp số tiền, quán ăn & danh mục. Bạn vẫn có thể chọn ảnh có sẵn từ thư viện.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                        textAlign = TextAlign.Center
                    )

                    SpendlyButton( // Nút xin quyền Camera
                        text = if (hasRequestedOnce) "Cấp quyền Camera" else "Cho phép sử dụng Camera",
                        onClick = onRequestPermissionClick,
                        trailingIcon = Icons.Rounded.CameraAlt,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (hasRequestedOnce) { // Nếu đã xin quyền trước đó (có thể người dùng đã chọn "Không hỏi lại"), hiện nút mở Cài đặt ứng dụng
                        SpendlyButton(
                            text = "Mở Cài đặt ứng dụng",
                            onClick = onOpenSettingsClick,
                            style = SpendlyButtonStyle.SECONDARY_GLASS,
                            trailingIcon = Icons.Rounded.Settings,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    SpendlyButton( // Nút chọn ảnh hóa đơn có sẵn từ thư viện
                        text = "Chọn ảnh hóa đơn từ Thư viện",
                        onClick = onPickFromGalleryClick,
                        style = SpendlyButtonStyle.SECONDARY_GLASS,
                        trailingIcon = Icons.Rounded.PhotoLibrary,
                        modifier = Modifier.fillMaxWidth()
                    )

                    TextButton(onClick = onManualEntryClick) { // Nút chuyển sang nhập khoản chi thủ công
                        Text(
                            text = "Nhập khoản chi thủ công",
                            color = colors.deepLavender,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable // Huy hiệu hiển thị mức độ tin cậy của kết quả AI (HIGH / MEDIUM / LOW)
private fun ConfidenceBadge(confidence: ReceiptConfidence) {
    val colors = MaterialTheme.spendlyColors
    val (bgColor, textColor) = when (confidence) {
        ReceiptConfidence.HIGH -> colors.mintContainer to colors.mintDeep
        ReceiptConfidence.MEDIUM -> colors.amberContainer to colors.amberDeep
        ReceiptConfidence.LOW -> colors.coralContainer to colors.coralDeep
    }
    Box(
        modifier = Modifier
            .clip(SpendlyShapeTokens.Pill)
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = confidence.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = textColor
        )
    }
}

@Composable // Chip lựa chọn dạng viên thuốc (dùng chọn danh mục hoặc người trả hóa đơn khi rà soát)
private fun SelectableReviewChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.spendlyColors
    Row(
        modifier = Modifier
            .clip(SpendlyShapeTokens.Pill)
            .background(if (selected) colors.lavenderContainer else colors.surface.copy(alpha = 0.65f))
            .border(
                width = if (selected) 1.2.dp else 0.8.dp,
                color = if (selected) colors.deepLavender else colors.divider,
                shape = SpendlyShapeTokens.Pill
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (selected) { // Chỉ hiện dấu tích khi chip đang được chọn
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = colors.deepLavender,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) colors.onLavenderContainer else colors.textPrimary
        )
    }
}

@Composable // Nút icon tròn nổi trên nền tối/camera
private fun CircleOverlayIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.48f))
            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable // Hộp thoại xem ảnh hóa đơn phóng to toàn màn hình; bấm vào nền hoặc nút X để đóng
fun ReceiptFullImageDialog(
    imagePath: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .clickable(onClick = onDismiss)
        ) {
            AsyncImage(
                model = File(imagePath),
                contentDescription = "Ảnh hóa đơn toàn màn hình",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Đóng",
                    tint = Color.White
                )
            }
        }
    }
}

@Composable // Bộ màu chuẩn cho các ô OutlinedTextField ở màn hình rà soát hóa đơn
private fun reviewFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.spendlyColors.primaryLavender,
    unfocusedBorderColor = MaterialTheme.spendlyColors.divider,
    focusedLabelColor = MaterialTheme.spendlyColors.deepLavender,
    unfocusedLabelColor = MaterialTheme.spendlyColors.textMuted,
    focusedTextColor = MaterialTheme.spendlyColors.textPrimary,
    unfocusedTextColor = MaterialTheme.spendlyColors.textPrimary
)

private fun formatReceiptDate(millis: Long): String { // Định dạng mốc thời gian hóa đơn sang dd/MM/yyyy theo chuẩn Việt Nam
    return SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("vi-VN")).format(Date(millis))
}

private fun Context.hasReceiptCameraPermission(): Boolean { // Kiểm tra ứng dụng đã được cấp quyền CAMERA hay chưa
    return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
}

// Mở trang Cài đặt chi tiết của ứng dụng để người dùng cấp lại quyền
private fun Context.openReceiptAppPermissionSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    startActivity(intent)
}

// Xem trước màn hình rà soát hóa đơn trong Android Studio
@Preview(showBackground = true, widthDp = 412, heightDp = 820)
@Composable
private fun ReceiptReviewPreview() {
    SpendlyTheme {
        ReceiptReviewStep(
            uiState = ReceiptScannerUiState(
                step = ReceiptScanStep.REVIEW,
                groupName = "Quỹ Chi Tiêu Nhóm 08",
                editableTitle = "Highlands Coffee - Nguyễn Huệ",
                editableAmountText = "245000",
                editableCategory = SpendlyCategory.FOOD,
                editableDescription = "Chi tiết hóa đơn: 2x Trà sen vàng (98.000 đ), 1x Phin sữa đá (49.000 đ)",
                scannedResult = ScannedReceiptResult(
                    title = "Highlands Coffee - Nguyễn Huệ",
                    totalAmount = 245000L,
                    category = SpendlyCategory.FOOD,
                    confidence = ReceiptConfidence.HIGH,
                    items = listOf(
                        ReceiptLineItem("Trà sen vàng", 2, 98000L),
                        ReceiptLineItem("Phin sữa đá", 1, 49000L)
                    )
                )
            ),
            targetMode = "new_expense",
            onBackClick = {},
            onTitleChange = {},
            onAmountChange = {},
            onCategorySelect = {},
            onPayerSelect = {},
            onDescriptionChange = {},
            onRetakeClick = {},
            onContinueClick = {},
            onQuickSaveClick = {}
        )
    }
}
