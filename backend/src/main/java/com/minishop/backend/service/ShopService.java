package com.minishop.backend.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.minishop.backend.model.Product;

import jakarta.servlet.http.HttpSession;

@Service
public class ShopService {

    private final List<Product> products = List.of(
        new Product(1L, "Nha Gia Kim", "Tieu thuyet truyen cam hung cua Paulo Coelho", 119000),
        new Product(2L, "Dac Nhan Tam", "Sach ky nang giao tiep va ung xu kinh dien", 98000),
        new Product(3L, "Tu Duy Nhanh Va Cham", "Sach tam ly hoc hanh vi cua Daniel Kahneman", 189000),
        new Product(4L, "Atomic Habits", "Sach xay dung thoi quen hieu qua cua James Clear", 165000)
    );

    public List<Product> getProducts() {
        return products;
    }

    public CartResponse getCart(HttpSession session) {
        Map<Long, Integer> cart = getOrCreateCart(session);
        return buildCartResponse(cart);
    }

    public Optional<Product> findProductById(Long productId) {
        return products.stream().filter(product -> product.id().equals(productId)).findFirst();
    }

    public CartResponse addToCart(HttpSession session, Long productId, int quantity) {
        Product product = findProductById(productId)
            .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        Map<Long, Integer> cart = getOrCreateCart(session);
        cart.merge(product.id(), quantity, Integer::sum);
        session.setAttribute("cart", cart);

        return buildCartResponse(cart);
    }

    public AdminSummary getAdminSummary() {
        return new AdminSummary(products.size(), "Trang quan tri mini shop sach");
    }

    @SuppressWarnings("unchecked")
    private Map<Long, Integer> getOrCreateCart(HttpSession session) {
        Object existingCart = session.getAttribute("cart");
        if (existingCart instanceof Map<?, ?>) {
            return (Map<Long, Integer>) existingCart;
        }

        Map<Long, Integer> cart = new LinkedHashMap<>();
        session.setAttribute("cart", cart);
        return cart;
    }

    private CartResponse buildCartResponse(Map<Long, Integer> cart) {
        List<CartItem> items = new ArrayList<>();
        double totalPrice = 0;

        for (Map.Entry<Long, Integer> entry : cart.entrySet()) {
            Optional<Product> productOptional = findProductById(entry.getKey());
            if (productOptional.isEmpty()) {
                continue;
            }

            Product product = productOptional.get();
            int quantity = entry.getValue();
            double lineTotal = product.price() * quantity;
            totalPrice += lineTotal;

            items.add(new CartItem(product.id(), product.name(), quantity, product.price(), lineTotal));
        }

        return new CartResponse(items, totalPrice);
    }

    public record CartItem(Long productId, String name, int quantity, double unitPrice, double lineTotal) {
    }

    public record CartResponse(List<CartItem> items, double totalPrice) {
    }

    public record AdminSummary(int totalProducts, String message) {
    }
}
