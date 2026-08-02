USE sale_website;

-- Xóa các bảng liên quan đến sản phẩm tước (tránh lỗi khóa ngoại)
DELETE FROM feedBacks;
DELETE FROM orderDetails;
DELETE FROM product_size;
-- Cuối cùng xóa toàn bộ bảng sản phẩm
DELETE FROM products;

-- Nếu muốn Reset lại ID của sản phẩm về số 1 (Tùy chọn)
DBCC CHECKIDENT ('products', RESEED, 0);
