app.controller("customer-ctrl", function($scope, $http){
	$scope.items = [];
	$scope.form = {};

	$http.get("/rest/accounts").then(resp => {
		$scope.items = resp.data;
	})

    $scope.delete = function(item) {
        if (!confirm("Bạn có chắc muốn xóa khách hàng " + item.username + "?\nHành động này không thể hoàn tác!")) return;
        $http.delete("/rest/accounts/" + encodeURIComponent(item.username)).then(resp => {
            alert("Xóa khách hàng thành công!");
            $http.get("/rest/accounts").then(r => {
                $scope.items = r.data;
                if ($scope.pager.page >= $scope.pager.count) $scope.pager.page = Math.max($scope.pager.count - 1, 0);
            });
        }).catch(error => {
            alert((error.data && error.data.message) ? error.data.message : "Không thể xóa khách hàng này!");
        });
    };

	$scope.pager = {
		page: 0,
		size: 10,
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
			this.page = this.count - 1;
		}
	}
})