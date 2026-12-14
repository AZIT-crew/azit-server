package com.youthexpedition.azit.modules.store.application.service;

import com.youthexpedition.azit.infrastructure.common.query.CursorPageQuery;
import com.youthexpedition.azit.infrastructure.common.response.SliceResponse;
import com.youthexpedition.azit.infrastructure.common.util.image.ImageUrlFormatUtil;
import com.youthexpedition.azit.infrastructure.exception.BusinessException;
import com.youthexpedition.azit.modules.store.application.port.in.dto.ProductDetailResponse;
import com.youthexpedition.azit.modules.store.application.port.in.dto.ProductListResponse;
import com.youthexpedition.azit.modules.store.application.port.out.LoadProductPort;
import com.youthexpedition.azit.modules.store.application.port.out.query.ProductSummaryDto;
import com.youthexpedition.azit.modules.store.application.service.mapper.ProductResponseMapper;
import com.youthexpedition.azit.modules.store.domain.model.Brand;
import com.youthexpedition.azit.modules.store.domain.model.Product;
import com.youthexpedition.azit.modules.store.domain.model.ProductOptionGroup;
import com.youthexpedition.azit.modules.store.domain.model.ProductOptionValue;
import com.youthexpedition.azit.modules.store.domain.model.ProductSku;
import com.youthexpedition.azit.modules.store.domain.model.ProductSkuOption;
import com.youthexpedition.azit.modules.store.domain.model.enums.StoreErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    private static final Long PRODUCT_ID = 1L;
    private static final Long SKU_ID = 100L;
    private static final int CACHED_STOCK = 10;

    @Mock
    private LoadProductPort loadProductPort;
    @Mock
    private ImageUrlFormatUtil imageUrlFormatUtil;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService(loadProductPort, new ProductResponseMapper(imageUrlFormatUtil));
    }

    @Test
    void getProducts_success() {
        // given
        CursorPageQuery query = CursorPageQuery.of(null, 1);
        ProductSummaryDto summary = new ProductSummaryDto(PRODUCT_ID, "브랜드", "러닝화", 10000L, 10, 9000L, "/image.jpg");
        given(loadProductPort.findProducts(query)).willReturn(new SliceResponse<>(List.of(summary), true, PRODUCT_ID));
        given(imageUrlFormatUtil.buildFullImageUrl("/image.jpg")).willReturn("https://cdn/image.jpg");

        // when
        SliceResponse<ProductListResponse> result = productService.getProducts(query);

        // then
        assertThat(result.content()).containsExactly(
                new ProductListResponse(PRODUCT_ID, "브랜드", "러닝화", 10000L, 10, 9000L, "https://cdn/image.jpg"));
        assertThat(result.hasNext()).isTrue();
        assertThat(result.lastId()).isEqualTo(PRODUCT_ID);
    }

    @Test
    void getProduct_returnsRealTimeStock_whenProductIsCached() {
        // given
        given(loadProductPort.findById(PRODUCT_ID)).willReturn(Optional.of(product()));
        given(loadProductPort.findStockQuantities(PRODUCT_ID)).willReturn(Map.of(SKU_ID, 3));

        // when
        ProductDetailResponse result = productService.getProduct(PRODUCT_ID);

        // then
        assertThat(result.skus().getFirst().stockQuantity()).isEqualTo(3);
        assertThat(result.skus().getFirst().isSoldOut()).isFalse();
        assertThat(result.optionGroups().getFirst().values().getFirst().isSoldOut()).isFalse();
    }

    @Test
    void getProduct_returnsSoldOut_whenRealTimeStockIsZero() {
        // given
        given(loadProductPort.findById(PRODUCT_ID)).willReturn(Optional.of(product()));
        given(loadProductPort.findStockQuantities(PRODUCT_ID)).willReturn(Map.of(SKU_ID, 0));

        // when
        ProductDetailResponse result = productService.getProduct(PRODUCT_ID);

        // then
        assertThat(result.skus().getFirst().isSoldOut()).isTrue();
        assertThat(result.optionGroups().getFirst().values().getFirst().isSoldOut()).isTrue();
    }

    @Test
    void getProduct_optionValueNotSoldOut_whenOnlySomeSkusSoldOut() {
        // given
        Long otherSkuId = 101L;
        given(loadProductPort.findById(PRODUCT_ID)).willReturn(Optional.of(product(SKU_ID, otherSkuId)));
        given(loadProductPort.findStockQuantities(PRODUCT_ID)).willReturn(Map.of(SKU_ID, 0, otherSkuId, 1));

        // when
        ProductDetailResponse result = productService.getProduct(PRODUCT_ID);

        // then
        assertThat(result.skus()).extracting(ProductDetailResponse.SkuResponse::isSoldOut).containsExactly(true, false);
        assertThat(result.optionGroups().getFirst().values().getFirst().isSoldOut()).isFalse();
    }

    @Test
    void getProduct_returnsSoldOut_whenSkuDeletedAfterCached() {
        // given
        given(loadProductPort.findById(PRODUCT_ID)).willReturn(Optional.of(product()));
        given(loadProductPort.findStockQuantities(PRODUCT_ID)).willReturn(Map.of());

        // when
        ProductDetailResponse result = productService.getProduct(PRODUCT_ID);

        // then
        assertThat(result.skus().getFirst().stockQuantity()).isZero();
        assertThat(result.skus().getFirst().isSoldOut()).isTrue();
    }

    @Test
    void getProduct_throwsException_whenProductNotFound() {
        // given
        given(loadProductPort.findById(PRODUCT_ID)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> productService.getProduct(PRODUCT_ID))
                .isInstanceOf(BusinessException.class)
                .hasFieldOrPropertyWithValue("errorCode", StoreErrorCode.PRODUCT_NOT_FOUND);
    }

    private Product product() {
        return product(SKU_ID);
    }

    // 모든 SKU가 하나의 옵션값을 공유하는 상품
    private Product product(Long... skuIds) {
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
                                .id(skuId).stockQuantity(CACHED_STOCK)
                                .skuOptions(List.of(ProductSkuOption.builder().optionValue(optionValue).build())).build())
                        .toList())
                .build();
    }
}
