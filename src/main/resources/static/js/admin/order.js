app.controller("order-ctrl", function ($scope, $http) {
	$scope.items = [];
	$scope.form = {};
	$scope.detail = [];
	$scope.stats = [];
	$scope.filter = { startDate: null, endDate: null, orderType: "" };
	$scope.status = [
		'Đã đặt',
		'Đã xác nhận',
		'Đang giao',
		'Hoàn thành',
		'Đã hủy'
	]; $scope.showDetail = false;
	$scope.message = "";
	$scope.success = true;

	// Các trạng thái bị KHÓA HOÀN TOÀN (không được sửa nữa)
	$scope.lockedStatuses = ['Hoàn thành', 'Đã hủy'];

	// Trạng thái chỉ được chuyển 1 chiều
	$scope.isLockedStatus = function (status) {
		return status === 'Hoàn thành' || status === 'Đã hủy';
	};

	// Lấy danh sách trạng thái CHO PHÉP chuyển đến (tùy theo trạng thái hiện tại)
	$scope.getAllowedStatuses = function (currentStatus) {
		switch (currentStatus) {
			case 'Đã đặt':
				return ['Đã đặt', 'Đã xác nhận', 'Đã hủy'];

			case 'Đã xác nhận':
				return ['Đã xác nhận', 'Đang giao', 'Đã hủy'];

			case 'Đang giao':
				return ['Đang giao', 'Hoàn thành'];

			case 'Hoàn thành':
			case 'Đã hủy':
				return [currentStatus];

			default:
				return [currentStatus];
		}
	};

	// Lấy class màu đẹp cho trạng thái
	$scope.getStatusClass = function (status) {
		return {
			'badge bg-secondary': status === 'Đã đặt',      // Xám
			'badge bg-primary': status === 'Đã xác nhận', // Xanh dương
			'badge bg-info': status === 'Đang giao',   // Xanh nhạt
			'badge bg-success': status === 'Hoàn thành',  // Xanh lá
			'badge bg-danger': status === 'Đã hủy'       // Đỏ
		};
	};


	// Tải danh sách đơn hàng
	$scope.loadOrders = function () {
		$http.get("/rest/orders/all").then(resp => {
			$scope.items = resp.data;

			// LƯU trạng thái gốc
			$scope.items.forEach(item => {
				item._oldStatus = item.status;
				// Ưu tiên giá trị từ database, nếu đơn cũ thì dùng fallback
				if (!item.orderType) {
					if (item.province && item.province.trim().length > 0) {
						item.orderType = "Bán Online";
					} else if (item.status === 'Đã đặt' || item.status === 'Đã xác nhận') {
						item.orderType = "Bán Online";
					} else {
						item.orderType = "Tại quầy";
					}
				}
			});
		}).catch(error => {
			$scope.message = "Lỗi khi tải danh sách đơn hàng!";
			$scope.success = false;
			console.log("Error:", error);
		});
	};

	// Tải thống kê trạng thái
	$scope.loadStats = function () {
		$http.get("/rest/orders/stats/status").then(resp => {
			$scope.stats = resp.data;
		}).catch(error => {
			$scope.message = "Lỗi khi tải thống kê trạng thái!";
			$scope.success = false;
			console.log("Error:", error);
		});
	};

	// Tìm đơn hàng theo ID
	$scope.findOrder = function () {
		if (!$scope.searchId) {
			$scope.loadOrders(); // Nếu không có ID, tải toàn bộ đơn hàng
			return;
		}
		$http.get(`/rest/orders/findId?id=${$scope.searchId}`).then(resp => {
			$scope.items = Array.isArray(resp.data) ? resp.data : [resp.data];
		}).catch(error => {
			$scope.message = "Không tìm thấy đơn hàng!";
			$scope.success = false;
			console.log("Error:", error);
		});
	};

	// Lọc đơn hàng theo thời gian
	$scope.filterByDate = function () {
		if (!$scope.filter.startDate || !$scope.filter.endDate) {
			$scope.message = "Vui lòng chọn đầy đủ ngày bắt đầu và kết thúc!";
			$scope.success = false;
			return;
		}
		const params = {
			startDate: $scope.filter.startDate.toISOString().split('T')[0],
			endDate: $scope.filter.endDate.toISOString().split('T')[0]
		};
		$http.get("/rest/orders/filter", { params }).then(resp => {
			$scope.items = resp.data;
			$scope.pager.page = 0; // Reset trang về 0 khi lọc
			$scope.message = "Lọc đơn hàng thành công!";
			$scope.success = true;
		}).catch(error => {
			$scope.message = "Lỗi khi lọc đơn hàng theo thời gian!";
			$scope.success = false;
			console.log("Error:", error);
		});
	};

	// Xóa bộ lọc thời gian
	$scope.resetFilter = function () {
		$scope.filter = { startDate: null, endDate: null, orderType: "" };
		$scope.loadOrders();
		$scope.message = "";
	};

	// Cập nhật trạng thái đơn hàng
	// Cập nhật trạng thái đơn hàng
	$scope.updateStatus = function (item) {
		if ($scope.isLockedStatus(item._oldStatus)) {
			alert("Đơn hàng này đã kết thúc, không thể thay đổi trạng thái!");
			item.status = item._oldStatus; // rollback
			return;
		}

		$http.put("/rest/orders/update", item).then(resp => {
			$scope.message = "Cập nhật trạng thái thành công!";
			$scope.success = true;
			$scope.loadOrders();
			$scope.loadStats(); // Cập nhật lại các con số thống kê trên card
		}).catch(error => {
			$scope.message = "Lỗi khi cập nhật trạng thái!";
			$scope.success = false;
			console.log("Error:", error);
		});
	};

	// Xem chi tiết đơn hàng
	$scope.info = function (item) {
		$http.get(`/rest/orders/detail?id=${item.id}`).then(resp => {
			$scope.detail = resp.data;
			$scope.showDetail = true;
		}).catch(error => {
			$scope.message = "Lỗi khi tải chi tiết đơn hàng!";
			$scope.success = false;
			console.log("Error:", error);
		});
	};

	// Đóng modal chi tiết
	$scope.closeDetail = function () {
		$scope.showDetail = false;
	};

	// Lọc theo loại đơn
	$scope.getFilteredItems = function () {
		if (!$scope.filter || !$scope.filter.orderType) return $scope.items;
		return $scope.items.filter(item => item.orderType === $scope.filter.orderType);
	};

	// Phân trang
	$scope.pager = {
		page: 0,
		size: 10,
		get items() {
			let filtered = $scope.getFilteredItems();
			var start = this.page * this.size;
			return filtered.slice(start, start + this.size);
		},
		get count() {
			let filtered = $scope.getFilteredItems();
			return Math.ceil(1.0 * filtered.length / this.size);
		},
		first() {
			this.page = 0;
		},
		prev() {
			this.page--;
			if (this.page < 0) {
				this.last();
			}
		},
		next() {
			this.page++;
			if (this.page >= this.count) {
				this.first();
			}
		},
		last() {
			this.page = this.count - 1;
		}
	};
	$scope.info = function (item) {
		$scope.currentOrder = item;
		$http.get('/rest/orders/detail/' + item.id).then(resp => {
			$scope.detail = resp.data;
			$scope.showDetail = true;   // bật modal
		});
	};

	$scope.closeDetail = function () {
		$scope.showDetail = false;
	};

	// Khởi tạo
	$scope.loadOrders();
	$scope.loadStats();
});