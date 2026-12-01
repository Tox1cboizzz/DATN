app.controller("color-ctrl", function($scope, $http){
	// Lấy câu thông báo lỗi từ server (JSON {message} hoặc chuỗi thường)
	function getMessage(error, fallback) {
		if (error && error.data) {
			if (typeof error.data === "string") return error.data;
			if (error.data.message) return error.data.message;
		}
		return fallback;
	}

	$scope.items = [];
	$scope.form = {};

	$scope.loadColors = function() {
		$http.get("/rest/colors/count").then(resp => {
			$scope.items = resp.data;
			// Nếu trang hiện tại không còn dữ liệu (vừa xóa hết item ở trang cuối) thì lùi lại
			if ($scope.pager.page >= $scope.pager.count && $scope.pager.page > 0) {
				$scope.pager.page = Math.max($scope.pager.count - 1, 0);
			}
		});
	};
	$scope.loadColors();

	$scope.create = function() {
		// Kiểm tra phía client: bắt buộc nhập tên màu
		var name = ($scope.form.name || "").trim().replace(/\s+/g, " ");
		if (!name) {
			alert("Vui lòng nhập tên màu, không được để trống!");
			return;
		}
		if (name.length > 50) {
			alert("Tên màu tối đa 50 ký tự!");
			return;
		}
		var exists = $scope.items.some(i => i[0].name && i[0].name.trim().toLowerCase() === name.toLowerCase());
		if (exists) {
			alert("Màu '" + name + "' đã tồn tại!");
			return;
		}

		$http.post('/rest/colors', { name: name }).then(resp => {
			$scope.items.push([resp.data, 0]);
			$scope.reset();
			alert("Thêm màu thành công!");
		}).catch(error => {
			// Hiện đúng thông báo lỗi từ server (trống / trùng tên...)
			alert(getMessage(error, "Có lỗi xảy ra, vui lòng thử lại!"));
			console.log("Error :", error);
		});
	};

	$scope.delete = function(id, name) {
		var label = (name && name.trim()) ? "'" + name + "'" : "(chưa đặt tên)";
		if (!confirm("Bạn có chắc muốn xóa màu " + label + "?")) return;

		$http.delete("/rest/colors/" + id).then(resp => {
			alert("Xóa màu thành công!");
			$scope.loadColors();
		}).catch(error => {
			alert(getMessage(error, "Không thể xóa màu này!"));
		});
	};

	$scope.reset = function() {
		$scope.form = {};
	};

	$scope.pager = {
		page: 0,
		size: 8,
		get items() {
			var start = this.page * this.size;
			return $scope.items.slice(start, start + this.size);
		},
		get count() {
			return Math.ceil(1.0 * $scope.items.length / this.size);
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
			this.page = Math.max(this.count - 1, 0);
		}
	};
});
