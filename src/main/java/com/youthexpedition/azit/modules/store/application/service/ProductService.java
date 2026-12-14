package com.youthexpedition.azit.modules.store.application.service;

import com.youthexpedition.azit.infrastructure.common.response.SliceResponse;
import com.youthexpedition.azit.infrastructure.exception.BusinessException;
import com.youthexpedition.azit.modules.store.application.port.in.ProductUseCase;
import com.youthexpedition.azit.modules.store.application.port.in.dto.ProductDetailResponse;
import com.youthexpedition.azit.modules.store.application.port.in.dto.ProductListResponse;
import com.youthexpedition.azit.infrastructure.common.query.CursorPageQuery;
import com.youthexpedition.azit.modules.store.application.port.out.LoadProductPort;
import com.youthexpedition.azit.modules.store.application.port.out.query.ProductSummaryDto;
import com.youthexpedition.azit.modules.store.application.service.mapper.ProductResponseMapper;
import com.youthexpedition.azit.modules.store.domain.model.Product;
import com.youthexpedition.azit.modules.store.domain.model.enums.StoreErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProductService implements ProductUseCase {
    private final LoadProductPort loadProductPort;
    private final ProductResponseMapper productResponseMapper;

    // 캐시 히트 시 DB 커넥션을 점유하지 않도록 트랜잭션을 적용하지 않음
    @Override
    public SliceResponse<ProductListResponse> getProducts(CursorPageQuery query) {
        SliceResponse<ProductSummaryDto> productSlice = loadProductPort.findProducts(query);

        List<ProductListResponse> responses = productSlice.content().stream()
                .map(productResponseMapper::toListResponse)
                .toList();

        return new SliceResponse<>(responses, productSlice.hasNext(), productSlice.lastId());
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDetailResponse getProduct(Long productId) {
        Product product = loadProductPort.findById(productId)
                .orElseThrow(() -> new BusinessException(StoreErrorCode.PRODUCT_NOT_FOUND));

        // 상품 정보는 캐시될 수 있으므로 재고는 항상 실시간으로 조회
        Map<Long, Integer> stockQuantityMap = loadProductPort.findStockQuantities(productId);
        return productResponseMapper.toDetailResponse(product, stockQuantityMap);
    }
}
