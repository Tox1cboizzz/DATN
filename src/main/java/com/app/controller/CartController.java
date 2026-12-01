package com.app.controller;

import com.app.VNpayConfig;
import com.app.dao.ProductDAO;
import com.app.dao.AccountDAO;
import com.app.entity.Account;
import com.app.dao.ProductSizeDAO;
import com.app.entity.Order;
import com.app.entity.Product;
import com.app.entity.ProductSize;
import com.app.service.VnPayService;
import com.app.service.VoucherService;
import com.app.service.impl.OrderServiceImpl;
import com.app.dto.VoucherValidationResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.*;

@Slf4j
@Controller
@RequestMapping("/cart")
public class CartController {

    @Autowired
    private HttpSession session;

    @Autowired
    ProductDAO pdao;

    @Autowired
    ProductSizeDAO productSizeDAO;

    @Autowired
    AccountDAO accountDAO;

    @Autowired
    OrderServiceImpl orderService;

    @Autowired
    VoucherService voucherService;

    @Autowired
    VnPayService vnPayService;



    @PostMapping("{id}/addToCart")
    public String addToCart(@PathVariable Integer id, @RequestParam("sizeId") Integer sizeId,
                            @RequestParam("quantity") Integer quantity, RedirectAttributes redirectAttributes) {
        Optional<Product> productOpt = pdao.findById(id);
        if (!productOpt.isPresent()) {
            redirectAttributes.addFlashAttribute("message", "Sản phẩm không tồn tại!");
            return "redirect:/product/" + id;
        }
        // Chặn sản phẩm đã ngừng kinh doanh
        if (Boolean.FALSE.equals(productOpt.get().getAvailable())) {
            redirectAttributes.addFlashAttribute(
                    "message", "Sản phẩm đã ngừng kinh doanh!"
            );
            return "redirect:/product/" + id;
        }
        Optional<ProductSize> sizeOpt = productSizeDAO.findById(sizeId);
        if (!sizeOpt.isPresent() || !sizeOpt.get().getProduct().getId().equals(id)) {
            redirectAttributes.addFlashAttribute("message", "Kích cỡ không hợp lệ!");
            return "redirect:/product/" + id;
        }

        ProductSize size = sizeOpt.get();
        if (size.getColor() == null || size.getColor().getId() == null) {
            redirectAttributes.addFlashAttribute("message", "Biến thể này chưa có màu sắc. Vui lòng chọn biến thể hợp lệ!");
            return "redirect:/product/" + id;
        }
        if (quantity <= 0 || quantity > size.getQuantity()) {
            redirectAttributes.addFlashAttribute("message", "Số lượng không hợp lệ hoặc vượt quá tồn kho!");
            return "redirect:/product/" + id;
        }

        // Retrieve the cart from the session, or create a new one if it doesn't exist
        Map<String, Integer> cart = (Map<String, Integer>) session.getAttribute("cart");
        if (cart == null) {
            cart = new HashMap<>();
        }

        // Add or update the product in the cart
        String cartKey = id + "_" + sizeId;
        cart.put(cartKey, cart.getOrDefault(cartKey, 0) + quantity);

        // Update the session with the modified cart
        session.setAttribute("cart", cart);

        redirectAttributes.addFlashAttribute("message", "Đã thêm sản phẩm vào giỏ hàng!");
        return "redirect:/product/" + id;
    }

    @PostMapping("/{id}/addAndPay")
    public String addAndPay(@PathVariable Integer id, @RequestParam("sizeId") Integer sizeId,
                            @RequestParam("quantity") Integer quantity, RedirectAttributes redirectAttributes) {
        String redirect = addToCart(id, sizeId, quantity, redirectAttributes);
        if (redirect.equals("redirect:/product/" + id)) {
            return redirect;
        }
        return "redirect:/cart/view";
    }

    @GetMapping({ "", "view" })
    public String viewCart(Model model, RedirectAttributes redirectAttributes, HttpServletRequest request) {
        // Lấy giỏ hàng từ session
        Map<String, Integer> cart = (Map<String, Integer>) session.getAttribute("cart");
        if (cart == null) {
            cart = new HashMap<>();
            session.setAttribute("cart", cart);
        }
        System.out.println("Giỏ hàng từ session: " + cart);

        List<CartItem> cartItems = new ArrayList<>();
        double total = 0.0;

        try {
            for (Iterator<Map.Entry<String, Integer>> iterator = cart.entrySet().iterator(); iterator.hasNext();) {
                Map.Entry<String, Integer> entry = iterator.next();
                String[] keys = entry.getKey().split("_");
                if (keys.length != 2) {
                    System.out.println("Xóa key không hợp lệ: " + entry.getKey());
                    iterator.remove();
                    continue;
                }
                try {
                    Integer productId = Integer.parseInt(keys[0]);
                    Integer sizeId = Integer.parseInt(keys[1]);
                    Optional<Product> productOpt = pdao.findById(productId);
                    Optional<ProductSize> sizeOpt = productSizeDAO.findById(sizeId);

                    if (productOpt.isPresent()
                            && sizeOpt.isPresent()
                            && sizeOpt.get().getProduct().getId().equals(productId)
                            && !Boolean.FALSE.equals(productOpt.get().getAvailable())) {
                        Product product = productOpt.get();
                        ProductSize size = sizeOpt.get();
                        cartItems.add(new CartItem(product, size, entry.getValue()));
                        double itemPrice = size.getPrice() != null ? size.getPrice() : product.getPrice();
                        total += itemPrice * entry.getValue();
                    } else {
                        System.out.println("Xóa mục không hợp lệ: productId=" + productId + ", sizeId=" + sizeId);
                        iterator.remove();
                    }
                } catch (NumberFormatException e) {
                    System.out.println("Xóa key không hợp lệ do lỗi định dạng: " + entry.getKey());
                    iterator.remove();
                }
            }
            session.setAttribute("cart", cart); // Cập nhật session
        } catch (Exception e) {
            System.out.println("Lỗi xử lý giỏ hàng: " + e.getMessage());
            redirectAttributes.addFlashAttribute("message", "Lỗi xử lý giỏ hàng, đã xóa dữ liệu không hợp lệ!");
            cart.clear();
            session.setAttribute("cart", cart);
        }
        double subtotal = 0.0;
        for (CartItem item : cartItems) {
            double originalPrice = (item.getSize().getPrice() != null) ? item.getSize().getPrice()
                    : item.getProduct().getPrice();
            double discountRate = (item.getProduct().getDiscountRate() != null)
                    ? item.getProduct().getDiscountRate().doubleValue()
                    : 0.0;

            // Giá 1 sản phẩm sau giảm * Số lượng
            double itemTotal = (originalPrice * (1 - discountRate)) * item.getQuantity();
            subtotal += itemTotal;
        }

        model.addAttribute("subtotal", subtotal);
        model.addAttribute("cartItems", cartItems);
        model.addAttribute("total", total);

        // Extract user details if authenticated
        String username = null;
        if (request.getUserPrincipal() != null) {
            username = request.getUserPrincipal().getName();
            model.addAttribute("username", username);

            Optional<Account> optAcc = accountDAO.findById(username);
            if (optAcc.isPresent()) {
                Account acc = optAcc.get();
                model.addAttribute("phone", acc.getSdt() != null ? acc.getSdt() : "");
                model.addAttribute("address", acc.getAddress() != null ? acc.getAddress() : "");
            }
        }

        return "cart/view";
    }

    @PostMapping("/update")
    public String updateCart(@RequestParam("productId") Integer productId, @RequestParam("sizeId") Integer sizeId,
                             @RequestParam("quantity") Integer quantity, RedirectAttributes redirectAttributes) {
        Optional<ProductSize> sizeOpt = productSizeDAO.findById(sizeId);
        if (!sizeOpt.isPresent() || sizeOpt.get().getProduct().getId() != productId) {
            redirectAttributes.addFlashAttribute("message", "Kích cỡ không hợp lệ!");
            return "redirect:/cart/view";
        }
        // B. Kiểm tra sản phẩm còn kinh doanh không
        Product product = pdao.findById(productId).orElse(null);

        if (product == null || Boolean.FALSE.equals(product.getAvailable())) {
            redirectAttributes.addFlashAttribute(
                    "message", "Sản phẩm đã ngừng kinh doanh hoặc không tồn tại!"
            );
            return "redirect:/cart/view";
        }

        ProductSize size = sizeOpt.get();
        if (size.getColor() == null || size.getColor().getId() == null) {
            redirectAttributes.addFlashAttribute("message", "Biến thể chưa có màu sắc, không thể cập nhật giỏ hàng!");
            return "redirect:/cart/view";
        }
        if (quantity <= 0 || quantity > size.getQuantity()) {
            redirectAttributes.addFlashAttribute("message", "Số lượng không hợp lệ hoặc vượt quá tồn kho!");
            return "redirect:/cart/view";
        }

        // Retrieve the cart from the session, or create a new one if it doesn't exist
        Map<String, Integer> cart = (Map<String, Integer>) session.getAttribute("cart");
        if (cart == null) {
            cart = new HashMap<>();
        }

        // Update the quantity for the specific product and size
        String cartKey = productId + "_" + sizeId;
        cart.put(cartKey, quantity);

        // Save the updated cart back to the session
        session.setAttribute("cart", cart);

        redirectAttributes.addFlashAttribute("message", "Cập nhật giỏ hàng thành công!");
        return "redirect:/cart/view";
    }

    @PostMapping("/remove")
    public String removeFromCart(@RequestParam("productId") Integer productId, @RequestParam("sizeId") Integer sizeId,
                                 RedirectAttributes redirectAttributes) {
        // Retrieve the cart from the session, or create a new one if it doesn't exist
        Map<String, Integer> cart = (Map<String, Integer>) session.getAttribute("cart");
        if (cart == null) {
            cart = new HashMap<>();
        }

        // Remove the specific product and size from the cart
        String cartKey = productId + "_" + sizeId;
        cart.remove(cartKey);

        // Save the updated cart back to the session
        session.setAttribute("cart", cart);

        redirectAttributes.addFlashAttribute("message", "Đã xóa sản phẩm khỏi giỏ hàng!");
        return "redirect:/cart/view";
    }

    @PostMapping("/clear")
    public String clearCart(RedirectAttributes redirectAttributes) {
        // Retrieve the cart from the session, or create a new one if it doesn't exist
        Map<String, Integer> cart = (Map<String, Integer>) session.getAttribute("cart");
        if (cart == null) {
            cart = new HashMap<>();
        }

        // Clear the cart
        cart.clear();

        // Save the updated cart back to the session
        session.setAttribute("cart", cart);

        redirectAttributes.addFlashAttribute("message", "Đã xóa toàn bộ giỏ hàng!");
        return "redirect:/cart/view";
    }

    @PostMapping("/checkout")
    public String checkout(
            @RequestParam("username") String username,
            @RequestParam("phoneNumber") String phoneNumber,
            @RequestParam("address") String address,
            @RequestParam("paymentMethod") String paymentMethod,
            @RequestParam(value = "voucherCode", required = false) String voucherCode,
            @RequestParam(value = "discountAmount", required = false) Double discountAmount,
            @RequestParam(value = "province", required = false) String province,
            @RequestParam(value = "district", required = false) String district,
            @RequestParam(value = "shippingFee", required = false, defaultValue = "0") Double shippingFee,
            HttpSession session,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) throws IOException {

        // [BƯỚC 1: VALIDATE - Giữ nguyên như cũ]
        if (username == null || username.trim().isEmpty() || phoneNumber == null || phoneNumber.trim().isEmpty()
                || address == null || address.trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("message", "Vui lòng nhập đầy đủ thông tin giao hàng!");
            return "redirect:/cart/view";
        }

        Map<String, Integer> cart = (Map<String, Integer>) session.getAttribute("cart");
        if (cart == null || cart.isEmpty()) {
            redirectAttributes.addFlashAttribute("message", "Giỏ hàng trống!");
            return "redirect:/cart/view";
        }

        // Kiểm tra sản phẩm trước khi thanh toán
        for (Map.Entry<String, Integer> entry : cart.entrySet()) {
            String[] keys = entry.getKey().split("_");

            if (keys.length != 2) {
                redirectAttributes.addFlashAttribute(
                        "message", "Dữ liệu giỏ hàng không hợp lệ!"
                );
                return "redirect:/cart/view";
            }

            Integer productId = Integer.parseInt(keys[0]);
            Integer sizeId = Integer.parseInt(keys[1]);

            Product product = pdao.findById(productId).orElse(null);
            ProductSize size = productSizeDAO.findById(sizeId).orElse(null);

            if (product == null
                    || Boolean.FALSE.equals(product.getAvailable())
                    || size == null
                    || size.getColor() == null
                    || size.getColor().getId() == null
                    || size.getProduct() == null
                    || !size.getProduct().getId().equals(productId)) {

                redirectAttributes.addFlashAttribute(
                        "message", "Có sản phẩm đã ngừng kinh doanh, biến thể thiếu màu hoặc không còn hợp lệ!"
                );
                return "redirect:/cart/view";
            }

            if (entry.getValue() <= 0 || entry.getValue() > size.getQuantity()) {
                redirectAttributes.addFlashAttribute(
                        "message", "Số lượng sản phẩm không hợp lệ hoặc đã vượt tồn kho!"
                );
                return "redirect:/cart/view";
            }
        }

        // [BƯỚC 2: TÍNH TOÁN TIỀN]
        double subtotal = calculateTotalAmount(cart);
        double discount = 0.0;
        if (voucherCode != null && !voucherCode.trim().isEmpty()) {
            VoucherValidationResult validation = voucherService.validateVoucher(voucherCode.trim(), subtotal,
                    request.getRemoteUser() != null ? request.getRemoteUser() : username);
            if (validation.isValid()) {
                discount = (discountAmount != null) ? discountAmount : validation.getDiscountAmount();
            } else {
                redirectAttributes.addFlashAttribute("message", "Voucher không hợp lệ: " + validation.getMessage());
                return "redirect:/cart/view";
            }
        }
        double finalTotal = subtotal - discount + (shippingFee != null ? shippingFee : 0.0);

        // [BƯỚC 3: TẠO ĐỐI TƯỢNG ORDER DATA]
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode orderData = mapper.createObjectNode();
        orderData.put("orderDate", new Date().getTime());
        orderData.put("username", request.getRemoteUser() != null ? request.getRemoteUser() : username);
        orderData.put("phoneNumber", phoneNumber);

        String fullAddress = address + (district != null ? ", " + district : "")
                + (province != null ? ", " + province : "");
        orderData.put("address", fullAddress);
        orderData.put("paymentMethod", paymentMethod);
        orderData.put("totalAmount", finalTotal);
        orderData.put("subtotal", subtotal);
        orderData.put("shippingFee", shippingFee);
        orderData.put("discountAmount", discount);
        orderData.put("voucherCode", voucherCode != null ? voucherCode : "");
        orderData.put("province", province != null ? province : "");
        orderData.put("district", district != null ? district : "");

        ArrayNode orderDetails = mapper.createArrayNode();
        for (Map.Entry<String, Integer> entry : cart.entrySet()) {
            String[] keys = entry.getKey().split("_");
            if (keys.length != 2)
                continue;
            Integer sizeId = Integer.parseInt(keys[1]);
            ProductSize productSize = productSizeDAO.findById(sizeId).orElseThrow();

            ObjectNode detail = mapper.createObjectNode();
            detail.put("productId", Integer.parseInt(keys[0]));
            detail.put("sizeId", sizeId);
            detail.put("size", productSize.getSize());
            detail.put("quantity", entry.getValue());
            orderDetails.add(detail);
        }
        orderData.set("orderDetails", orderDetails);

        // [BƯỚC 4: XỬ LÝ THEO PHƯƠNG THỨC THANH TOÁN]

        // Tạo đơn hàng trong DB trước (Dù là COD hay VNPAY)
        // Trạng thái mặc định: COD -> "PENDING", VNPAY -> "UNPAID"
        Order savedOrder = orderService.create(orderData);

        if ("VNPAY".equalsIgnoreCase(paymentMethod)) {
            // Gọi VnPayService để tạo link
            // Lưu ý: Tôi truyền ID đơn hàng và số tiền vào
            String vnpayUrl = vnPayService.createPaymentUrl(
                    savedOrder.getId(),
                    (long) finalTotal,
                    "Thanh toan don hang #" + savedOrder.getId(),
                    request);
            return "redirect:" + vnpayUrl;
        } else {
            // Thanh toán COD
            session.removeAttribute("cart");
            redirectAttributes.addFlashAttribute("message", "Đặt hàng thành công (COD)!");
            return "redirect:/";
        }
    }

    // Hàm helper kiểm tra rỗng
    private boolean isInvalid(String str) {
        return str == null || str.trim().isEmpty();
    }

    // Phương thức tính tổng số tiền trong giỏ hàng
    private double calculateTotalAmount(Map<String, Integer> cart) {
        double total = 0;

        for (Map.Entry<String, Integer> entry : cart.entrySet()) {
            String[] keys = entry.getKey().split("_");
            if (keys.length != 2)
                continue;

            try {
                Integer productId = Integer.parseInt(keys[0]);
                Integer sizeId = Integer.parseInt(keys[1]);
                int quantity = entry.getValue();

                Optional<Product> optProduct = pdao.findById(productId);
                Optional<ProductSize> sizeOpt = productSizeDAO.findById(sizeId);

                if (optProduct.isPresent() && sizeOpt.isPresent()) {
                    Product product = optProduct.get();
                    ProductSize size = sizeOpt.get();
                    double originalPrice = size.getPrice() != null ? size.getPrice() : product.getPrice();

                    BigDecimal discountRate = (product.getDiscountRate() != null)
                            ? product.getDiscountRate()
                            : BigDecimal.ZERO;

                    double rateAsDouble = discountRate.doubleValue();

                    double finalPrice = originalPrice * (1 - rateAsDouble);

                    total += finalPrice * quantity;
                }
            } catch (NumberFormatException e) {
                System.err.println("Lỗi ID: " + entry.getKey());
            }
        }
        return total;
    }

    public static class CartItem {
        private Product product;
        private ProductSize size;
        private Integer quantity;

        public CartItem(Product product, ProductSize size, Integer quantity) {
            this.product = product;
            this.size = size;
            this.quantity = quantity;
        }

        public Product getProduct() {
            return product;
        }

        public ProductSize getSize() {
            return size;
        }

        public Integer getQuantity() {
            return quantity;
        }
    }
}
