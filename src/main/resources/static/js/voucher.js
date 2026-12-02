// Các hàm xử lý modal xác nhận
let confirmCallback = null;

function showConfirmModal(message, callback) {
	const modal = document.getElementById('confirm-modal');
	const messageEl = document.getElementById('confirm-message');
	const yesBtn = document.getElementById('confirm-yes-btn');

	if (!modal || !messageEl) return;

	messageEl.textContent = message;
	confirmCallback = callback;

	// Xóa event listener cũ
	const newYesBtn = yesBtn.cloneNode(true);
	yesBtn.parentNode.replaceChild(newYesBtn, yesBtn);

	// Thêm event listener mới
	newYesBtn.addEventListener('click', function() {
		if (confirmCallback) {
			confirmCallback();
			confirmCallback = null;
		}
		closeConfirmModal();
	});

	modal.style.display = 'block';
}

function closeConfirmModal() {
	const modal = document.getElementById('confirm-modal');
	if (modal) {
		modal.style.display = 'none';
		confirmCallback = null;
	}
}

// Đóng modal khi click bên ngoài
window.onclick = function(event) {
	const modal = document.getElementById('confirm-modal');
	if (event.target === modal) {
		closeConfirmModal();
	}
}

// Các hàm hiển thị thông báo toast
function showToast(message, type = 'info', duration = 3000) {
	const toastContainer = document.getElementById('toast-container');
	if (!toastContainer) return;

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

app.controller("voucher-ctrl", function ($scope, $http, $timeout) {
	const voucherButton = $('.voucher-button');
	const voucherTab = $('.tab-content');

	voucherButton.on('click', function (e) {
		const btnTarget = e.target;
		if (btnTarget.matches('button')) {
			$(this).children().removeClass('active');
			$(btnTarget).addClass('active');
		}

		voucherTab.removeClass('active-tab');
		$(`#${btnTarget.id}-tab`).addClass('active-tab');
	});

	// Định nghĩa các biến jQuery cho buttons và tabs
	const listBtn = $('#admin-list-voucher');
	const createBtn = $('#admin-create-voucher');
	const listTab = $('#admin-list-voucher-tab');
	const createTab = $('#admin-create-voucher-tab');

	$scope.items = [];
	$scope.form = {};
	$scope.pager = {
		page: 0,
		size: 10,
		get count() {
			return Math.ceil($scope.items.length / this.size);
		},
		get items() {
			const start = this.page * this.size;
			return $scope.items.slice(start, start + this.size);
		},
		first() {
			this.page = 0;
		},
		prev() {
			if (this.page > 0) this.page--;
		},
		next() {
			if (this.page < this.count - 1) this.page++;
		},
		last() {
			this.page = this.count - 1;
		}
	};

	$scope.initializeForm = function () {
		$scope.form = {
			code: '',
			name: '',
			discountType: '',
			discountValue: null,
			minPurchase: null,
			maxDiscount: null,
			startDate: null,
			endDate: null,
			usageLimit: null,
			usedCount: 0,
			maxUsagePerUser: null,
			status: true,
			vipOnly: false
		};
	};

	$scope.initialize = function () {
		$scope.initializeForm();

		$http.get("/api/vouchers").then(resp => {
			$scope.items = resp.data;

			// Chuyển đổi chuỗi ngày thành đối tượng Date
			// Backend trả về format "YYYY-MM-DD" do @Temporal(TemporalType.DATE)
			$scope.items.forEach(item => {
				if (item.startDate) {
					// Lưu chuỗi gốc để dùng cho edit
					item.startDateString = item.startDate;
					// Parse date string - thêm "T00:00:00" để parse theo local timezone
					item.startDate = new Date(item.startDate + 'T00:00:00');
				}
				if (item.endDate) {
					// Lưu chuỗi gốc để dùng cho edit
					item.endDateString = item.endDate;
					// Parse date string - thêm "T00:00:00" để parse theo local timezone
					item.endDate = new Date(item.endDate + 'T00:00:00');
				}
			});
		}).catch(error => {
			console.log("Error fetching vouchers:", error);
			showToast("Không thể lấy danh sách voucher. Vui lòng kiểm tra lại!", "error");
		});
	};

	$scope.initialize();

	$scope.reset = function () {
		$scope.initializeForm();
	};

	// Hàm chuyển về tab danh sách mặc định
	$scope.changeDefaultTab = function () {
		listBtn.addClass('active');
		createBtn.removeClass('active');
		listTab.addClass('active-tab');
		createTab.removeClass('active-tab');
	};

	$scope.edit = function (item) {
		// Sao chép item vào form
		$scope.form = angular.copy(item);

		// AngularJS với input[type="date"] yêu cầu model phải là Date object
		// Chuyển đổi startDate
		if ($scope.form.startDateString) {
			$scope.form.startDate = new Date($scope.form.startDateString + 'T00:00:00');
		} else if ($scope.form.startDate && !($scope.form.startDate instanceof Date)) {
			$scope.form.startDate = new Date($scope.form.startDate + 'T00:00:00');
		}

		// Chuyển đổi endDate
		if ($scope.form.endDateString) {
			$scope.form.endDate = new Date($scope.form.endDateString + 'T00:00:00');
		} else if ($scope.form.endDate && !($scope.form.endDate instanceof Date)) {
			$scope.form.endDate = new Date($scope.form.endDate + 'T00:00:00');
		}

		// Đảm bảo status được thiết lập đúng
		if ($scope.form.status === undefined || $scope.form.status === null) {
			$scope.form.status = true;
		}

		// Chuyển đổi null/undefined thành giá trị phù hợp cho các trường form
		if (!$scope.form.name) $scope.form.name = '';
		if (!$scope.form.minPurchase) $scope.form.minPurchase = null;
		if (!$scope.form.maxDiscount) $scope.form.maxDiscount = null;
		if (!$scope.form.usageLimit) $scope.form.usageLimit = null;
		if (!$scope.form.maxUsagePerUser) $scope.form.maxUsagePerUser = null;

		// Chuyển sang tab tạo/sửa
		listBtn.removeClass('active');
		createBtn.addClass('active');
		listTab.removeClass('active-tab');
		createTab.addClass('active-tab');
	};

	$scope.create = function () {
		// Kiểm tra dữ liệu
		if (!$scope.form.code || !$scope.form.discountType || !$scope.form.discountValue || !$scope.form.endDate) {
			showToast("Vui lòng điền đầy đủ các trường bắt buộc!", "warning");
			return;
		}

		// Kiểm tra phần trăm giảm giá
		if ($scope.form.discountType === 'PERCENTAGE' &&
			($scope.form.discountValue < 0 || $scope.form.discountValue > 100)) {
			showToast("Giá trị giảm phần trăm phải từ 0 đến 100!", "warning");
			return;
		}

		// Validate ngày bắt đầu phải nhỏ hơn ngày kết thúc
		if ($scope.form.startDate && $scope.form.endDate) {
			const startDate = new Date($scope.form.startDate);
			const endDate = new Date($scope.form.endDate);

			if (startDate >= endDate) {
				showToast("Ngày bắt đầu phải nhỏ hơn ngày kết thúc!", "warning", 4000);
				return;
			}
		}

		// Chuẩn bị dữ liệu
		const data = angular.copy($scope.form);

		// Chuyển đổi chuỗi ngày thành đối tượng Date
		if (data.startDate) {
			data.startDate = new Date(data.startDate);
		}
		if (data.endDate) {
			data.endDate = new Date(data.endDate);
		}

		// Chuyển đổi chuỗi rỗng thành null
		if (data.name === '') data.name = null;
		if (data.minPurchase === '' || data.minPurchase === null) data.minPurchase = null;
		if (data.maxDiscount === '' || data.maxDiscount === null) data.maxDiscount = null;
		if (data.usageLimit === '' || data.usageLimit === null) data.usageLimit = null;
		if (data.maxUsagePerUser === '' || data.maxUsagePerUser === null) data.maxUsagePerUser = null;

		$http.post("/api/vouchers", data).then(resp => {
			showToast("Tạo voucher thành công!", "success");
			// Tải lại danh sách
			$scope.initialize();
			// Đặt lại form
			$scope.reset();
			// Chuyển về tab danh sách
			$scope.changeDefaultTab();
		}).catch(error => {
			console.log("Error creating voucher:", error);
			const errorMsg = error.data?.message || error.data?.error || "Không thể tạo voucher. Vui lòng kiểm tra lại!";
			showToast(errorMsg, "error");
		});
	};

	$scope.update = function () {
		if (!$scope.form.id) {
			showToast("Voucher không tồn tại!", "error");
			return;
		}

		// Kiểm tra dữ liệu
		if (!$scope.form.code || !$scope.form.discountType || !$scope.form.discountValue || !$scope.form.endDate) {
			showToast("Vui lòng điền đầy đủ các trường bắt buộc!", "warning");
			return;
		}

		// Kiểm tra phần trăm giảm giá
		if ($scope.form.discountType === 'PERCENTAGE' &&
			($scope.form.discountValue < 0 || $scope.form.discountValue > 100)) {
			showToast("Giá trị giảm phần trăm phải từ 0 đến 100!", "warning");
			return;
		}

		// Validate ngày bắt đầu phải nhỏ hơn ngày kết thúc
		if ($scope.form.startDate && $scope.form.endDate) {
			const startDate = new Date($scope.form.startDate);
			const endDate = new Date($scope.form.endDate);

			if (startDate >= endDate) {
				showToast("Ngày bắt đầu phải nhỏ hơn ngày kết thúc!", "warning", 4000);
				return;
			}
		}

		// Chuẩn bị dữ liệu
		const data = angular.copy($scope.form);

		// Chuyển đổi chuỗi ngày thành đối tượng Date
		if (data.startDate) {
			data.startDate = new Date(data.startDate);
		}
		if (data.endDate) {
			data.endDate = new Date(data.endDate);
		}

		// Chuyển đổi chuỗi rỗng thành null
		if (data.name === '') data.name = null;
		if (data.minPurchase === '' || data.minPurchase === null) data.minPurchase = null;
		if (data.maxDiscount === '' || data.maxDiscount === null) data.maxDiscount = null;
		if (data.usageLimit === '' || data.usageLimit === null) data.usageLimit = null;
		if (data.maxUsagePerUser === '' || data.maxUsagePerUser === null) data.maxUsagePerUser = null;

		$http.put(`/api/vouchers/${data.id}`, data).then(resp => {
			showToast("Cập nhật voucher thành công!", "success");
			// Tải lại danh sách
			$scope.initialize();
			// Đặt lại form
			$scope.reset();
			// Chuyển về tab danh sách
			$scope.changeDefaultTab();
		}).catch(error => {
			console.log("Error updating voucher:", error);
			const errorMsg = error.data?.message || error.data?.error || "Không thể cập nhật voucher. Vui lòng kiểm tra lại!";
			showToast(errorMsg, "error");
		});
	};

	/**
	 * Chuyển đổi trạng thái voucher (xóa mềm/khôi phục)
	 * Nếu status là true (hoạt động) -> xóa mềm (đặt status = false)
	 * Nếu status là false (không hoạt động) -> khôi phục (đặt status = true)
	 */
	$scope.toggleStatus = function (item) {
		if (!item.id) {
			showToast("Voucher không tồn tại!", "error");
			return;
		}

		const isActive = item.status === true;
		const action = isActive ? "vô hiệu hóa" : "khôi phục";
		const actionMessage = isActive ? "vô hiệu hóa" : "khôi phục";

		// Kiểm tra ngày hết hạn trước khi khôi phục
		if (!isActive && item.endDate) {
			const today = new Date();
			today.setHours(0, 0, 0, 0); // Normalize về đầu ngày

			const endDate = new Date(item.endDate);
			endDate.setHours(0, 0, 0, 0); // Normalize về đầu ngày

			if (endDate < today) {
				const formattedDate = endDate.toLocaleDateString('vi-VN');
				showToast(`Không thể khôi phục voucher đã hết hạn (hết hạn ngày ${formattedDate})`, "error", 5000);
				return;
			}
		}

		// Hiển thị modal xác nhận tùy chỉnh
		showConfirmModal(
			`Bạn có chắc chắn muốn ${actionMessage} voucher "${item.code}"?`,
			function() {
				// Người dùng đã xác nhận, tiến hành hành động
				if (isActive) {
					// Xóa mềm: đặt status = false
					$http.delete(`/api/vouchers/${item.id}`).then(resp => {
						showToast("Đã vô hiệu hóa voucher thành công!", "success");
						$timeout(function() {
							$scope.initialize();
						}, 0);
					}).catch(error => {
						console.log("Error soft deleting voucher:", error);
						const errorMsg = error.data?.message || error.data?.error || "Không thể vô hiệu hóa voucher. Vui lòng kiểm tra lại!";
						showToast(errorMsg, "error");
					});
				} else {
					// Khôi phục: đặt status = true
					$http.post(`/api/vouchers/${item.id}/restore`).then(resp => {
						showToast("Khôi phục voucher thành công!", "success");
						$timeout(function() {
							$scope.initialize();
						}, 0);
					}).catch(error => {
						console.log("Error restoring voucher:", error);
						const errorMsg = error.data?.message || error.data?.error || "Không thể khôi phục voucher. Vui lòng kiểm tra lại!";
						showToast(errorMsg, "error", 5000);
					});
				}
			}
		);
	};

	/**
	 * Gửi mail thông báo voucher VIP cho tất cả khách VIP
	 */
	$scope.notifyVip = function (item) {
		showConfirmModal(
			`Gửi mail thông báo voucher "${item.code}" cho tất cả khách VIP?`,
			function () {
				$http.post(`/vip/notify/${item.id}`).then(resp => {
					showToast(resp.data.message || "Đã gửi thông báo", "success");
				}).catch(error => {
					showToast(error.data?.message || "Không gửi được thông báo", "error");
				});
			}
		);
	};

	/**
	 * Xem chi tiết voucher
	 */
	$scope.viewDetail = function (item) {
		$scope.detailItem = angular.copy(item);
		document.getElementById('detail-modal').style.display = 'block';
	};

	/**
	 * Đóng modal chi tiết
	 */
	$scope.closeDetailModal = function () {
		document.getElementById('detail-modal').style.display = 'none';
	};

	/**
	 * Sửa từ modal chi tiết
	 */
	$scope.editFromDetail = function () {
		$scope.closeDetailModal();
		$scope.edit($scope.detailItem);
	};

	// ==================== ÁP DỤNG VOUCHER Ở GIỎ HÀNG ====================

    let appliedVoucher = null;

    function formatVoucherMoney(amount) {
        return new Intl.NumberFormat('vi-VN').format(Math.round(amount)) + ' ₫';
    }

    function getVoucherSubtotal() {
        // Lấy tạm tính từ dữ liệu Thymeleaf đã render
        const subtotalElement = document.getElementById('subtotal-amount');

        if (typeof subtotalFromJava !== 'undefined' && subtotalFromJava > 0) {
            return Number(subtotalFromJava);
        }

        return Number(
            subtotalElement?.textContent.replace(/[^\d]/g, '') || 0
        );
    }

    function getShippingFee() {
        const shippingElement = document.getElementById('shipping-amount');

        return Number(
            shippingElement?.textContent.replace(/[^\d]/g, '') || 0
        );
    }

    function showVoucherMessage(message, type = 'danger') {
        const messageElement = document.getElementById('voucher-message');

        if (!messageElement) return;

        messageElement.className = `d-block mb-2 text-${type}`;
        messageElement.textContent = message;
    }

    function updateVoucherTotal(discount = 0) {
        const subtotal = getVoucherSubtotal();
        const shipping = getShippingFee();

        const finalTotal = Math.max(0, subtotal + shipping - discount);

        document.getElementById('total-amount').textContent =
            formatVoucherMoney(finalTotal);

        document.getElementById('discount-row').style.display =
            discount > 0 ? 'flex' : 'none';

        document.getElementById('discount-amount').textContent =
            '-' + formatVoucherMoney(discount);

        document.getElementById('discount-amount-value').value = discount;
    }

    window.applyVoucher = async function () {
        const codeInput = document.getElementById('voucher-code');
        const applyButton = document.getElementById('apply-voucher-btn');

        const code = codeInput.value.trim();

        if (!code) {
            showVoucherMessage('Vui lòng nhập mã voucher!');
            return;
        }

        const orderAmount = getVoucherSubtotal();

        if (orderAmount <= 0) {
            showVoucherMessage('Giá trị đơn hàng không hợp lệ!');
            return;
        }

        applyButton.disabled = true;
        applyButton.textContent = 'Đang kiểm tra...';

        try {
            const params = new URLSearchParams();

            params.append('code', code);
            params.append('orderAmount', orderAmount);

            const response = await fetch('/api/vouchers/apply', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded'
                },
                body: params
            });

            const result = await response.json();

            if (!response.ok || !result.success) {
                throw new Error(
                    result.message || result.error || 'Voucher không hợp lệ!'
                );
            }

            appliedVoucher = result;

            // Lưu mã voucher để gửi lên CartController khi đặt hàng
            document.getElementById('voucher-code-value').value =
                result.voucherCode;

            // Hiển thị thông tin voucher
            document.getElementById('voucher-info').classList.remove('d-none');

            document.getElementById('voucher-name').textContent =
                `${result.voucherName || result.voucherCode} - Giảm ${formatVoucherMoney(result.discountAmount)}`;

            document.getElementById('voucher-remove-btn').style.display = 'block';

            showVoucherMessage('Áp dụng voucher thành công!', 'success');

            updateVoucherTotal(result.discountAmount);

        } catch (error) {
            console.error('Lỗi áp dụng voucher:', error);

            showVoucherMessage(error.message || 'Không thể áp dụng voucher!');
        } finally {
            applyButton.disabled = false;
            applyButton.textContent = 'Áp dụng';
        }
    };


    // ==================== HỦY VOUCHER ====================

    window.removeVoucher = function () {
        appliedVoucher = null;

        document.getElementById('voucher-code').value = '';
        document.getElementById('voucher-code-value').value = '';
        document.getElementById('discount-amount-value').value = 0;

        document.getElementById('voucher-info').classList.add('d-none');
        document.getElementById('voucher-remove-btn').style.display = 'none';

        showVoucherMessage('Đã hủy voucher.', 'secondary');

        updateVoucherTotal(0);
    };
});

