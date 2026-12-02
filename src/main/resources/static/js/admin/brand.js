app.controller("brand-ctrl", function($scope, $http){
	$scope.items = [];
	$scope.form = {};

	$http.get("/rest/brands/count").then(resp => {
		$scope.items = resp.data;
	})

	$scope.create = function() {
		var item = angular.copy($scope.form);

		$http.post('/rest/brands', item).then(resp => {
			$scope.items.push([resp.data, 0]);
			$scope.reset();
			alert("Create successfully!")
		}).catch(error => {
			alert("Error! Please try again");
			console.log("Error :", error);
		})
	}

    $scope.delete = function(id, name) {
        if (!confirm("Bạn có chắc muốn xóa thương hiệu '" + name + "'?")) return;
        $http.delete("/rest/brands/" + id).then(resp => {
            alert("Xóa thương hiệu thành công!");
            $http.get("/rest/brands/count").then(r => {
                $scope.items = r.data;
                if ($scope.pager.page >= $scope.pager.count) $scope.pager.page = Math.max($scope.pager.count - 1, 0);
            });
        }).catch(error => {
            alert((error.data && error.data.message) ? error.data.message : "Không thể xóa thương hiệu này!");
        });
    };

	$scope.reset = function() {
		$scope.form = {}
	}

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
			this.page = this.count - 1;
		}
	}
})
