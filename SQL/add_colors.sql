USE sale_website;

-- Bước 1: Xóa toàn bộ thông tin màu sắc cũ
DELETE FROM colors;

-- Bước 2: Khôi phục ID màu sắc về 0
DBCC CHECKIDENT ('colors', RESEED, 0);

-- Bước 3: Thêm chỉ 2 màu cơ bản theo ý muốn
INSERT INTO colors (name) VALUES 
(N'Màu Đen'),
(N'Màu Trắng');
