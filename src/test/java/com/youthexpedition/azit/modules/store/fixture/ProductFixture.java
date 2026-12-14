package com.youthexpedition.azit.modules.store.fixture;

import com.youthexpedition.azit.modules.store.domain.model.Brand;
import com.youthexpedition.azit.modules.store.domain.model.Product;
import com.youthexpedition.azit.modules.store.domain.model.ProductOptionGroup;
import com.youthexpedition.azit.modules.store.domain.model.ProductOptionValue;
import com.youthexpedition.azit.modules.store.domain.model.ProductSku;
import com.youthexpedition.azit.modules.store.domain.model.ProductSkuOption;

import java.util.Arrays;
import java.util.List;

public class ProductFixture {

    public static final Long PRODUCT_ID = 1L;
    public static final Long SKU_ID = 100L;
    private static final int STOCK_QUANTITY = 10;

    public static Product product() {
        return productWithSkus(SKU_ID);
    }

    // 모든 SKU가 하나의 옵션값을 공유하는 상품
    public static Product productWithSkus(Long... skuIds) {
        ProductOptionValue optionValue = ProductOptionValue.builder().id(1L).value("M").sortOrder(1).build();
        return Product.builder()
                .id(PRODUCT_ID)
                .brand(Brand.builder().name("브랜드").build())
                .shippingLeadTime(2)
                .images(List.of())
                .optionGroups(List.of(ProductOptionGroup.builder()
                        .id(1L).name("사이즈").sortOrder(1).values(List.of(optionValue)).build()))
                .skus(Arrays.stream(skuIds)
                        .map(skuId -> ProductSku.builder()
                                .id(skuId).stockQuantity(STOCK_QUANTITY)
                                .skuOptions(List.of(ProductSkuOption.builder().optionValue(optionValue).build())).build())
                        .toList())
                .build();
    }
}
