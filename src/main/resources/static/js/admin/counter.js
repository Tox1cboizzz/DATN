app.controller("counter-ctrl", function ($scope, $http, $timeout) {
  console.log("🟢 Counter Controller đã khởi động...");

  // ==============================
  // 🔹 BIẾN KHỞI TẠO
  // ==============================
  $scope.allItems = [];
  $scope.filteredItems = [];
  $scope.searchText = "";
  $scope.moneyGiven = 0;
  $scope.change = 0;

  $scope.form = {
    voucherCode: '',
    moneyGiven: 0
  };

  $scope.voucher = {
    applied: null,        // { code: '...', name: '...' }
    discountAmount: 0
  };

  $scope.customDiscount = 0;

  // Đơn hàng chờ xử lý (pending)
  $scope.pendingOrders = JSON.parse(localStorage.getItem("pendingOrders")) || [];
  $scope.selectedOrder = $scope.pendingOrders[0] || null;
  $scope.cart = { items: $scope.selectedOrder?.items || [] };

  // ==============================
  // 🔹 PHÂN TRANG
  // ==============================
  $scope.pager = {
    page: 0,
    size: 6,
    get totalPages() {
      return Math.ceil(($scope.filteredItems?.length || 0) / this.size);
    },
    get items() {
      const start = this.page * this.size;
      return $scope.filteredItems.slice(start, start + this.size);
    },
    first() { this.page = 0; },
    prev() { if (this.page > 0) this.page--; },
    next() { if (this.page < this.totalPages - 1) this.page++; },
    last() { this.page = this.totalPages - 1; },
  };

  // ==============================
  // 🔹 TẢI DANH SÁCH SẢN PHẨM
  // ==============================
  $http.get("/rest/products").then(resp => {
    const data = resp.data?.content || resp.data;
    $scope.allItems = Array.isArray(data) ? data : [];
    $scope.filteredItems = [...$scope.allItems];
  }).catch(err => {
    console.error("❌ Lỗi khi tải sản phẩm:", err);
  });

  // ==============================
  // 🔹 LOAD SIZE SẢN PHẨM
  // ==============================
  $scope.loadSizes = function (item) {
    if (!item.sizes && item.id) {
      $http.get(`/rest/products/size/${item.id}`).then(resp => {
        item.sizes = resp.data || [];
      }).catch(err => console.error("❌ Lỗi khi load size:", err));
    }
  };

  // ==============================
  // 🔹 QUẢN LÝ ĐƠN HÀNG
  // ==============================
  function saveOrdersToLocal() {
    localStorage.setItem("pendingOrders", JSON.stringify($scope.pendingOrders));
  }

  $scope.createNewOrder = function () {
    const newOrder = {
      id: Date.now(),
      items: [],
      createDate: new Date(),
      status: "pending"
    };
    $scope.pendingOrders.push(newOrder);
    $scope.selectedOrder = newOrder;
    $scope.cart.items = newOrder.items;
    saveOrdersToLocal();
  };

  $scope.selectOrder = function (order) {
    $scope.selectedOrder = order;
    $scope.cart.items = order.items;
  };

  $scope.removePendingOrder = function (orderId) {
    $scope.pendingOrders = $scope.pendingOrders.filter(o => o.id !== orderId);
    if ($scope.selectedOrder?.id === orderId) {
      $scope.selectedOrder = $scope.pendingOrders[0] || null;
      $scope.cart.items = $scope.selectedOrder ? $scope.selectedOrder.items : [];
    }
    saveOrdersToLocal();
  };

  // ==============================
  // 🔹 GIỎ HÀNG
  // ==============================
  $scope.addToCart = function (productId, variantId, quantity) {
    if (!$scope.selectedOrder) return alert("⚠️ Vui lòng tạo hoặc chọn hóa đơn trước!");

    const product = $scope.allItems.find(p => p.id === productId);
    if (!product || !product.sizes) return alert("⚠️ Không tìm thấy sản phẩm hoặc size!");

    const sizeInfo = product.sizes.find(s => s.id === variantId);
    if (!sizeInfo || sizeInfo.quantity < quantity) return alert("⚠️ Hết hàng!");

    // Giảm tồn kho
    sizeInfo.quantity -= quantity;

    // Thêm hoặc cập nhật item trong giỏ
    let existing = $scope.cart.items.find(i => i.id === productId && i.variantId === variantId);
      if (existing) {
          existing.qty += quantity;
          existing.oldQty = existing.qty;
      } else {
          $scope.cart.items.push({
              id: product.id,
              variantId: variantId,
              name: product.name,
              color: sizeInfo.color || product.color,
              image: product.image,
              price: sizeInfo.price != null ? sizeInfo.price : product.price,
              discountRate: product.discountRate || 0,
              size: sizeInfo.size,
              qty: quantity,
              oldQty: quantity
          });
      }

    saveOrdersToLocal();
  };

    $scope.updateItemQty = function (item) {

        if (item.qty <= 0) {
            $scope.removeItemFromCart(item);
            return;
        }

        const product = $scope.allItems.find(p => p.id === item.id);
        if (!product) return;

        const sizeInfo = product.sizes.find(s => s.id === item.variantId);
        if (!sizeInfo) return;

        const diff = item.qty - item.oldQty;

        // tăng số lượng
        if (diff > 0) {

            if (sizeInfo.quantity < diff) {

                alert("⚠️ Không đủ hàng!");

                item.qty = item.oldQty;
                return;
            }

            sizeInfo.quantity -= diff;
        }

        // giảm số lượng
        if (diff < 0) {
            sizeInfo.quantity += Math.abs(diff);
        }

        item.oldQty = item.qty;

        saveOrdersToLocal();
    };

  $scope.removeItemFromCart = function (item) {
    const index = $scope.cart.items.indexOf(item);
    if (index !== -1) {
      $scope.cart.items.splice(index, 1);

      // ✅ Cập nhật lại tồn kho
      const product = $scope.allItems.find(p => p.id === item.id);
      if (product && product.sizes) {
        const sizeInfo = product.sizes.find(s => s.size === item.size);
        if (sizeInfo) sizeInfo.quantity += item.qty;
      }

      // ✅ Reload lại hiển thị size bên phải
      $timeout(() => $scope.reloadProductQuantities(), 200);
    }

    saveOrdersToLocal();
  };

  $scope.clearCart = function () {
    if ($scope.selectedOrder && $scope.selectedOrder.items.length > 0) {
      $scope.selectedOrder.items.forEach(item => {
        const product = $scope.allItems.find(p => p.id === item.id);
        if (product && product.sizes) {
          const s = product.sizes.find(sz => sz.size === item.size);
          if (s) s.quantity += item.qty;
        }
      });
      $scope.selectedOrder.items = [];
      $scope.cart.items = [];
      $timeout(() => $scope.reloadProductQuantities(), 200);
      saveOrdersToLocal();
    }
  };

  // ==============================
  // 🔹 TÍNH TỔNG TIỀN
  // ==============================
  $scope.getCartTotal = function () {
    return $scope.cart.items.reduce((sum, i) => {
      // Giá sau giảm của 1 sản phẩm = Giá gốc * (1 - Tỉ lệ giảm)
      let priceAfterSysDiscount = i.price * (1 - (i.discountRate || 0));
      return sum + (priceAfterSysDiscount * i.qty);
    }, 0);
  };

  // ==============================
  // 🔹 VOUCHER
  $scope.applyVoucher = function () {
    if (!$scope.form.voucherCode || $scope.form.voucherCode.trim() === "") {
      alert("Vui lòng nhập mã voucher!");
      return;
    }
    const params = {
      code: $scope.form.voucherCode.trim(),
      orderAmount: $scope.getCartTotal()
    };
    if ($scope.selectedCustomer && $scope.selectedCustomer.username) {
      params.username = $scope.selectedCustomer.username;
    }

    // GỬI QUA QUERY PARAM, KHÔNG GỬI BODY
    $http.post('/api/vouchers/apply', null, { params })
      .then(resp => {
        if (resp.data.success) {
          $scope.voucher.applied = {
            code: resp.data.voucherCode,
            name: resp.data.voucherName || resp.data.voucherCode
          };
          $scope.voucher.discountAmount = resp.data.discountAmount;
          $scope.form.voucherCode = '';
          $scope.updateChange();
          alert(`Áp dụng thành công! Giảm ${resp.data.discountAmount.toLocaleString()}₫`);
        } else {
          alert("Không áp dụng được: " + (resp.data.message || "Mã không hợp lệ"));
        }
      })
      .catch(err => {
        console.error(err);
        alert("Lỗi: " + (err.data?.message || "Không thể áp dụng voucher"));
      });
  };

  $scope.autoApplyBestVoucher = function () {
    const subtotal = $scope.getCartTotal();
    if (subtotal <= 0) return alert("Giỏ hàng trống!");

    let url = `/api/vouchers/best?orderAmount=${subtotal}`;
    if ($scope.selectedCustomer && $scope.selectedCustomer.username) {
      url += `&username=${encodeURIComponent($scope.selectedCustomer.username)}`;
    }

    $http.get(url).then(resp => {
      if (resp.data && resp.data.success && resp.data.code) {
        $scope.form.voucherCode = resp.data.code;
        $scope.applyVoucher();
      } else {
        alert("Không tìm thấy mã giảm giá nào phù hợp cho đơn hàng này!");
      }
    }).catch(err => {
      console.error(err);
      alert("Lỗi khi tìm mã tốt nhất!");
    });
  };

  $scope.removeVoucher = function () {
    $scope.voucher.applied = null;
    $scope.voucher.discountAmount = 0;
    $scope.form.voucherCode = '';
    $scope.updateChange();
  };

  $scope.getFinalTotal = function () {
    let subtotal = $scope.getCartTotal();
    let voucherDiscount = $scope.voucher.discountAmount || 0;
    return Math.max(0, subtotal - voucherDiscount); // Không để tổng âm
  };

  // ==============================
  // 🔹 THANH TOÁN
  // ==============================
  $scope.updateChange = function () {
    const finalTotal = $scope.getFinalTotal();
    $scope.change = Math.max(0, $scope.form.moneyGiven - finalTotal);
  };
  $scope.hideDropdownDelayed = function (item) {
    $timeout(function () {
      if (!item.keepOpen) {
        item.showSizes = false;
      }
    }, 200); // trễ 200ms để tránh bị ẩn khi rê chuột nhanh
  };


  $scope.savePendingToDB = function () {
    if (!$scope.selectedOrder || $scope.selectedOrder.items.length === 0) {
      return alert("Chưa có sản phẩm trong đơn hàng!");
    }

    // Treo bill cục bộ (Lưu trên Tabs)
    alert("Đã treo hóa đơn thành công! (Hóa đơn được lưu ở Tab phía trên).\nHệ thống sẽ mở thẻ đơn hàng mới để bạn tiếp khách tiếp theo.");

    // Tự động mở Tab mới nếu chưa quá limit
    if ($scope.pendingOrders.length < 5) {
      $scope.createNewOrder();
    }
  };

  $scope.checkout = function () {
    if (!$scope.selectedOrder || $scope.selectedOrder.items.length === 0) {
      return alert("Chưa có sản phẩm trong đơn hàng!");
    }

    if ($scope.paymentMethod !== "VNPAY") {
      if ($scope.form.moneyGiven == null || $scope.form.moneyGiven <= 0) {
        alert("Vui lòng nhập tiền khách đưa!");
        return;
      }
      if ($scope.form.moneyGiven < $scope.getFinalTotal()) {
        alert("Tiền khách đưa chưa đủ!");
        return;
      }
    } else {
      $scope.form.moneyGiven = $scope.getFinalTotal();
      $scope.change = 0;
    }

    // Chuẩn bị dữ liệu gửi backend
    const orderData = {
      order: {
        createDate: new Date(),
        status: "Hoàn thành",
        paymentMethod: $scope.paymentMethod || "CASH",
        pay: true,
        phoneNumber: $scope.selectedCustomer ? $scope.selectedCustomer.sdt : "",
        address: $scope.selectedCustomer ? $scope.selectedCustomer.address : ""
      },
      orderDetails: $scope.selectedOrder.items.map(i => ({
        product: { id: i.id },
        price: Math.max(0, i.price * (1 - (i.discountRate || 0))),
        quantity: i.qty,
        size: i.size
      }))
    };
    if ($scope.selectedCustomer && $scope.selectedCustomer.username) {
      orderData.order.account = { username: $scope.selectedCustomer.username };
    }

    // Thêm voucher nếu có
    if ($scope.voucher.applied) {
      orderData.order.voucherCode = $scope.voucher.applied.code;
      orderData.order.discountAmount = $scope.voucher.discountAmount;
    }

    // Gửi lên server
    $http.post("/rest/counters", orderData).then(resp => {
      const savedOrder = resp.data;
      const orderId = savedOrder.id;

      // Cập nhật biến toàn cục để in hóa đơn
      // Lưu dữ liệu in chính thức
      $scope.printData = {
        orderId: savedOrder.id,
        date: new Date(),
        employee: localStorage.getItem("username") || "NV001",
        customerName: $scope.selectedCustomer.fullname || "Khách lẻ",
        items: angular.copy($scope.selectedOrder.items),
        subtotal: $scope.getCartTotal(),
        discount: $scope.voucher.discountAmount || 0,           // ĐÚNG
        finalTotal: $scope.getFinalTotal(),
        moneyGiven: $scope.form.moneyGiven || 0,                // ĐÚNG
        change: $scope.change || 0
      };

      alert("Thanh toán thành công! Mã đơn #" + orderId);

      // Đánh dấu voucher đã dùng (nếu có)
      if ($scope.appliedVoucher) {
        $http.post(`/api/vouchers/apply-and-increment`, null, {
          params: {
            code: $scope.appliedVoucher.code,
            orderAmount: $scope.getCartTotal(),
            username: $scope.selectedCustomer.username
          }
        }).catch(e => console.warn("Không thể cập nhật voucher:", e));
      }

      // Xóa đơn cũ + tạo mới
      $scope.removePendingOrder($scope.selectedOrder.id);
      if ($scope.pendingOrders.length === 0) {
        $scope.createNewOrder();
      }
      $scope.selectedCustomer = null;
      $scope.moneyGiven = 0;
      $scope.change = 0;
      $scope.discountAmount = 0;
      $scope.appliedVoucher = null;

      if ($scope.paymentMethod === "VNPAY") {
        $http.get("/rest/counters/" + orderId + "/vnpay-url").then(res => {
          window.open(res.data.url, '_blank');
          $timeout(() => window.print(), 500);
        }).catch(err => {
          console.error("Lỗi lấy VNPAY URL", err);
          $timeout(() => window.print(), 500);
        });
      } else {
        // In hóa đơn chính thức
        $timeout(() => window.print(), 500);
      }

    }).catch(err => {
      console.error(err);
      alert("Lỗi thanh toán! Vui lòng thử lại.");
    });
  };


  // ==============================
  // 🔹 TÌM KIẾM
  // ==============================
  $scope.$watch("searchText", function (val) {
    const lower = (val || "").toLowerCase();
    $scope.filteredItems = $scope.allItems.filter(p =>
      p.name?.toLowerCase().includes(lower) ||
      p.code?.toLowerCase().includes(lower) ||
      p.color?.name?.toLowerCase().includes(lower) ||
      p.sizes?.some(s => s.size.toString().includes(lower))
    );
    $scope.pager.page = 0;
  });

  // ==============================
  // 🔹 HIỂN THỊ SIZE BOX
  // ==============================
  $scope.toggleSizeBox = function (item) {
    item.showSizes = !item.showSizes;
    if (item.showSizes) $scope.loadSizes(item);
  };

  // ==============================
  // 🔹 LOAD LẠI TỒN KHO
  // ==============================
  $scope.reloadProductQuantities = function () {
    $scope.pager.items.forEach(p => {
      if (p.id) {
        $http.get(`/rest/products/${p.id}/sizes`).then(resp => {
          p.sizes = resp.data;
          $scope.$applyAsync();
        });
      }
    });
  };




  // ==============================
  // 🔹 TẠM: KHÁCH HÀNG
  // ==============================
  $scope.quickAddCustomer = function () {
    alert("🚧 Tính năng thêm nhanh khách hàng đang được phát triển!");
  };
  $scope.searchCustomer = function () {
    console.log("🔍 searchCustomer called with text:", $scope.searchCustomerText);

    // ❗ Nếu xoá hết text → bỏ chọn khách hàng
    if (!$scope.searchCustomerText || $scope.searchCustomerText.trim() === "") {
      console.log("⚠️ Clearing customer selection because search text is empty");
      $scope.foundCustomers = [];
      $scope.selectedCustomer = null;
      return;
    }

    console.log("🔍 Searching for customers with keyword:", $scope.searchCustomerText);
    $http.get(`/rest/accounts/search?keyword=${encodeURIComponent($scope.searchCustomerText)}`)
      .then(resp => {
        console.log("✅ Found customers:", resp.data);
        $scope.foundCustomers = resp.data;
      })
      .catch(err => {
        console.error("❌ Lỗi tìm khách:", err);
        alert("❌ Không thể tìm khách hàng: " + (err.data?.message || "Lỗi không xác định"));
      });
  };


  // 🔹 Chọn khách hàng từ danh sách
  $scope.selectCustomer = function (customer) {
    console.log("🔍 selectCustomer called with customer:", customer);
    $scope.selectedCustomer = customer;
    $scope.searchCustomerText = customer.fullname; // hiển thị vào input
    $scope.foundCustomers = []; // ẩn combobox
    console.log("✅ Customer selected:", $scope.selectedCustomer);

    // Reset voucher when customer changes
    if ($scope.appliedVoucher) {
      console.log("⚠️ Removing applied voucher because customer changed");
      $scope.removeVoucher();
    }
  };
  $scope.printInvoice = function () {

    const oid = $scope.orderId || localStorage.getItem("LAST_ORDER_ID");

    if (!oid) {
      alert("Không có đơn hàng để in!");
      return;
    }

    window.open("/rest/invoice/print/" + oid, "_blank");
  };

  $scope.showAddCustomerModal = false;
  $scope.newCustomer = {};
  $scope.errorMessage = "";

  // 1. Mở Modal
  $scope.quickAddCustomer = function () {
    $scope.showAddCustomerModal = true;
    $scope.errorMessage = "";
    // Reset form về mặc định
    $scope.newCustomer = {
      fullname: "",
      sdt: "",
      gender: true, // Mặc định là Nam
      address: ""
    };
  };

  // 2. Đóng Modal
  $scope.closeAddCustomerModal = function () {
    $scope.showAddCustomerModal = false;
  };

  // 3. Gọi API Lưu Khách Hàng
  $scope.createCustomer = function () {
    // Validate cơ bản
    if (!$scope.newCustomer.fullname || !$scope.newCustomer.sdt) {
      $scope.errorMessage = "Vui lòng nhập họ tên và số điện thoại!";
      return;
    }

    // Validate số điện thoại (ví dụ đơn giản)
    var phoneRegex = /^[0-9]{10}$/;
    if (!phoneRegex.test($scope.newCustomer.sdt)) {
      $scope.errorMessage = "Số điện thoại không hợp lệ (phải có 10 số)!";
      return;
    }

    // Gọi API đúng URL
    $http.post('/rest/accounts', $scope.newCustomer).then(resp => {
      var createdCustomer = resp.data;

      // Tự động chọn khách hàng vừa tạo cho đơn hàng
      $scope.selectedCustomer = createdCustomer;

      // Cập nhật ô tìm kiếm
      $scope.searchCustomerText = createdCustomer.fullname + " - " + createdCustomer.sdt;

      // Đóng modal
      $scope.showAddCustomerModal = false;

      // Thông báo ngọt ngào
      alert("Thêm khách hàng thành công!\nTài khoản: " + createdCustomer.sdt + "\nMật khẩu mặc định: 123");

    }).catch(error => {
      console.log("Error", error);
      let msg = "Không thể thêm khách hàng!";
      if (error.data && error.data.message) {
        msg = error.data.message;
      } else if (error.status === 400) {
        msg = "Số điện thoại đã được sử dụng!";
      }
      $scope.errorMessage = msg;
    });
  };


  $scope.printInvoice = function () {
    if (!$scope.cart || $scope.cart.items.length === 0) {
      return alert("Giỏ hàng trống!");
    }

    $scope.printPreview = {
      orderId: "TEMP-" + Date.now().toString().slice(-6),
      date: new Date(),
      employee: localStorage.getItem("username") || "NV001",
      customerName: $scope.selectedCustomer?.fullname || "Khách lẻ",
      customerPhone: $scope.selectedCustomer?.sdt || "",
      items: angular.copy($scope.cart.items),
      subtotal: $scope.getCartTotal(),
      discount: $scope.voucher.discountAmount || 0,        // ĐÚNG
      finalTotal: $scope.getFinalTotal(),
      moneyGiven: $scope.form.moneyGiven || 0,             // ĐÚNG
      change: $scope.change || 0,
      paymentMethod: $scope.paymentMethod || "CASH"
    };

    $timeout(() => window.print(), 300);
  };

});

// Giữ dropdown khi di chuột qua

