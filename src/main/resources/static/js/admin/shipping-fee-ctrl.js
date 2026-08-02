app.controller("shipping-fee-ctrl", function($scope, $http) {
    $scope.fees = [];
    $scope.form = {};
    $scope.provinces = [
        "Tuyên Quang",
        "Lào Cai",
        "Thái Nguyên",
        "Phú Thọ",
        "Bắc Ninh",
        "Hưng Yên",
        "Hải Phòng",
        "Ninh Bình",
        "Quảng Trị",
        "Đà Nẵng",
        "Quảng Ngãi",
        "Gia Lai",
        "Khánh Hòa",
        "Lâm Đồng",
        "Đắk Lắk",
        "Hồ Chí Minh",
        "Đồng Nai",
        "Tây Ninh",
        "Cần Thơ",
        "Vĩnh Long",
        "Đồng Tháp",
        "Cà Mau",
        "An Giang",

        "Hà Nội",
        "Huế",
        "Lai Châu",
        "Điện Biên",
        "Sơn La",
        "Lạng Sơn",
        "Quảng Ninh",
        "Thanh Hóa",
        "Nghệ An",
        "Hà Tĩnh",
        "Cao Bằng",

        "Tỉnh khác"
    ];

    $scope.load = function() {
        $http.get("/api/shipping").then(resp => {
            $scope.fees = resp.data;
        });
    };

    $scope.newFee = function() {
        $scope.form = {
            province: "Hồ Chí Minh",
            district: "",
            fee: 30000,
            freeShipFrom: 300000,
            isActive: true
        };
    };

    $scope.edit = function(fee) {
        $scope.form = angular.copy(fee);
    };

    $scope.save = function() {
        const fee = angular.copy($scope.form);
        const url = fee.id ? `/api/shipping/${fee.id}` : "/api/shipping";
        const method = fee.id ? $http.put : $http.post;

        method(url, fee).then(resp => {
            if (!fee.id) {
                $scope.fees.push(resp.data);
            } else {
                const idx = $scope.fees.findIndex(f => f.id === fee.id);
                $scope.fees[idx] = resp.data;
            }
            alert("Lưu thành công!");
            $("#editModal").modal("hide");
        }).catch(err => {
            alert("Lỗi: " + (err.data?.message || "Không thể lưu"));
        });
    };

    $scope.remove = function(id) {
        if (confirm("Xóa quy tắc này?")) {
            $http.delete(`/api/shipping/${id}`).then(() => {
                $scope.fees = $scope.fees.filter(f => f.id !== id);
                alert("Đã xóa!");
            });
        }
    };

    $scope.load(); // load lần đầu
});