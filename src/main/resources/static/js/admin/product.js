app.controller("product-ctrl", function ($scope, $http, $q) {
    // --- Khởi tạo UI JQuery ---
    const listBtn = $('#admin-list-product');
    const createBtn = $('#admin-create-product');
    const listTab = $('#admin-list-product-tab');
    const createTab = $('#admin-create-product-tab');
    //const modalConfirm = $('#confirm');

    // Sự kiện chuyển Tab
    $('.product-button button').on('click', function () {
        $('.product-button button').removeClass('active');
        $(this).addClass('active');
        $('.tab-content').removeClass('active-tab');
        $(`#${this.id}-tab`).addClass('active-tab');
    });

    // Modal xóa
    //$('.btn-delete-product').on('click', () => modalConfirm.show());
    //('.cancel-delete-btn').on('click', () => modalConfirm.hide());

    // --- Khởi tạo dữ liệu ---
    $scope.items = [];
    $scope.cates = [];
    $scope.brands = [];
    $scope.colors = [];
    $scope.form = {};
    $scope.productSizes = [];
    $scope.isLoading = false;

    // Tạo danh sách biến thể mặc định (1 dòng trống)
    $scope.initializeProductSize = function () {
        $scope.productSizes = [{
            id: null,
            size: '',
            color: { id: null },
            price: 0,
            quantity: 0,
            product: { id: null }
        }];
    };

    $scope.addVariant = function () {
        $scope.productSizes.push({
            id: null,
            size: '',
            color: { id: null },
            price: 0,
            quantity: 0,
            product: { id: null }
        });
    };

    $scope.removeVariant = function (index) {
        if ($scope.productSizes.length > 1) {
            $scope.productSizes.splice(index, 1);
        }
    };

    $scope.initializeForm = function () {
        $scope.form = {
            id: null,
            createDate: new Date(),
            image: "upload.png",
            image1: "upload.png",
            image2: "upload.png",
            image3: "upload.png",
            available: true,
            price: null,
            category: { id: null },
            brand: { id: null },
            color: { id: null },
            discountRate: 0,
            discountRateUI: 0,
            description: "",
            name: ""
        };
    };

    $scope.initialize = function () {
        $scope.initializeForm();
        $scope.initializeProductSize();

        // Load dữ liệu ban đầu
        $http.get("/rest/products").then(resp => {
            $scope.items = resp.data.content || resp.data;
            // Xếp cứng phía frontend để luôn đảm bảo id to nhất (mới nhất) lên đầu
            if ($scope.items && $scope.items.length > 0) {
                $scope.items.sort((a, b) => b.id - a.id);
            }
            $scope.items.forEach(item => {
                if (item.createDate) {
                    item.createDate = new Date(item.createDate);
                }
            });
            console.log("Loaded products:", $scope.items);
        }).catch(err => {
            console.error("Lỗi khi tải danh sách sản phẩm:", err);
            alert("Không thể tải danh sách sản phẩm!");
        });

        $q.all([
            $http.get("/rest/categories"),
            $http.get("/rest/brands"),
            $http.get("/rest/colors")
        ]).then(responses => {
            $scope.cates = responses[0].data;
            $scope.brands = responses[1].data;
            $scope.colors = responses[2].data;
            console.log("Loaded categories:", $scope.cates);
            console.log("Loaded brands:", $scope.brands);
            console.log("Loaded colors:", $scope.colors);
        }).catch(err => {
            console.error("Lỗi khi tải dữ liệu dropdown:", err);
        });
    };

    $scope.initialize();

    // --- Validation Helper ---
    $scope.validateForm = function () {
        // Kiểm tra tên sản phẩm
        if (!$scope.form.name || $scope.form.name.trim() === "") {
            alert("Vui lòng nhập tên sản phẩm!");
            return false;
        }

        // Kiểm tra đã chọn category
        if (!$scope.form.category || !$scope.form.category.id) {
            alert("Vui lòng chọn danh mục!");
            return false;
        }

        // Kiểm tra đã chọn brand
        if (!$scope.form.brand || !$scope.form.brand.id) {
            alert("Vui lòng chọn thương hiệu!");
            return false;
        }

        // Kiểm tra available
        if ($scope.form.available === null || $scope.form.available === undefined) {
            alert("Vui lòng chọn trạng thái!");
            return false;
        }

        // Kiểm tra giá bán
        if ($scope.form.price == null || isNaN($scope.form.price) || $scope.form.price <= 0) {
            alert("Vui lòng nhập giá bán lớn hơn 0!");
            return false;
        }

        // Kiểm tra description
        if (!$scope.form.description || $scope.form.description.trim() === "") {
            alert("Vui lòng nhập mô tả sản phẩm!");
            return false;
        }

        return true;
    };

    // --- Chức năng CRUD ---

    $scope.reset = function () {
        $scope.initializeForm();
        $scope.initializeProductSize();
        // Reset validation form
        if ($scope.productForm) {
            $scope.productForm.$setPristine();
            $scope.productForm.$setUntouched();
        }
        console.log("Form reset:", $scope.form);
    };

    $scope.edit = function (item) {
        console.log("Editing item:", item);

        // Copy toàn bộ thông tin sản phẩm
        $scope.form = {
            id: item.id,
            name: item.name,
            price: item.price,
            description: item.description,
            available: item.available,
            image: item.image || "upload.png",
            image1: item.image1 || "upload.png",
            image2: item.image2 || "upload.png",
            image3: item.image3 || "upload.png",
            createDate: item.createDate ? new Date(item.createDate) : new Date(),
            discountRate: item.discountRate,
            discountRateUI: (item.discountRate || 0) * 100,
            category: { id: item.categoryId },
            brand: { id: item.brandId },
            color: { id: item.colorId }
        };

        console.log("Form after edit:", $scope.form);

        // Reset size trước
        $scope.initializeProductSize();

        // Load sizes của sản phẩm từ API
        $http.get(`/rest/productsize?id=${item.id}`).then(resp => {
            let dbSizes = resp.data;

            $scope.productSizes.forEach(s => {
                let match = dbSizes.find(dbS => dbS.size == s.size && dbS.color && dbS.color.id == s.color.id);
                if (match) {
                    s.id = match.id;
                    s.quantity = match.quantity;
                    s.price = match.price;
                    // ĐẢM BẢO gán đúng object product có ID
                    s.product = { id: item.id };
                } else {
                    // Nếu size này chưa có trong DB, chuẩn bị để tạo mới
                    s.id = null;
                    s.quantity = 0;
                    s.product = { id: item.id };
                }
            });

            // NẾU TỪ API trả về TRỰC TIẾP các biến thể, ghi đè mảng productSizes!
            if (dbSizes && dbSizes.length > 0) {
                $scope.productSizes = dbSizes.map(d => ({
                    id: d.id,
                    size: d.size,
                    color: d.color ? { id: d.color.id } : { id: null },
                    price: d.price || item.price,
                    quantity: d.quantity,
                    product: { id: item.id }
                }));
            }
        });

        // Chuyển tab sang form
        listBtn.removeClass('active');
        createBtn.addClass('active');
        listTab.removeClass('active-tab');
        createTab.addClass('active-tab');
    };


    $scope.create = function () {
        if (!$scope.validateForm()) {
            return; // Nếu trả về false thì dừng lại, không gửi request
        }

        // Đề phòng db/api bắt buộc có id color và price (do ta ẩn 2 trường này bên view)
        if (!$scope.form.color || !$scope.form.color.id) {
            if ($scope.colors && $scope.colors.length > 0) {
                $scope.form.color = { id: $scope.colors[0].id };
            } else {
                $scope.form.color = null;
            }
        }
        if ($scope.form.price === null || $scope.form.price === undefined) {
            $scope.form.price = 0;
        }

        $scope.form.discountRate = ($scope.form.discountRateUI || 0) / 100.0;
        let payload = angular.copy($scope.form);
        delete payload.discountRateUI;

        $scope.isLoading = true; // Hiện loading
        $http.post(`/rest/products`, payload).then(resp => {
            alert("Tạo sản phẩm thành công! Bạn có thể sang tab Biến thể để nhập kho.");
            $scope.initialize();
            $('#admin-list-product').click();
        }).catch(err => {
            console.error(err);
            let message = err.data && err.data.message
                ? err.data.message
                : "Lỗi khi thêm sản phẩm!";
            alert(message);
        }).finally(() => {
            $scope.isLoading = false;
        });
    };


    $scope.update = function () {
        if (!$scope.validateForm()) {
            return;
        }

        if (!$scope.form.color || !$scope.form.color.id) {
            if ($scope.colors && $scope.colors.length > 0) {
                $scope.form.color = { id: $scope.colors[0].id };
            } else {
                $scope.form.color = null;
            }
        }
        if ($scope.form.price === null || $scope.form.price === undefined) {
            $scope.form.price = 0;
        }

        $scope.form.discountRate = ($scope.form.discountRateUI || 0) / 100.0;
        let payload = Object.assign({}, $scope.form);
        delete payload.discountRateUI;

        $scope.isLoading = true;
        $http.put('/rest/products/' + ($scope.form.id || ''), payload).then(resp => {
            try {
                alert("Cập nhật thông tin cơ bản thành công!");
                $scope.initialize();
                $('#admin-list-product').click();
            } catch (e) {
                console.error("Lỗi UI:", e);
            }
        }).catch(err => {
            console.error("Lỗi HTTP:", err);

            let message = err.data && err.data.message
                ? err.data.message
                : "Lỗi khi cập nhật sản phẩm!";
            alert(message);
        }).finally(() => {
            $scope.isLoading = false;
        });
    };



    // 2. Hàm mở modal (Thêm log để kiểm tra)
    $scope.openDeleteModal = function () {
        console.log("Đang mở modal cho sản phẩm:", $scope.form.name);
        $scope.showConfirmModal = true;
    };

    // 3. Hàm đóng modal
    $scope.closeModal = function () {
        $scope.showConfirmModal = false;
    };

    // 4. Hàm xác nhận xóa
    $scope.confirmDelete = function () {
        if (!$scope.form.id) return;

        $scope.isLoading = true;
        let id = $scope.form.id;

        $http.delete(`/rest/products/${id}`).then(resp => {
            let index = $scope.items.findIndex(p => p.id == id);
            if (resp.data && resp.data.softDeleted) {
                // Chỉ bị ẩn: giữ lại trong danh sách, đánh dấu Ngừng bán
                if (index !== -1) $scope.items[index].available = false;
            } else if (index !== -1) {
                $scope.items.splice(index, 1);
            }

            $scope.reset();
            $scope.showConfirmModal = false;
            alert((resp.data && resp.data.message) ? resp.data.message : "Xóa thành công!");
        }).catch(err => {
            console.error("Lỗi xóa:", err);
            $scope.showConfirmModal = false;
            alert((err.data && err.data.message) ? err.data.message
                : "Lỗi: Không thể xóa sản phẩm này (có thể do ràng buộc dữ liệu đơn hàng)");
        }).finally(() => {
            $scope.isLoading = false;
        });
    };


    $scope.imageChanged = function (files, imageName) {
        if (!files || files.length === 0) return;

        let data = new FormData();
        data.append('file', files[0]);

        $http.post('/rest/upload/images', data, {
            transformRequest: angular.identity,
            headers: { 'Content-Type': undefined }
        }).then(resp => {
            $scope.form[imageName] = resp.data.name;
            if (!$scope.$$phase) $scope.$apply();
            console.log(`Image ${imageName} uploaded:`, resp.data.name);
        }).catch(err => {
            console.error("Lỗi upload:", err);
            alert("Lỗi khi tải ảnh lên!");
        });
    };

    $scope.changeDefaultTab = function () {
        listBtn.click();
    };

    // --- Phân trang ---
    // --- PHÂN TRANG CLIENT SIDE ---
    $scope.pager = {
        page: 0, size: 5,
        get items() {
            let start = this.page * this.size;
            return $scope.items.slice(start, start + this.size);
        },
        get count() { return Math.ceil($scope.items.length / this.size); },
        first() { this.page = 0; },
        prev() { if (this.page > 0) this.page--; },
        next() { if (this.page < this.count - 1) this.page++; },
        last() { this.page = this.count - 1; }
    };
});
