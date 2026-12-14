package com.youthexpedition.azit.modules.store.application.service.mapper;

import com.youthexpedition.azit.infrastructure.common.util.image.ImageUrlFormatUtil;
import com.youthexpedition.azit.modules.store.application.port.in.dto.ProductDetailResponse;
import com.youthexpedition.azit.modules.store.application.port.in.dto.ProductListResponse;
import com.youthexpedition.azit.modules.store.application.port.out.query.ProductSummaryDto;
import com.youthexpedition.azit.modules.store.domain.model.*;
import com.youthexpedition.azit.modules.store.domain.model.enums.ProductImageType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
@RequiredArgsConstructor
public class ProductResponseMapper {

    private final ImageUrlFormatUtil imageUrlFormatUtil;

    public ProductDetailResponse toDetailResponse(Product product, Map<Long, Integer> stockQuantityMap) {
        return ProductDetailResponse.of(
                product,
                filterAndResolveUrls(product, ProductImageType.SLIDE),
                filterAndResolveUrls(product, ProductImageType.DETAIL),
                mapOptionGroups(product, stockQuantityMap),
                mapSkus(product, stockQuantityMap)
        );
    }

    private List<ProductDetailResponse.OptionGroupResponse> mapOptionGroups(Product product, Map<Long, Integer> stockQuantityMap) {
        // 옵션값 ID를 키로, 해당 옵션을 포함하는 SKU 리스트를 값으로 갖는 Map 생성
        Map<Long, List<ProductSku>> skuMapByOptionValue = new HashMap<>();
        for (ProductSku sku : product.getSkus()) {
            for (ProductSkuOption option : sku.getSkuOptions()) {
                skuMapByOptionValue
                        .computeIfAbsent(option.getOptionValue().getId(), k -> new ArrayList<>())
                        .add(sku);
            }
        }

        return product.getOptionGroups().stream()
                .sorted(Comparator.comparing(ProductOptionGroup::getSortOrder))
                .map(group -> new ProductDetailResponse.OptionGroupResponse(
                        group.getId(),
                        group.getName(),
                        group.getValues().stream()
                                .sorted(Comparator.comparing(ProductOptionValue::getSortOrder))
                                .map(val -> {
                                    // Map에서 해당 옵션값이 포함된 SKU들만 즉시 조회
                                    List<ProductSku> associatedSkus = skuMapByOptionValue.getOrDefault(val.getId(), List.of());

                                    // 연관된 모든 SKU의 재고가 0 이하일 때만 품절 처리
                                    boolean isSoldOut = !associatedSkus.isEmpty() &&
                                            associatedSkus.stream().allMatch(sku -> getStockQuantity(sku, stockQuantityMap) <= 0);

                                    return new ProductDetailResponse.OptionValueResponse(
                                            val.getId(),
                                            val.getValue(),
                                            isSoldOut
                                    );
                                })
                                .toList()
                )).toList();
    }

    private List<ProductDetailResponse.SkuResponse> mapSkus(Product product, Map<Long, Integer> stockQuantityMap) {
        return product.getSkus().stream()
                .map(sku -> new ProductDetailResponse.SkuResponse(
                        sku.getId(),
                        sku.getAdditionalPrice(),
                        getStockQuantity(sku, stockQuantityMap),
                        sku.getSkuOptions().stream()
                                // 3. SKU 내부의 옵션 ID 리스트도 정렬된 순서로 제공
                                .sorted(Comparator.comparing(opt -> opt.getOptionValue().getSortOrder()))
                                .map(opt -> opt.getOptionValue().getId())
                                .toList(),
                        getStockQuantity(sku, stockQuantityMap) <= 0
                )).toList();
    }

    public ProductListResponse toListResponse(ProductSummaryDto product) {
        return ProductListResponse.of(
                product.id(),
                product.brandName(),
                product.name(),
                product.basePrice(),
                product.discountRate(),
                product.salePrice(),
                imageUrlFormatUtil.buildFullImageUrl(product.thumbnailImageUrl())
        );
    }

    // 조회 시점에 SKU가 삭제된 경우 재고가 없는 것으로 처리
    private int getStockQuantity(ProductSku sku, Map<Long, Integer> stockQuantityMap) {
        return stockQuantityMap.getOrDefault(sku.getId(), 0);
    }

    private List<String> filterAndResolveUrls(Product product, ProductImageType type) {
        return product.getImages().stream()
                .filter(img -> img.getImageType() == type)
                .sorted(Comparator.comparing(ProductImage::getSortOrder))
                .map(img -> imageUrlFormatUtil.buildFullImageUrl(img.getImageUrl()))
                .toList();
    }
}
