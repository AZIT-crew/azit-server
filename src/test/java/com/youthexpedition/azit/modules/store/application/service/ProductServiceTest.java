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
import com.youthexpedition.azit.modules.store.domain.model.enums.StoreErrorCode;
import com.youthexpedition.azit.modules.store.fixture.ProductFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    private static final Long PRODUCT_ID = ProductFixture.PRODUCT_ID;
    private static final Long SKU_ID = ProductFixture.SKU_ID;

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
        given(loadProductPort.findById(PRODUCT_ID)).willReturn(Optional.of(ProductFixture.product()));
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
        given(loadProductPort.findById(PRODUCT_ID)).willReturn(Optional.of(ProductFixture.product()));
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
        given(loadProductPort.findById(PRODUCT_ID)).willReturn(Optional.of(ProductFixture.productWithSkus(SKU_ID, otherSkuId)));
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
        given(loadProductPort.findById(PRODUCT_ID)).willReturn(Optional.of(ProductFixture.product()));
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
}
