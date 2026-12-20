package com.example.ecom.backend.service.order.impl;

import com.example.ecom.backend.dto.checkout.request.CheckoutRequest;
import com.example.ecom.backend.dto.checkout.response.CheckoutPreviewResponse;
import com.example.ecom.backend.dto.checkout.response.CheckoutResponse;
import com.example.ecom.backend.dto.checkout.response.PaymentStatusResponse;
import com.example.ecom.backend.dto.order.response.OrderResponse;
import com.example.ecom.backend.entity.cart.CartItem;
import com.example.ecom.backend.entity.order.Order;
import com.example.ecom.backend.entity.order.OrderStatus;
import com.example.ecom.backend.entity.order.PaymentMethod;
import com.example.ecom.backend.entity.order.PaymentStatus;
import com.example.ecom.backend.entity.product.Product;
import com.example.ecom.backend.entity.user.User;
import com.example.ecom.backend.exception.ApiException;
import com.example.ecom.backend.repository.cart.CartItemRepository;
import com.example.ecom.backend.repository.order.OrderRepository;
import com.example.ecom.backend.repository.product.ProductRepository;
import com.example.ecom.backend.repository.user.UserRepository;
import com.example.ecom.backend.entity.address.UserAddress;
import com.example.ecom.backend.service.address.AddressService;
import com.example.ecom.backend.service.order.CheckoutService;
import com.example.ecom.backend.service.payment.VnpayService;
import com.example.ecom.backend.service.product.ProductSizes;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class CheckoutServiceImpl implements CheckoutService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final VnpayService vnpayService;
    private final AddressService addressService;

    /** 1 dòng hàng sẽ mua (chưa lưu). */
    private record Line(Product product, String size, int quantity, CartItem cartItem) {
        BigDecimal subtotal() {
            return product.getPrice().multiply(BigDecimal.valueOf(quantity));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public CheckoutPreviewResponse preview(Long userId, CheckoutRequest request) {
        List<Line> lines = resolveLines(userId, request, false);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"));
        UserAddress def = addressService.findDefault(userId).orElse(null);
        return new CheckoutPreviewResponse(
                lines.stream().map(l -> new CheckoutPreviewResponse.Line(l.product().getId(), l.product().getName(),
                        l.product().getMainImage(), l.size(), l.product().getPrice(), l.quantity(), l.subtotal())).toList(),
                total(lines), def == null ? null : def.getId(),
                def == null ? user.getFullName() : def.getReceiverName(),
                def == null ? user.getPhone() : def.getReceiverPhone(),
                def == null ? user.getAddress() : def.getAddress(),
                def == null ? null : def.getLatitude(), def == null ? null : def.getLongitude());
    }

    @Override
    @Transactional
    public CheckoutResponse checkout(Long userId, CheckoutRequest request, String clientIp) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng"));
        UserAddress saved = request.addressId() == null ? null : addressService.find(userId, request.addressId());
        String name = saved != null ? saved.getReceiverName() : firstNonBlank(request.receiverName(), user.getFullName());
        String phone = saved != null ? saved.getReceiverPhone() : firstNonBlank(request.receiverPhone(), user.getPhone());
        String address = saved != null ? saved.getAddress() : firstNonBlank(request.shippingAddress(), user.getAddress());
        if (name == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Vui lòng nhập tên người nhận");
        if (phone == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Vui lòng nhập số điện thoại người nhận");
        if (address == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Vui lòng nhập địa chỉ giao hàng");
        PaymentMethod method = request.paymentMethod() == null ? PaymentMethod.COD : request.paymentMethod();
        if (method == PaymentMethod.VNPAY && !vnpayService.configured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Thanh toán VNPAY đang tạm ngưng, vui lòng chọn COD");
        }

        List<Line> lines = resolveLines(userId, request, true);
        String code = newCheckoutCode();
        String note = request.note() == null || request.note().isBlank() ? null : request.note().trim();
        List<Order> orders = new ArrayList<>();
        for (Line l : lines) {
            Product p = l.product();
            orders.add(orderRepository.save(Order.builder()
                    .user(user)
                    .productId(p.getId())
                    .productName(p.getName())
                    .productImage(p.getMainImage())
                    .size(l.size())
                    .unitPrice(p.getPrice())
                    .quantity(l.quantity())
                    .totalPrice(l.subtotal())
                    .status(OrderStatus.PENDING)
                    .receiverName(name)
                    .receiverPhone(phone)
                    .shippingAddress(address)
                    .shippingLatitude(saved == null ? null : saved.getLatitude())
                    .shippingLongitude(saved == null ? null : saved.getLongitude())
                    .note(note)
                    .checkoutCode(code)
                    .paymentMethod(method)
                    .paymentStatus(PaymentStatus.UNPAID)
                    .build()));
        }
        List<CartItem> fromCart = lines.stream().map(Line::cartItem).filter(c -> c != null).toList();
        cartItemRepository.deleteAll(fromCart);

        BigDecimal total = total(lines);
        String paymentUrl = method == PaymentMethod.VNPAY
                ? vnpayService.createPaymentUrl(code, total, "Thanh toan don hang " + code, clientIp) : null;
        return new CheckoutResponse(code, method, total, orders.stream().map(OrderResponse::fromEntity).toList(), paymentUrl);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentStatusResponse paymentStatus(Long userId, String checkoutCode) {
        return toStatus(myOrders(userId, checkoutCode));
    }

    @Override
    @Transactional
    public CheckoutResponse retryVnpay(Long userId, String checkoutCode, Long orderId, String clientIp) {
        List<Order> group = myOrders(userId, checkoutCode);
        // orderId: chỉ thanh toán lại đúng đơn đó; không có: mọi đơn còn chờ thanh toán trong nhóm.
        // Đơn đã hủy/đã trả trong nhóm bị bỏ qua thay vì chặn cả nhóm.
        List<Order> orders = orderId == null ? group
                : group.stream().filter(o -> o.getId().equals(orderId)).toList();
        if (orders.isEmpty()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng");
        }
        if (orders.stream().anyMatch(o -> o.getPaymentMethod() != PaymentMethod.VNPAY)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Đơn này thanh toán khi nhận hàng");
        }
        List<Order> payable = orders.stream()
                .filter(o -> o.getStatus() == OrderStatus.PENDING && o.getPaymentStatus() != PaymentStatus.PAID)
                .toList();
        if (payable.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    orders.stream().allMatch(o -> o.getPaymentStatus() == PaymentStatus.PAID)
                            ? "Đơn đã được thanh toán" : "Đơn đã hủy hoặc đã xử lý, không thể thanh toán");
        }
        // VNPAY không cho dùng lại vnp_TxnRef: các đơn được trả lần này sang mã mới (tách khỏi nhóm cũ).
        String code = newCheckoutCode();
        payable.forEach(o -> {
            o.setCheckoutCode(code);
            o.setPaymentStatus(PaymentStatus.UNPAID);
        });
        BigDecimal total = payable.stream().map(Order::getTotalPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        String url = vnpayService.createPaymentUrl(code, total, "Thanh toan don hang " + code, clientIp);
        return new CheckoutResponse(code, PaymentMethod.VNPAY, total,
                payable.stream().map(OrderResponse::fromEntity).toList(), url);
    }

    @Override
    @Transactional
    public VnpayResult handleVnpay(Map<String, String> params) {
        if (!vnpayService.verify(params)) {
            return new VnpayResult("97", "Invalid signature", null, false);
        }
        String code = params.get("vnp_TxnRef");
        List<Order> orders = code == null ? List.of() : orderRepository.findAllByCheckoutCodeOrderByIdAsc(code);
        if (orders.isEmpty()) {
            return new VnpayResult("01", "Order not found", code, false);
        }
        BigDecimal total = orders.stream().map(Order::getTotalPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
        String expected = total.multiply(BigDecimal.valueOf(100)).toBigInteger().toString();
        if (!expected.equals(params.get("vnp_Amount"))) {
            return new VnpayResult("04", "Invalid amount", code, false);
        }
        if (orders.get(0).getPaymentStatus() == PaymentStatus.PAID) {
            // Đã xử lý trước đó (IPN và return URL cùng gọi): báo đã xác nhận, không cập nhật lại.
            return new VnpayResult("02", "Order already confirmed", code, true);
        }
        boolean success = "00".equals(params.get("vnp_ResponseCode")) && "00".equals(params.get("vnp_TransactionStatus"));
        LocalDateTime now = LocalDateTime.now();
        for (Order o : orders) {
            if (success) {
                o.setPaymentStatus(PaymentStatus.PAID);
                o.setPaidAt(now);
                o.setPaymentTransactionNo(params.get("vnp_TransactionNo"));
            } else {
                o.setPaymentStatus(PaymentStatus.FAILED);
            }
        }
        return new VnpayResult("00", "Confirm Success", code, success);
    }

    // ---------- Nội bộ ----------

    private List<Line> resolveLines(Long userId, CheckoutRequest request, boolean lock) {
        List<Line> lines = new ArrayList<>();
        if (request.productId() != null) {
            int qty = request.quantity() == null ? 1 : request.quantity();
            lines.add(new Line(product(request.productId(), lock), null, qty, null));
            lines.set(0, new Line(lines.get(0).product(), ProductSizes.resolve(lines.get(0).product(), request.size()), qty, null));
        } else {
            List<CartItem> cart = cartItemRepository.findAllByUserIdOrderByIdDesc(userId);
            List<Long> ids = request.cartItemIds();
            List<CartItem> selected = cart;
            if (ids != null && !ids.isEmpty()) {
                Set<Long> wanted = new HashSet<>(ids);
                selected = cart.stream().filter(c -> wanted.contains(c.getId())).toList();
                if (selected.size() != wanted.size()) {
                    throw new ApiException(HttpStatus.NOT_FOUND, "Có sản phẩm không nằm trong giỏ hàng của bạn");
                }
            }
            // Khóa theo thứ tự productId tăng dần để tránh deadlock giữa các giao dịch.
            List<CartItem> sorted = new ArrayList<>(selected);
            sorted.sort(Comparator.comparing(c -> c.getProduct().getId()));
            for (CartItem c : sorted) {
                Product p = product(c.getProduct().getId(), lock);
                lines.add(new Line(p, ProductSizes.resolve(p, c.getSize()), c.getQuantity(), c));
            }
        }
        if (lines.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Giỏ hàng trống");
        }
        // Chỉ kiểm tra còn hàng; tồn kho được trừ khi đơn chuyển sang ĐÃ GIAO.
        for (Line l : lines) {
            if (l.product().getQuantity() < l.quantity()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Sản phẩm \"" + l.product().getName()
                        + "\" chỉ còn " + l.product().getQuantity() + " trong kho");
            }
        }
        return lines;
    }

    private Product product(Long id, boolean lock) {
        return (lock ? productRepository.findByIdForUpdate(id) : productRepository.findById(id))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
    }

    private List<Order> myOrders(Long userId, String checkoutCode) {
        List<Order> orders = orderRepository.findAllByCheckoutCodeAndUserIdOrderByIdAsc(checkoutCode, userId);
        if (orders.isEmpty()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng");
        }
        return orders;
    }

    private static PaymentStatusResponse toStatus(List<Order> orders) {
        Order first = orders.get(0);
        return new PaymentStatusResponse(first.getCheckoutCode(), first.getPaymentMethod(), first.getPaymentStatus(),
                orders.stream().map(Order::getTotalPrice).reduce(BigDecimal.ZERO, BigDecimal::add),
                orders.stream().map(Order::getId).toList());
    }

    private static BigDecimal total(List<Line> lines) {
        return lines.stream().map(Line::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String firstNonBlank(String value, String fallback) {
        if (value != null && !value.isBlank()) return value.trim();
        return fallback == null || fallback.isBlank() ? null : fallback.trim();
    }

    /** Mã duy nhất, chỉ chữ số (VNPAY yêu cầu vnp_TxnRef không ký tự đặc biệt). */
    private static String newCheckoutCode() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyMMddHHmmss"))
                + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    }
}
