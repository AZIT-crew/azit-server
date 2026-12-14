package com.youthexpedition.azit.modules.store.application.port.out;

import com.youthexpedition.azit.infrastructure.common.query.CursorPageQuery;
import com.youthexpedition.azit.infrastructure.common.response.SliceResponse;
import com.youthexpedition.azit.modules.store.application.port.out.query.CheckoutItemDto;
import com.youthexpedition.azit.modules.store.application.port.out.query.ProductSummaryDto;
import com.youthexpedition.azit.modules.store.domain.model.Product;

import java.util.Map;
import java.util.Optional;

public interface LoadProductPort {
    SliceResponse<ProductSummaryDto> findProducts(CursorPageQuery query);
    Optional<Product> findById(Long productId); // 캐시된 값일 수 있으므로 재고는 findStockQuantities로 조회
    Map<Long, Integer> findStockQuantities(Long productId); // SKU ID별 실시간 재고
    Optional<Product> findByIdForCart(Long productId);
    Optional<CheckoutItemDto> findProductInfoBySkuId(Long skuId, int quantity); // 상품 바로 구매
}
