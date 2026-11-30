package com.freshmart.service;

import java.nio.file.Path;
import com.freshmart.algorithm.MergeSort;
import com.freshmart.algorithm.ProductSearch;
import com.freshmart.algorithm.ProductSortOption;
import com.freshmart.exception.ValidationException;
import com.freshmart.model.Category;
import com.freshmart.model.Product;
import com.freshmart.model.StockStatus;
import com.freshmart.repository.Database;
import com.freshmart.repository.ProductImageStore;
import com.freshmart.util.Validator;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

public class ProductService {
    private static final Pattern PRODUCT_ID = Pattern.compile("^[A-Z0-9-]{2,12}$");

    private final Database db;
    private final ProductImageStore images;

    public ProductService(Database db, ProductImageStore images) {
        this.db = db;
        this.images = images;
    }

    public Product addProduct(String productId, String name, Category category, BigDecimal unitPrice, int stockQuantity) {
        String id = Validator.requireText(productId, "Product ID").toUpperCase();
        if (!PRODUCT_ID.matcher(id).matches()) {
            throw new ValidationException("Product ID must be 2-12 letters, digits or dashes (e.g. V001).");
        }
        if (db.data().products().exists(id)) throw new ValidationException("Product ID " + id + " already exists.");
        Product product = new Product(id, name, category, unitPrice, stockQuantity);
        db.data().products().save(product);
        db.commit();
        return product;
    }

    /** Validate on a copy first to avoid partial updates. */
    public void updateProduct(String productId, String name, Category category, BigDecimal unitPrice, int stockQuantity) {
        Product product = getProduct(productId);
        new Product(product.getProductId(), name, category, unitPrice, stockQuantity);
        product.setName(name);
        product.setCategory(category);
        product.setUnitPrice(unitPrice);
        product.setStockQuantity(stockQuantity);
        db.commit();
    }

    public void removeProduct(String productId) {
        if (!db.data().products().remove(productId)) throw new ValidationException("Product " + productId + " was not found.");
        db.commit();
        images.delete(productId);
    }

    public void setImage(String productId, Path source) {
        Product product = getProduct(productId);
        product.setImagePath(images.save(product.getProductId(), source));
        db.commit();
    }

    public void removeImage(String productId) {
        Product product = getProduct(productId);
        product.setImagePath(null);
        db.commit();
        images.delete(product.getProductId());
    }

    public void updateStock(String productId, int newQuantity) {
        getProduct(productId).setStockQuantity(newQuantity);
        db.commit();
    }

    public void updateStockStatus(String productId, StockStatus status) {
        getProduct(productId).setStockStatus(status);
        db.commit();
    }

    public List<Product> findByStatus(StockStatus status) {
        List<Product> result = new ArrayList<>();
        for (Product p : findAll()) if (p.getStockStatus() == status) result.add(p);
        return result;
    }

    public Map<Category, List<Product>> inventoryByCategory() {
        Map<Category, List<Product>> grouped = new EnumMap<>(Category.class);
        for (Category c : Category.values()) grouped.put(c, new ArrayList<>());
        for (Product p : findAll()) grouped.get(p.getCategory()).add(p);
        return grouped;
    }

    public Optional<Product> findById(String productId) {
        return productId == null ? Optional.empty() : db.data().products().findById(productId.trim().toUpperCase());
    }

    public Product getProduct(String productId) {
        return findById(productId).orElseThrow(() -> new ValidationException("Product " + productId + " was not found."));
    }

    public List<Product> findAll() { return db.data().products().findAll(); }

    public int count() { return db.data().products().count(); }

    public List<Product> search(String query, List<Product> within) {
        if (query == null || query.isBlank()) return within;
        List<Product> sortedById = MergeSort.sort(within, ProductSortOption.ID.comparator());
        LinkedHashSet<Product> results = new LinkedHashSet<>(ProductSearch.binarySearchByIdPrefix(sortedById, query));
        results.addAll(ProductSearch.linearSearchByName(within, query));
        return new ArrayList<>(results);
    }

    public List<Product> filterByCategory(List<Product> products, Category category) {
        if (category == null) return products;
        List<Product> result = new ArrayList<>();
        for (Product p : products) if (p.getCategory() == category) result.add(p);
        return result;
    }

    public List<Product> sort(List<Product> products, ProductSortOption option) {
        return MergeSort.sort(products, option.comparator());
    }

    public List<Product> browse(Category category, String query, ProductSortOption sort) {
        List<Product> result = search(query, filterByCategory(findAll(), category));
        return sort == null ? result : sort(result, sort);
    }
}
