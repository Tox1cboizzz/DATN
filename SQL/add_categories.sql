USE sale_website;

-- Bước 1: Đảm bảo không còn sản phẩm nào thuộc danh mục cũ
-- (Vì bạn vừa chạy xóa sản phẩm ở lệnh trước rồi nên bước này an toàn)
DELETE FROM categories;

-- Bước 2: Khôi phục ID danh mục về 0
DBCC CHECKIDENT ('categories', RESEED, 0);

-- Bước 3: Thêm các danh mục Quần âu nam mới
INSERT INTO categories (name) VALUES 
(N'Quần âu nam ống đứng'),
(N'Quần âu nam ống rộng'),
(N'Quần âu nam Slim-fit'),
(N'Quần âu nam công sở');
