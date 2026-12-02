// Quản lý voucher JavaScript
let appliedVoucher = null;
let originalTotal = 0;
let currentShippingFee = 0;
let currentDiscount = 0;



// Hàm hiển thị thông báo toast cho trang giỏ hàng
function showToast(message, type = 'info', duration = 4000) {
    // Đảm bảo container toast tồn tại
    let toastContainer = document.getElementById('toast-container');
    if (!toastContainer) {
        initializeToastContainer();
        toastContainer = document.getElementById('toast-container');
    }

    if (!toastContainer) {
        console.error('Cannot create toast container');
        return;
    }

    const toast = document.createElement('div');
    toast.className = `toast ${type}`;

    // Ánh xạ icon
    const icons = {
        success: 'fa-check-circle',
        error: 'fa-exclamation-circle',
        warning: 'fa-exclamation-triangle',
        info: 'fa-info-circle'
    };

    const icon = icons[type] || icons.info;

    toast.innerHTML = `
		<i class="fa-solid ${icon} toast-icon"></i>
		<div class="toast-content">${message}</div>
		<button class="toast-close" onclick="this.parentElement.remove()">
			<i class="fa-solid fa-times"></i>
		</button>
	`;

    toastContainer.appendChild(toast);

    // Tự động xóa sau thời gian chỉ định
    setTimeout(() => {
        toast.classList.add('hiding');
        setTimeout(() => {
            if (toast.parentElement) {
                toast.remove();
            }
        }, 300);
    }, duration);

    return toast;
}

// Khởi tạo voucher khi trang tải
document.addEventListener('DOMContentLoaded', function () {
    // Khởi tạo container toast - thêm vào body sau khi trang tải
    initializeToastContainer();

    // Kiểm tra xem có mã voucher đang chờ từ nút "Sử dụng ngay" không
    const pendingVoucherCode = sessionStorage.getItem('pendingVoucherCode');
    if (pendingVoucherCode) {
        const voucherInput = document.getElementById('voucher-code');
        if (voucherInput) {
            voucherInput.value = pendingVoucherCode;
            // Xóa mã voucher đang chờ
            sessionStorage.removeItem('pendingVoucherCode');
            // Tự động áp dụng voucher sau một khoảng thời gian ngắn
            setTimeout(() => {
                applyVoucher();
            }, 300);
        }
    }
    // Lấy phí ship hiện tại (nếu đã chọn tỉnh thành)
    const shippingEl = document.getElementById('shipping-amount');
    if (shippingEl) {
        const shipText = shippingEl.textContent.trim();
        if (shipText && !shipText.includes('Chưa chọn') && !shipText.includes('Miễn phí')) {
            currentShippingFee = parseFloat(shipText.replace(/[^\d]/g, '')) || 0;
        }
    }

    // Lấy tổng ban đầu từ trang (đây là tổng phụ trước khi giảm giá)
    const subtotalElement = document.getElementById('subtotal-amount');
    if (subtotalElement) {
        const subtotalText = subtotalElement.textContent.trim();
        originalTotal = parseFloat(subtotalText.replace(/[^\d]/g, '')) || 0;
    } else {
        // Dùng tổng nếu không có tổng phụ
        const totalElement = document.getElementById('total-amount');
        if (totalElement) {
            const totalText = totalElement.textContent.trim();
            originalTotal = parseFloat(totalText.replace(/[^\d]/g, '')) || 0;
        }
    }

    // Cho phép nhấn Enter để áp dụng voucher
    const voucherInput = document.getElementById('voucher-code');
    if (voucherInput) {
        voucherInput.addEventListener('keypress', function (e) {
            if (e.key === 'Enter') {
                e.preventDefault();
                applyVoucher();
            }
        });
    }
    setTimeout(() => {
        if (document.getElementById('province')?.value) {
            calculateAll(); // Nếu đã chọn tỉnh từ trước (F5 trang)
        }
        autoApplyBestVoucher(); // Tự động áp dụng mã giảm giá tốt nhất
    }, 500);

});

/**
 * Tự động áp dụng mã voucher tốt nhất cho người dùng
 */
async function autoApplyBestVoucher() {
    if (appliedVoucher) return; // Đã áp voucher thì bỏ qua
    const voucherInput = document.getElementById('voucher-code');
    if (voucherInput && voucherInput.value) return; // Nếu khách tự chọn mã thì bỏ qua

    const subtotalElement = document.getElementById('subtotal-amount');
    let currentTotal = parseFloat(subtotalElement?.textContent.replace(/[^\d]/g, '')) || 0;
    if (currentTotal === 0) currentTotal = originalTotal || getCurrentTotal();

    if (currentTotal === 0) return;

    const usernameInput = document.getElementById('username');
    const username = usernameInput ? usernameInput.value : null;

    let url = `/api/vouchers/best?orderAmount=${currentTotal}`;
    if (username && username.trim()) {
        url += `&username=${encodeURIComponent(username.trim())}`;
    }

    try {
        const res = await fetch(url);
        const data = await res.json();
        if (data.success && data.code) {
            document.getElementById('voucher-code').value = data.code;
            await applyVoucher();
            showToast(`Hệ thống đã tự động chọn mã giảm giá tốt nhất cho bạn!`, 'success', 5000);
        }
    } catch (e) {
        console.error("Lỗi tự động tìm voucher", e);
    }
}

// Khởi tạo container toast - đảm bảo nó ở cấp body
function initializeToastContainer() {
    let toastContainer = document.getElementById('toast-container');
    if (!toastContainer) {
        toastContainer = document.createElement('div');
        toastContainer.id = 'toast-container';
        toastContainer.className = 'toast-container';

        // Tìm phần tử body (có thể nằm trong layout)
        const body = document.querySelector('body') || document.body;
        body.appendChild(toastContainer);

        // Áp dụng style inline để ghi đè CSS khác
        toastContainer.style.cssText = `
			position: fixed !important;
			top: 80px !important;
			right: 20px !important;
			left: auto !important;
			bottom: auto !important;
			z-index: 99999 !important;
			display: flex !important;
			flex-direction: column !important;
			gap: 10px !important;
			width: auto !important;
			max-width: 500px !important;
			min-width: 300px !important;
			margin: 0 !important;
			padding: 0 !important;
			pointer-events: none !important;
			transform: none !important;
			overflow: visible !important;
		`;
    }
}

/**
 * Áp dụng mã voucher
 */
async function applyVoucher() {
    const codeInput = document.getElementById('voucher-code');
    const code = codeInput.value.trim();
    const applyBtn = document.getElementById('apply-voucher-btn');
    const messageDiv = document.getElementById('voucher-message');
    const voucherInfoDiv = document.getElementById('voucher-info');

    if (!code) {
        showVoucherMessage('Vui lòng nhập mã giảm giá', 'error');
        return;
    }

    // Kiểm tra xem đã có voucher được áp dụng chưa
    const hasExistingVoucher = appliedVoucher !== null;
    const existingVoucherCode = appliedVoucher ? appliedVoucher.code : null;

    // Nếu đang cố áp dụng cùng một voucher, hiển thị thông báo
    if (hasExistingVoucher && existingVoucherCode && existingVoucherCode.toUpperCase() === code.toUpperCase()) {
        showVoucherMessage('Mã giảm giá này đã được áp dụng', 'error');
        showToast('Mã giảm giá này đã được áp dụng', 'warning', 3000);
        return;
    }

    // Vô hiệu hóa nút trong quá trình gửi yêu cầu
    applyBtn.disabled = true;
    applyBtn.textContent = 'Đang kiểm tra...';
    messageDiv.innerHTML = '';

    try {
        // Lấy tổng phụ ban đầu (trước khi giảm giá) - không phải tổng hiện tại
        const subtotalElement = document.getElementById('subtotal-amount');
        let currentTotal = parseFloat(subtotalElement.textContent.replace(/[^\d]/g, '')) || 0;

        if (subtotalElement) {
            const subtotalText = subtotalElement.textContent.trim();
            currentTotal = parseFloat(subtotalText.replace(/[^\d]/g, '')) || 0;
        }

        // Dùng originalTotal nếu không có tổng phụ
        if (currentTotal === 0) {
            currentTotal = originalTotal || getCurrentTotal();
        }

        // Lấy username nếu có (từ form checkout)
        const usernameInput = document.getElementById('username');
        const username = usernameInput ? usernameInput.value : null;

        // Tạo URL với username nếu có
        let validateUrl = `/api/vouchers/validate?code=${encodeURIComponent(code)}&orderAmount=${currentTotal}`;
        if (username && username.trim()) {
            validateUrl += `&username=${encodeURIComponent(username.trim())}`;
        }

        // Kiểm tra voucher
        const response = await fetch(validateUrl, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            }
        });

        const result = await response.json();

        if (result.valid) {
            // Tạo URL apply với username nếu có
            let applyUrl = `/api/vouchers/apply?code=${encodeURIComponent(code)}&orderAmount=${currentTotal}`;
            if (username && username.trim()) {
                applyUrl += `&username=${encodeURIComponent(username.trim())}`;
            }

            // Áp dụng voucher và lấy số tiền giảm
            const applyResponse = await fetch(applyUrl, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                }
            });

            const applyResult = await applyResponse.json();

            if (applyResult.success) {
                currentDiscount = applyResult.discountAmount;
                // Nếu đang thay thế voucher hiện có, hiển thị thông báo
                if (hasExistingVoucher) {
                    showToast(`Đã thay thế voucher "${existingVoucherCode}" bằng voucher "${code}"`, 'info', 4000);
                }

                appliedVoucher = {
                    code: code,
                    discountAmount: applyResult.discountAmount,
                    discountType: applyResult.discountType,
                    voucherName: applyResult.voucherName || code
                };

                updateVoucherDisplay(applyResult);
                updateTotalPrice(applyResult.originalAmount, applyResult.discountAmount, applyResult.finalAmount);

                // Hiển thị thông báo thành công
                const successMsg = hasExistingVoucher
                    ? `Đã thay thế voucher thành công!`
                    : 'Áp dụng mã giảm giá thành công!';
                showVoucherMessage(successMsg, 'success');
                showToast(successMsg, 'success', 3000);

                // Hiển thị nút xóa và ẩn nút áp dụng
                const removeBtn = document.getElementById('voucher-remove-btn');
                if (removeBtn) {
                    removeBtn.style.display = 'flex';
                }
                applyBtn.style.display = 'none';

                // Đặt các trường ẩn cho form submit
                document.getElementById('voucher-code-value').value = code;
                document.getElementById('discount-amount-value').value = applyResult.discountAmount;
            } else {
                const errorMsg = applyResult.message || 'Không thể áp dụng mã giảm giá';
                showVoucherMessage(errorMsg, 'error');
                showToast(errorMsg, 'error', 5000);
            }
        } else {
            const errorMsg = result.message || 'Mã giảm giá không hợp lệ';

            // Kiểm tra xem có phải lỗi "hết lượt" không và hiển thị toast
            if (errorMsg.includes('hết lượt') || errorMsg.includes('hết lượt sử dụng')) {
                showToast(errorMsg, 'warning', 5000);
            } else if (errorMsg.includes('hết hạn')) {
                showToast(errorMsg, 'warning', 5000);
            } else if (errorMsg.includes('không tồn tại')) {
                showToast(errorMsg, 'error', 5000);
            } else {
                showToast(errorMsg, 'error', 5000);
            }

            showVoucherMessage(errorMsg, 'error');
        }
    } catch (error) {
        console.error('Lỗi khi áp dụng voucher:', error);
        const errorMsg = 'Lỗi kết nối. Vui lòng thử lại sau.';
        showVoucherMessage(errorMsg, 'error');
        showToast(errorMsg, 'error', 5000);
    } finally {
        applyBtn.disabled = false;
        applyBtn.textContent = 'Áp dụng';
        // Đảm bảo nút áp dụng hiển thị khi có lỗi
        applyBtn.style.display = 'block';
    }
}

/**
 * Xóa voucher đã áp dụng
 */
function removeVoucher() {
    appliedVoucher = null;
    currentDiscount = 0;

    // Đặt lại input voucher
    document.getElementById('voucher-code').value = '';
    document.getElementById('voucher-code-value').value = '';
    document.getElementById('discount-amount-value').value = '';

    // Ẩn thông tin voucher
    document.getElementById('voucher-info').style.display = 'none';
    const messageDiv = document.getElementById('voucher-message');
    if (messageDiv) {
        messageDiv.innerHTML = '';
        messageDiv.className = 'voucher-message';
        messageDiv.style.display = 'none';
    }

    // Ẩn nút xóa và hiển thị nút áp dụng
    const removeBtn = document.getElementById('voucher-remove-btn');
    const applyBtn = document.getElementById('apply-voucher-btn');
    if (removeBtn) {
        removeBtn.style.display = 'none';
    }
    if (applyBtn) {
        applyBtn.style.display = 'block';
    }

    // Lấy tổng phụ ban đầu từ phần tử subtotal-amount (trước khi giảm giá)
    const subtotalElement = document.getElementById('subtotal-amount');
    let originalTotal = 0;

    if (subtotalElement) {
        const subtotalText = subtotalElement.textContent.trim();
        originalTotal = parseFloat(subtotalText.replace(/[^\d]/g, '')) || 0;
    } else {
        // Dùng tổng hiện tại nếu không có tổng phụ
        originalTotal = getCurrentTotal();
    }

    // Đặt lại giá - đặt giảm giá = 0 và tổng = tổng phụ
    updateTotalPrice(originalTotal, 0, originalTotal);

    // Đảm bảo hàng giảm giá bị ẩn
    const discountRow = document.getElementById('discount-row');
    if (discountRow) {
        discountRow.style.display = 'none';
    }
    // Tính lại tổng = subtotal + shipping (không giảm giá)
    const realTotal = originalTotal + currentShippingFee;
    document.getElementById('total-amount').textContent = formatCurrency(realTotal);
}



/**
 * Cập nhật hiển thị voucher
 */
function updateVoucherDisplay(voucherData) {
    const voucherInfoDiv = document.getElementById('voucher-info');
    const voucherNameSpan = document.getElementById('voucher-name');

    if (voucherNameSpan) {
        voucherNameSpan.textContent = '';
        voucherNameSpan.textContent = voucherData.voucherName || voucherData.voucherCode || '';
    }

    if (voucherInfoDiv) {
        voucherInfoDiv.style.display = 'block';
    }
}

/**
 * Cập nhật hiển thị tổng tiền
 */
function updateTotalPrice(originalAmount, discountAmount, finalAmount) {
    // Cập nhật subtotal
    const subtotalElement = document.getElementById('subtotal-amount');
    if (subtotalElement) {
        subtotalElement.textContent = formatCurrency(originalAmount);
    }

    // Lưu lại discount để tính lại khi có phí ship thay đổi
    currentDiscount = discountAmount;

    // Cập nhật giảm giá
    const discountRow = document.getElementById('discount-row');
    const discountAmountElement = document.getElementById('discount-amount');
    if (discountRow && discountAmountElement) {
        if (discountAmount > 0) {
            discountRow.style.display = 'block';
            discountAmountElement.textContent = '-' + formatCurrency(discountAmount);
        } else {
            discountRow.style.display = 'none';
        }
    }

    // TÍNH LẠI TỔNG = subtotal - discount + shipping
    const realTotal = originalAmount - discountAmount + currentShippingFee;

    const totalElement = document.getElementById('total-amount');
    if (totalElement) {
        totalElement.textContent = formatCurrency(realTotal);
    }

    // Cập nhật hidden field để backend nhận đúng
    const discountInput = document.getElementById('discount-amount-value');
    if (discountInput) discountInput.value = discountAmount;
}

/**
 * Hiển thị thông báo voucher
 */
function showVoucherMessage(message, type) {
    const messageDiv = document.getElementById('voucher-message');
    messageDiv.className = 'voucher-message ' + type;
    messageDiv.textContent = message;
    messageDiv.style.display = 'block';

    // Tự động ẩn thông báo thành công sau 3 giây
    if (type === 'success') {
        setTimeout(() => {
            messageDiv.style.display = 'none';
        }, 3000);
    }
}

/**
 * Lấy tổng giỏ hàng hiện tại
 */
function getCurrentTotal() {
    const totalElement = document.getElementById('total-amount');
    if (totalElement) {
        const totalText = totalElement.textContent.trim();
        return parseFloat(totalText.replace(/[^\d]/g, '')) || 0;
    }
    return originalTotal || 0;
}

/**
 * Định dạng tiền tệ
 */
function formatCurrency(amount) {
    return new Intl.NumberFormat('vi-VN').format(Math.round(amount)) + ' ₫';
}


function updateShippingFee(newShippingFee) {
    currentShippingFee = parseFloat(newShippingFee) || 0;

    // Lấy Tạm tính (Đã giảm 10-20% từ Backend)
    const subtotalText = document.getElementById('subtotal-amount').textContent;
    const subtotal = parseFloat(subtotalText.replace(/[^\d]/g, '')) || 0;

    // Lấy Voucher (Nếu có)
    const discount = currentDiscount || 0;

    // Tính tổng cuối
    const finalTotal = subtotal - discount + currentShippingFee;

    // Hiển thị ra màn hình
    document.getElementById('total-amount').textContent = formatCurrency(finalTotal);

    // Cập nhật vào hidden input để gửi Form đi chính xác
    document.getElementById('shipping-fee-hidden').value = currentShippingFee;
    document.getElementById('discount-amount-value').value = discount;
}


// Hàm helper để cập nhật field ẩn an toàn
function updateHiddenField(id, value) {
    const el = document.getElementById(id);
    if (el) el.value = value;
}