USE sale_website;
GO
DELETE FROM user_vouchers WHERE voucher_id IN (SELECT id FROM vouchers WHERE code != 'SSSSS');
UPDATE Orders SET voucher_id = NULL WHERE voucher_id IN (SELECT id FROM vouchers WHERE code != 'SSSSS');
DELETE FROM vouchers WHERE code != 'SSSSS';
GO
