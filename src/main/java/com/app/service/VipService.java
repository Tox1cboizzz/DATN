package com.app.service;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.app.dao.AccountDAO;
import com.app.dao.VoucherDAO;
import com.app.entity.Account;
import com.app.entity.Voucher;

@Service
public class VipService {

    @Autowired
    private AccountDAO accountDAO;

    @Autowired
    private VoucherDAO voucherDAO;

    @Autowired
    private MailService mailService;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    public boolean isVip(String username) {
        if (username == null || username.isBlank()) {
            return false;
        }
        Account acc = accountDAO.findByUsername(username);
        return acc != null && Boolean.TRUE.equals(acc.getVip());
    }

    /** Đăng ký VIP cho tài khoản đang đăng nhập và gửi mail chào mừng. */
    @Transactional
    public String register(String username, String typedEmail) {
        Account acc = accountDAO.findByUsername(username);
        if (acc == null) {
            throw new IllegalArgumentException("Tài khoản không tồn tại");
        }
        if (Boolean.TRUE.equals(acc.getVip())) {
            throw new IllegalStateException("Bạn đã là khách hàng VIP rồi");
        }

        String email = acc.getEmail();
        if (email == null || email.isBlank()) {
            email = typedEmail == null ? "" : typedEmail.trim();
            if (!email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
                throw new IllegalArgumentException("Vui lòng nhập email hợp lệ");
            }
            acc.setEmail(email);
        }

        acc.setVip(true);
        acc.setVipSince(new Date());
        accountDAO.save(acc);

        String name = acc.getFullname() != null ? acc.getFullname() : acc.getUsername();
        mailService.sendHtmlAsync(email, "Chào mừng bạn trở thành khách hàng VIP của Nhomsu",
                welcomeHtml(name));
        return email;
    }

    /** Gửi mail thông báo voucher VIP cho tất cả khách VIP có email. Trả về số người nhận. */
    public int notifyVipVoucher(Integer voucherId) {
        Voucher v = voucherDAO.findById(voucherId)
                .orElseThrow(() -> new IllegalArgumentException("Voucher không tồn tại"));
        if (!Boolean.TRUE.equals(v.getVipOnly())) {
            throw new IllegalStateException("Voucher này không phải voucher VIP");
        }
        if (!Boolean.TRUE.equals(v.getStatus())) {
            throw new IllegalStateException("Voucher đang bị tắt, không thể gửi thông báo");
        }

        List<String> emails = accountDAO.findAll().stream()
                .filter(a -> Boolean.TRUE.equals(a.getVip()))
                .map(Account::getEmail)
                .filter(e -> e != null && !e.isBlank())
                .distinct()
                .collect(Collectors.toList());

        if (!emails.isEmpty()) {
            mailService.sendHtmlAsync(emails, "Ưu đãi riêng cho khách hàng VIP: " + describe(v),
                    voucherHtml(v));
        }
        return emails.size();
    }

    // ------------------------------------------------------------------ nội dung mail

    private String describe(Voucher v) {
        if ("PERCENTAGE".equalsIgnoreCase(v.getDiscountType())) {
            return "giảm " + trim(v.getDiscountValue()) + "%";
        }
        return "giảm " + String.format("%,.0f", v.getDiscountValue()) + " ₫";
    }

    private String trim(Double d) {
        return d == d.longValue() ? String.valueOf(d.longValue()) : String.valueOf(d);
    }

    private String layout(String title, String body) {
        return "<div style=\"font-family:Arial,sans-serif;max-width:560px;margin:auto;border:1px solid #e2e8f0;"
                + "border-radius:16px;overflow:hidden\">"
                + "<div style=\"background:#0f172a;color:#fff;padding:24px;text-align:center\">"
                + "<h2 style=\"margin:0\">" + title + "</h2></div>"
                + "<div style=\"padding:24px;color:#1e293b;line-height:1.6\">" + body + "</div>"
                + "<div style=\"background:#f8fafc;color:#94a3b8;padding:14px;text-align:center;font-size:12px\">"
                + "Nhomsu Fashion</div></div>";
    }

    private String button(String text, String url) {
        return "<p style=\"text-align:center;margin:28px 0\"><a href=\"" + url
                + "\" style=\"background:#00d284;color:#fff;text-decoration:none;padding:14px 32px;"
                + "border-radius:30px;font-weight:bold\">" + text + "</a></p>";
    }

    private String welcomeHtml(String name) {
        return layout("Chào mừng khách hàng VIP",
                "<p>Xin chào <b>" + escape(name) + "</b>,</p>"
                        + "<p>Bạn đã trở thành <b>khách hàng VIP</b> của Nhomsu. Từ nay bạn sẽ nhận được "
                        + "thông báo sớm về các chương trình giảm giá và có <b>voucher riêng chỉ dành cho VIP</b>.</p>"
                        + button("Xem voucher của tôi", baseUrl + "/vouchers"));
    }

    private String voucherHtml(Voucher v) {
        String end = v.getEndDate() != null ? new SimpleDateFormat("dd/MM/yyyy").format(v.getEndDate()) : "—";
        String min = v.getMinPurchase() != null && v.getMinPurchase() > 0
                ? "<li>Đơn tối thiểu: " + String.format("%,.0f", v.getMinPurchase()) + " ₫</li>" : "";
        String max = v.getMaxDiscount() != null && v.getMaxDiscount() > 0
                ? "<li>Giảm tối đa: " + String.format("%,.0f", v.getMaxDiscount()) + " ₫</li>" : "";
        return layout("Ưu đãi riêng cho khách hàng VIP",
                "<p>Nhomsu đang có chương trình <b>" + describe(v) + "</b> dành riêng cho khách hàng VIP.</p>"
                        + "<p style=\"text-align:center;font-size:22px;letter-spacing:3px;background:#f1f5f9;"
                        + "padding:14px;border-radius:12px\"><b>" + escape(v.getCode()) + "</b></p>"
                        + "<ul><li>Hạn dùng đến: " + end + "</li>" + min + max + "</ul>"
                        + button("Mua sắm ngay", baseUrl + "/vouchers"));
    }

    private String escape(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
