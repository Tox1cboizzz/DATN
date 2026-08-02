// --- CẤU HÌNH API GIAO HÀNG NHANH ---
const GHN_TOKEN = 'YOUR_GHN_TOKEN_HERE';
const GHN_SHOP_ID = 'YOUR_GHN_SHOP_ID_HERE';

// TỰ ĐỘNG CHUYỂN SANG CHẾ ĐỘ GIẢ LẬP NẾU CHƯA CÓ TOKEN
// (Dành cho chức năng demo đồ án)
const IS_MOCK = GHN_TOKEN === 'YOUR_GHN_TOKEN_HERE' || !GHN_TOKEN;

// --- DỮ LIỆU GIẢ LẬP ĐA DẠNG HƠN (MOCK DATA) ---
const mockProvinces = [
    { ProvinceID: 201, ProvinceName: 'Hà Nội' },
    { ProvinceID: 202, ProvinceName: 'Hồ Chí Minh' },
    { ProvinceID: 203, ProvinceName: 'Đà Nẵng' },
    { ProvinceID: 204, ProvinceName: 'Hải Phòng' },
    { ProvinceID: 205, ProvinceName: 'Cần Thơ' },
    { ProvinceID: 206, ProvinceName: 'Bình Dương' },
    { ProvinceID: 207, ProvinceName: 'Đồng Nai' },
    { ProvinceID: 208, ProvinceName: 'Thanh Hóa' },
    { ProvinceID: 209, ProvinceName: 'Nghệ An' },
    { ProvinceID: 210, ProvinceName: 'Khánh Hòa' }
];

const mockDistricts = {
    "201": [
        { DistrictID: 1488, DistrictName: 'Quận Cầu Giấy' },
        { DistrictID: 1489, DistrictName: 'Quận Đống Đa' },
        { DistrictID: 1500, DistrictName: 'Quận Ba Đình' },
        { DistrictID: 1501, DistrictName: 'Quận Nam Từ Liêm' }
    ],
    "202": [
        { DistrictID: 1490, DistrictName: 'Quận 1' },
        { DistrictID: 1491, DistrictName: 'Quận Tân Bình' },
        { DistrictID: 1502, DistrictName: 'Quận Gò Vấp' },
        { DistrictID: 1503, DistrictName: 'Thành phố Thủ Đức' }
    ],
    "203": [
        { DistrictID: 1492, DistrictName: 'Quận Hải Châu' },
        { DistrictID: 1493, DistrictName: 'Quận Sơn Trà' },
        { DistrictID: 1504, DistrictName: 'Quận Thanh Khê' }
    ],
    "204": [
        { DistrictID: 1505, DistrictName: 'Quận Hồng Bàng' },
        { DistrictID: 1506, DistrictName: 'Quận Lê Chân' }
    ],
    "205": [
        { DistrictID: 1507, DistrictName: 'Quận Ninh Kiều' },
        { DistrictID: 1508, DistrictName: 'Quận Bình Thủy' }
    ],
    "206": [
        { DistrictID: 1509, DistrictName: 'Thành phố Thủ Dầu Một' },
        { DistrictID: 1510, DistrictName: 'Thành phố Dĩ An' }
    ],
    "207": [
        { DistrictID: 1511, DistrictName: 'Thành phố Biên Hòa' },
        { DistrictID: 1512, DistrictName: 'Huyện Long Thành' }
    ],
    "208": [
        { DistrictID: 1513, DistrictName: 'Thành phố Thanh Hóa' },
        { DistrictID: 1514, DistrictName: 'Thị xã Bỉm Sơn' }
    ],
    "209": [
        { DistrictID: 1515, DistrictName: 'Thành phố Vinh' },
        { DistrictID: 1516, DistrictName: 'Huyện Nghi Lộc' }
    ],
    "210": [
        { DistrictID: 1517, DistrictName: 'Thành phố Nha Trang' },
        { DistrictID: 1518, DistrictName: 'Thành phố Cam Ranh' }
    ]
};

const mockWards = {
    // Hà Nội
    "1488": [{ WardCode: "1001", WardName: 'Phường Dịch Vọng' }, { WardCode: "1002", WardName: 'Phường Quan Hoa' }],
    "1489": [{ WardCode: "1003", WardName: 'Phường Láng Hạ' }, { WardCode: "1004", WardName: 'Phường Ô Chợ Dừa' }],
    "1500": [{ WardCode: "1013", WardName: 'Phường Giảng Võ' }, { WardCode: "1014", WardName: 'Phường Kim Mã' }],
    "1501": [{ WardCode: "1015", WardName: 'Phường Mỹ Đình 1' }, { WardCode: "1016", WardName: 'Phường Mỹ Đình 2' }],
    // Hồ Chí Minh
    "1490": [{ WardCode: "1005", WardName: 'Phường Bến Nghé' }, { WardCode: "1006", WardName: 'Phường Đa Kao' }],
    "1491": [{ WardCode: "1007", WardName: 'Phường 2' }, { WardCode: "1008", WardName: 'Phường 4' }],
    "1502": [{ WardCode: "1017", WardName: 'Phường 3' }, { WardCode: "1018", WardName: 'Phường 5' }],
    "1503": [{ WardCode: "1019", WardName: 'Phường Linh Chiểu' }, { WardCode: "1020", WardName: 'Phường Thảo Điền' }],
    // Đà Nẵng
    "1492": [{ WardCode: "1009", WardName: 'Phường Thạch Thang' }, { WardCode: "1010", WardName: 'Phường Hải Châu I' }],
    "1493": [{ WardCode: "1011", WardName: 'Phường An Hải Bắc' }, { WardCode: "1012", WardName: 'Phường Phước Mỹ' }],
    "1504": [{ WardCode: "1021", WardName: 'Phường Vĩnh Trung' }, { WardCode: "1022", WardName: 'Phường Thạc Gián' }],
    // Các Tỉnh Khác (dữ liệu tượng trưng)
    "1505": [{ WardCode: "1023", WardName: 'Phường Minh Khai' }],
    "1506": [{ WardCode: "1024", WardName: 'Phường An Biên' }],
    "1507": [{ WardCode: "1025", WardName: 'Phường Tân An' }],
    "1508": [{ WardCode: "1026", WardName: 'Phường Bình Thủy' }],
    "1509": [{ WardCode: "1027", WardName: 'Phường Phú Cường' }],
    "1510": [{ WardCode: "1028", WardName: 'Phường Dĩ An' }],
    "1511": [{ WardCode: "1029", WardName: 'Phường Thống Nhất' }],
    "1512": [{ WardCode: "1030", WardName: 'Xã Long Phước' }],
    "1513": [{ WardCode: "1031", WardName: 'Phường Điện Biên' }],
    "1514": [{ WardCode: "1032", WardName: 'Phường Ba Đình' }],
    "1515": [{ WardCode: "1033", WardName: 'Phường Trường Thi' }],
    "1516": [{ WardCode: "1034", WardName: 'Xã Nghi Xuân' }],
    "1517": [{ WardCode: "1035", WardName: 'Phường Lộc Thọ' }],
    "1518": [{ WardCode: "1036", WardName: 'Phường Cam Phú' }]
};

document.addEventListener('DOMContentLoaded', function () {
    if (IS_MOCK) {
        console.warn("Đang chạy API GHN ở chế độ mô phỏng (Mock Mode) vì chưa điền Token.");
        // const toastContainer = document.getElementById('toast-container');
        // if(toastContainer) toastContainer.innerHTML += '<div class="alert alert-warning p-2 small mt-2">Đang dùng dữ liệu mô phỏng GHN (Mock)</div>';
    }
    loadProvinces();
});

async function loadProvinces() {
    const provinceSelect = document.getElementById('province');
    provinceSelect.innerHTML = '<option value="">Chọn Tỉnh / Thành phố</option>';

    if (IS_MOCK) {
        mockProvinces.forEach(p => {
            const option = document.createElement('option');
            option.value = p.ProvinceID;
            option.text = p.ProvinceName;
            option.setAttribute('data-name', p.ProvinceName);
            provinceSelect.appendChild(option);
        });
        return;
    }

    try {
        const response = await fetch('https://online-gateway.ghn.vn/shiip/public-api/master-data/province', {
            headers: { 'token': GHN_TOKEN }
        });
        const result = await response.json();
        if (result.data) {
            result.data.forEach(p => {
                const option = document.createElement('option');
                option.value = p.ProvinceID;
                option.text = p.ProvinceName;
                option.setAttribute('data-name', p.ProvinceName);
                provinceSelect.appendChild(option);
            });
        }
    } catch (err) {
        console.error("Lỗi lấy danh sách tỉnh thành GHN:", err);
    }
}

window.loadDistricts = async function () {
    const provinceSelect = document.getElementById('province');
    const provinceId = provinceSelect.value;

    const selectedOption = provinceSelect.options[provinceSelect.selectedIndex];
    if (document.getElementById('province-hidden')) {
        document.getElementById('province-hidden').value = selectedOption ? selectedOption.getAttribute('data-name') : '';
    }

    const districtSelect = document.getElementById('district');
    const wardSelect = document.getElementById('ward');

    districtSelect.innerHTML = '<option value="">Chọn Quận/Huyện</option>';
    if (wardSelect) wardSelect.innerHTML = '<option value="">Chọn Phường/Xã</option>';

    if (typeof updateShippingFee === 'function') updateShippingFee(0);

    if (!provinceId) return;

    if (IS_MOCK) {
        const dList = mockDistricts[provinceId] || [];
        dList.forEach(d => {
            const option = document.createElement('option');
            option.value = d.DistrictID;
            option.text = d.DistrictName;
            option.setAttribute('data-name', d.DistrictName);
            districtSelect.appendChild(option);
        });
        return;
    }

    try {
        const response = await fetch(`https://online-gateway.ghn.vn/shiip/public-api/master-data/district?province_id=${provinceId}`, {
            headers: { 'token': GHN_TOKEN }
        });
        const result = await response.json();
        if (result.data) {
            result.data.forEach(d => {
                const option = document.createElement('option');
                option.value = d.DistrictID;
                option.text = d.DistrictName;
                option.setAttribute('data-name', d.DistrictName);
                districtSelect.appendChild(option);
            });
        }
    } catch (err) {
        console.error("Lỗi lấy danh sách quận huyện GHN:", err);
    }
}

window.loadWards = async function () {
    const districtSelect = document.getElementById('district');
    const districtId = districtSelect.value;

    const selectedOption = districtSelect.options[districtSelect.selectedIndex];
    if (document.getElementById('district-hidden')) {
        document.getElementById('district-hidden').value = selectedOption ? selectedOption.getAttribute('data-name') : '';
    }

    const wardSelect = document.getElementById('ward');
    if (!wardSelect) return;
    wardSelect.innerHTML = '<option value="">Chọn Phường/Xã</option>';

    if (typeof updateShippingFee === 'function') updateShippingFee(0);

    if (!districtId) return;

    if (IS_MOCK) {
        const wList = mockWards[districtId] || [];
        wList.forEach(w => {
            const option = document.createElement('option');
            option.value = w.WardCode;
            option.text = w.WardName;
            option.setAttribute('data-name', w.WardName);
            wardSelect.appendChild(option);
        });
        return;
    }

    try {
        const response = await fetch(`https://online-gateway.ghn.vn/shiip/public-api/master-data/ward?district_id=${districtId}`, {
            headers: { 'token': GHN_TOKEN }
        });
        const result = await response.json();
        if (result.data) {
            result.data.forEach(w => {
                const option = document.createElement('option');
                option.value = w.WardCode;
                option.text = w.WardName;
                option.setAttribute('data-name', w.WardName);
                wardSelect.appendChild(option);
            });
        }
    } catch (err) {
        console.error("Lỗi lấy danh sách phường xã GHN:", err);
    }
}

window.calculateAll = async function () {
    const districtSelect = document.getElementById('district');
    const wardSelect = document.getElementById('ward');

    const toDistrictId = districtSelect?.value;
    const toWardCode = wardSelect?.value;

    if (wardSelect && wardSelect.selectedIndex >= 0) {
        const selectedWardOption = wardSelect.options[wardSelect.selectedIndex];
        if (document.getElementById('ward-hidden')) {
            document.getElementById('ward-hidden').value = selectedWardOption && selectedWardOption.value ? selectedWardOption.getAttribute('data-name') : '';
        }
    }
    if (document.getElementById('ward-code-hidden')) {
        document.getElementById('ward-code-hidden').value = toWardCode || '';
    }

    let subtotal = 0;
    const subtotalElement = document.getElementById('subtotal-amount');
    if (typeof subtotalFromJava !== 'undefined' && subtotalFromJava > 0) {
        subtotal = subtotalFromJava;
    } else if (subtotalElement) {
        subtotal = parseFloat(subtotalElement.textContent.replace(/[^\d]/g, '')) || 0;
    }

    if (!toDistrictId || !toWardCode) {
        document.getElementById('shipping-amount').textContent = 'Chưa chọn khu vực đủ';
        if (typeof updateShippingFee === 'function') updateShippingFee(0);
        return;
    }

    if (IS_MOCK) {
        // Giả lập logic tính phí ship cơ bản
        let shippingFee = Math.floor(Math.random() * (45000 - 15000 + 1) + 15000);
        // Làm tròn thành bội số của 1000
        shippingFee = Math.round(shippingFee / 1000) * 1000;

        if (typeof updateShippingFee === 'function') {
            updateShippingFee(shippingFee);
        }
        document.getElementById('shipping-amount').textContent = formatCurrency(shippingFee);
        return;
    }

    try {
        const response = await fetch('https://online-gateway.ghn.vn/shiip/public-api/v2/shipping-order/fee', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'token': GHN_TOKEN,
                'ShopId': GHN_SHOP_ID
            },
            body: JSON.stringify({
                service_type_id: 2,
                to_district_id: parseInt(toDistrictId),
                to_ward_code: toWardCode,
                height: 10,
                length: 10,
                weight: 500,
                width: 10,
                insurance_value: subtotal
            })
        });

        const result = await response.json();

        let shippingFee = 0;
        if (result.code === 200 && result.data) {
            shippingFee = result.data.total;
        } else {
            console.error("Lỗi từ GHN: ", result.message);
        }

        if (typeof updateShippingFee === 'function') {
            updateShippingFee(shippingFee);
        }

        const shippingEl = document.getElementById('shipping-amount');
        if (shippingFee === 0) {
            shippingEl.innerHTML = `<span class="text-success fw-bold">Miễn phí</span>`;
        } else {
            shippingEl.textContent = formatCurrency(shippingFee);
        }

    } catch (err) {
        console.error("Lỗi tính phí ship GHN:", err);
        document.getElementById('shipping-amount').textContent = 'Lỗi tính phí';
    }
}
