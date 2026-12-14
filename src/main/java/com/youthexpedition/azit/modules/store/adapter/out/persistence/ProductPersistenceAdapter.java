package com.youthexpedition.azit.modules.store.adapter.out.persistence;

import com.youthexpedition.azit.infrastructure.common.query.CursorPageQuery;
import com.youthexpedition.azit.infrastructure.common.response.SliceResponse;
import com.youthexpedition.azit.infrastructure.config.CacheConfig;
import com.youthexpedition.azit.infrastructure.exception.BusinessException;
import com.youthexpedition.azit.modules.store.adapter.out.persistence.mapper.ProductMapper;
import com.youthexpedition.azit.modules.store.adapter.out.persistence.repository.ProductRepository;
import com.youthexpedition.azit.modules.store.adapter.out.persistence.repository.ProductSkuRepository;
import com.youthexpedition.azit.modules.store.application.port.out.LoadProductPort;
import com.youthexpedition.azit.modules.store.application.port.out.SaveProductPort;
import com.youthexpedition.azit.modules.store.application.port.out.query.CheckoutItemDto;
import com.youthexpedition.azit.modules.store.application.port.out.query.ProductSummaryDto;
import com.youthexpedition.azit.modules.store.domain.model.Product;
import com.youthexpedition.azit.modules.store.domain.model.enums.StoreErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ProductPersistenceAdapter implements LoadProductPort, SaveProductPort {
    private final ProductRepository productRepository;
    private final ProductSkuRepository productSkuRepository;
    private final ProductMapper productMapper;

    // 모든 회원에게 동일한 데이터이므로 로컬 캐시 적용, 품절 여부는 TTL만큼 늦게 반영될 수 있음
    @Override
    @Cacheable(value = CacheConfig.PRODUCT_LIST, sync = true) // 만료 시 동시 요청이 DB로 몰리지 않도록 한 번만 조회
    public SliceResponse<ProductSummaryDto> findProducts(CursorPageQuery query) {
        return productRepository.findProducts(query);
    }

    // 추후 어드민에서 상품 수정하는 api 구현될 경우 @CacheEvict 적용 필요
    @Override
    @Cacheable(value = CacheConfig.PRODUCT_DETAIL, unless = "#result == null") // 존재하지 않는 상품은 캐싱하지 않음
    public Optional<Product> findById(Long productId) {
        return productRepository.findByIdWithAllDetails(productId)
                .map(productMapper::toDomain);
    }

    @Override
    public Map<Long, Integer> findStockQuantities(Long productId) {
        return productRepository.findStockQuantities(productId);
    }

    @Override
    public Optional<Product> findByIdForCart(Long productId) {
        return productRepository.findByIdForCart(productId)
                .map(productMapper::toDomain);
    }

    @Override
    public void decreaseStock(Long skuId, int quantity) {
        int updatedCount = productSkuRepository.decreaseStock(skuId, quantity);
        if (updatedCount == 0) {
            // 업데이트된 행이 0개일 경우: 재고가 부족하거나 SKU가 없음
            throw new BusinessException(StoreErrorCode.OUT_OF_STOCK);
        }
    }

    @Override
    public void increaseStock(Long skuId, int quantity) {
        productSkuRepository.increaseStock(skuId, quantity);
    }

    @Override
    public Optional<CheckoutItemDto> findProductInfoBySkuId(Long skuId, int quantity) {
        return productRepository.findProductInfoBySkuId(skuId, quantity);
    }
}
