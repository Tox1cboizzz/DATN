app.controller("variant-ctrl", function ($scope, $http) {
    $scope.items = [];
    $scope.variants = [];
    $scope.colors = [];
    $scope.selectedProduct = null;
    $scope.searchText = "";

    $scope.form = {};
    $scope.isEdit = false;
    $scope.showModal = false;

    // Load products & colors
    $scope.initialize = function () {
        $http.get("/rest/products").then(resp => {
            $scope.items = resp.data.content || resp.data;
            if ($scope.items && $scope.items.length > 0) {
                $scope.items.sort((a, b) => b.id - a.id);
            }
        });

        $http.get("/rest/colors").then(resp => {
            $scope.colors = resp.data;
        });
    };

    $scope.initialize();

    // Select product to view variants
    $scope.selectProduct = function (item) {
        $scope.selectedProduct = item;
        $scope.loadVariants(item.id);
    };

    // Load variants of a product
    $scope.loadVariants = function (productId) {
        $http.get(`/rest/productsize?id=${productId}`).then(resp => {
            $scope.variants = resp.data || [];
        }).catch(err => {
            console.error("Lỗi tải biến thể:", err);
            alert("Lỗi khi tải danh sách biến thể!");
        });
    };

    // Back to product list
    $scope.backToList = function () {
        $scope.selectedProduct = null;
        $scope.variants = [];
    };

    // Open modal to add/edit
    $scope.openVariantModal = function (variant) {
        if (variant) {
            $scope.isEdit = true;
            $scope.form = angular.copy(variant);
            if (!$scope.form.color) {
                $scope.form.color = {};
            }
        } else {
            $scope.isEdit = false;
            $scope.form = {
                id: null,
                size: "",
                color: { id: null },
                quantity: 1,
                product: { id: $scope.selectedProduct.id }
            };
        }
        $scope.showModal = true;
    };

    $scope.closeVariantModal = function () {
        $scope.showModal = false;
    };

    // Save variant
    $scope.saveVariant = function () {
        if (!$scope.form.size || $scope.form.size.trim() === "") {
            return alert("Vui lòng nhập kích thước!");
        }
        if (!$scope.form.color || !$scope.form.color.id) {
            return alert("Vui lòng chọn màu sắc cho biến thể!");
        }
        if ($scope.form.quantity == null || $scope.form.quantity < 0) {
            return alert("Tồn kho phải là số không âm!");
        }

        if ($scope.isEdit) {
            $http.put('/rest/productsize/update', $scope.form).then(resp => {
                alert("Cập nhật biến thể thành công!");
                $scope.loadVariants($scope.selectedProduct.id);
                $scope.showModal = false;
            }).catch(err => {
                console.error(err);
                alert("Lỗi khi cập nhật!");
            });
        } else {
            $http.post('/rest/productsize', $scope.form).then(resp => {
                alert("Thêm mới biến thể thành công!");
                $scope.loadVariants($scope.selectedProduct.id);
                $scope.showModal = false;
            }).catch(err => {
                console.error(err);
                alert("Lỗi khi thêm mới!");
            });
        }
    };

    // Delete variant
    $scope.deleteVariant = function (v) {
        var label = (v.color && v.color.name ? v.color.name + " - " : "") + v.size;
        if (!confirm("Bạn có chắc muốn xóa biến thể '" + label + "'? Hành động này không thể hoàn tác!")) {
            return;
        }

        $http.delete(`/rest/productsize/delete/${v.id}`).then(resp => {
            alert("Xóa biến thể thành công!");
            $scope.loadVariants($scope.selectedProduct.id);
        }).catch(err => {
            console.error(err);
            var msg = (err.data && err.data.message) ? err.data.message
                : (typeof err.data === "string" && err.data ? err.data : "Không thể xóa biến thể này!");
            alert(msg);
        });
    };
});
