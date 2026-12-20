package com.example.ecom.backend.service.product.impl;

import com.example.ecom.backend.dto.common.PageParams;
import com.example.ecom.backend.dto.common.PageResponse;
import com.example.ecom.backend.dto.product.request.ProductRequest;
import com.example.ecom.backend.dto.product.response.ProductDetailResponse;
import com.example.ecom.backend.dto.product.response.ProductResponse;
import com.example.ecom.backend.dto.product.response.ProductSummaryResponse;
import com.example.ecom.backend.repository.category.CategoryRepository;
import com.example.ecom.backend.entity.product.Product;
import com.example.ecom.backend.exception.ApiException;
import com.example.ecom.backend.repository.product.ProductRepository;
import com.example.ecom.backend.service.product.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.example.ecom.backend.service.storage.ImageStorageService;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ImageStorageService imageStorageService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductSummaryResponse> search(String keyword, List<Long> categoryIds, PageParams pageParams) {
        String kw = (keyword == null || "null".equalsIgnoreCase(keyword.trim()))
                ? "" : keyword.trim().toLowerCase(java.util.Locale.ROOT);
        boolean allCategories = categoryIds == null || categoryIds.isEmpty();
        // Truyền list giả khi không lọc để tránh "in ()" rỗng.
        List<Long> ids = allCategories ? List.of(-1L) : categoryIds;
        if (pageParams.isCursor()) {
            return PageResponse.ofCursor(
                    productRepository.searchByCursor(kw, allCategories, ids, pageParams.cursorId(), pageParams.cursorPageable()),
                    pageParams.pageSize(), Product::getId, ProductSummaryResponse::fromEntity);
        }
        return PageResponse.ofPage(
                productRepository.searchByOffset(kw, allCategories, ids, pageParams.offsetPageable()),
                ProductSummaryResponse::fromEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDetailResponse getDetail(Long id) {
        return ProductDetailResponse.fromEntity(findProduct(id));
    }

    @Override
    @Transactional
    public ProductResponse create(ProductRequest request, List<MultipartFile> images) {
        Product product = new Product();
        applyRequest(product, request);
        appendUploads(product, images);
        applyAiImage(product, request.aiImageIndex());
        return ProductResponse.fromEntity(productRepository.saveAndFlush(product));
    }

    @Override
    @Transactional
    public ProductResponse update(Long id, ProductRequest request, List<MultipartFile> images) {
        Product product = findProduct(id);
        applyRequest(product, request);
        appendUploads(product, images);
        applyAiImage(product, request.aiImageIndex());
        return ProductResponse.fromEntity(productRepository.saveAndFlush(product));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        productRepository.delete(findProduct(id));
    }

    /** Upload các file ảnh lên Cloudinary và nối vào SAU các ảnh đang có (ảnh đầu vẫn là ảnh đại diện). */
    private void appendUploads(Product product, List<MultipartFile> images) {
        if (images == null || images.isEmpty()) {
            return;
        }
        List<String> urls = new ArrayList<>(product.getImage() == null ? List.of() : product.getImage());
        for (MultipartFile file : images) {
            String url = imageStorageService.upload(file, "products");
            if (url != null && !urls.contains(url)) {
                urls.add(url);
            }
        }
        product.setImage(urls);
    }

    /** Gắn cờ ảnh dùng cho AI theo vị trí trong danh sách ảnh cuối cùng; ảnh đã bị xoá thì tự bỏ cờ. */
    private void applyAiImage(Product product, Integer index) {
        List<String> urls = product.getImage() == null ? List.of() : product.getImage();
        if (index != null) {
            if (index >= urls.size()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Vị trí ảnh AI vượt quá số ảnh của sản phẩm");
            }
            product.setAiImage(index < 0 ? null : urls.get(index));
        } else if (product.getAiImage() != null && !urls.contains(product.getAiImage())) {
            product.setAiImage(null);
        }
    }

    private Product findProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
    }

    private void applyRequest(Product product, ProductRequest request) {
        product.setName(request.name().trim());
        product.setPrice(request.price());
        product.setQuantity(request.quantity());
        if (request.description() != null) {
            product.setDescription(request.description());
        }
        if (request.soldCount() != null) {
            product.setSoldCount(request.soldCount());
        }
        // Không gửi -> giữ nguyên; gửi [] -> xóa hết. Trim, bỏ trùng, giữ thứ tự.
        if (request.image() != null) {
            product.setImage(new ArrayList<>(request.image().stream()
                    .map(String::trim)
                    .collect(Collectors.toCollection(LinkedHashSet::new))));
        }
        if (request.size() != null) {
            // Trim, bỏ trùng, giữ thứ tự; gửi [] -> xóa hết.
            product.setSize(new ArrayList<>(request.size().stream()
                    .map(String::trim)
                    .collect(Collectors.toCollection(LinkedHashSet::new))));
        }
        // Không gửi -> giữ nguyên; gửi 0 -> bỏ danh mục.
        if (request.categoryId() != null) {
            product.setCategory(request.categoryId() == 0 ? null
                    : categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Danh mục không tồn tại")));
        }
        // Không gửi forAI -> Java null (giữ nguyên); gửi null -> NullNode (xóa).
        if (request.forAI() != null) {
            product.setForAI(request.forAI().isNull() ? null : request.forAI().toString());
        }
    }
}
