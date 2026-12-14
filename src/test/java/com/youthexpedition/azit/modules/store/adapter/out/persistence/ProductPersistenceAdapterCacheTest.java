package com.youthexpedition.azit.modules.store.adapter.out.persistence;

import com.youthexpedition.azit.infrastructure.common.query.CursorPageQuery;
import com.youthexpedition.azit.infrastructure.common.response.SliceResponse;
import com.youthexpedition.azit.infrastructure.config.CacheConfig;
import com.youthexpedition.azit.modules.store.adapter.out.persistence.entity.ProductEntity;
import com.youthexpedition.azit.modules.store.adapter.out.persistence.mapper.ProductMapper;
import com.youthexpedition.azit.modules.store.adapter.out.persistence.repository.ProductRepository;
import com.youthexpedition.azit.modules.store.adapter.out.persistence.repository.ProductSkuRepository;
import com.youthexpedition.azit.modules.store.application.port.out.LoadProductPort;
import com.youthexpedition.azit.modules.store.domain.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringJUnitConfig({CacheConfig.class, ProductPersistenceAdapter.class})
class ProductPersistenceAdapterCacheTest {

    @Autowired
    private LoadProductPort loadProductPort;
    @Autowired
    private CacheManager cacheManager;

    @MockitoBean
    private ProductRepository productRepository;
    @MockitoBean
    private ProductSkuRepository productSkuRepository;
    @MockitoBean
    private ProductMapper productMapper;

    @BeforeEach
    void clearCaches() {
        cacheManager.getCacheNames().forEach(name -> cacheManager.getCache(name).clear());
    }

    @Test
    void findProducts_queriesOnce_whenSameQuery() {
        // given
        given(productRepository.findProducts(any())).willReturn(new SliceResponse<>(List.of(), false, null));

        // when
        loadProductPort.findProducts(CursorPageQuery.of(null, 20));
        loadProductPort.findProducts(CursorPageQuery.of(null, 20));

        // then
        verify(productRepository, times(1)).findProducts(any());
    }

    @Test
    void findProducts_queriesSeparately_whenCursorOrSizeDiffers() {
        // given
        given(productRepository.findProducts(any())).willReturn(new SliceResponse<>(List.of(), false, null));

        // when
        loadProductPort.findProducts(CursorPageQuery.of(null, 20));
        loadProductPort.findProducts(CursorPageQuery.of(5L, 20));
        loadProductPort.findProducts(CursorPageQuery.of(null, 10));

        // then
        verify(productRepository, times(3)).findProducts(any());
    }

    @Test
    void findById_queriesOnce_whenProductExists() {
        // given
        ProductEntity entity = ProductEntity.builder().id(1L).build();
        given(productRepository.findByIdWithAllDetails(1L)).willReturn(Optional.of(entity));
        given(productMapper.toDomain(entity)).willReturn(Product.builder().id(1L).build());

        // when
        loadProductPort.findById(1L);
        Optional<Product> cached = loadProductPort.findById(1L);

        // then
        assertThat(cached).get().extracting(Product::getId).isEqualTo(1L);
        verify(productRepository, times(1)).findByIdWithAllDetails(1L);
    }

    @Test
    void findById_queriesAgain_whenProductNotFound() {
        // given
        given(productRepository.findByIdWithAllDetails(1L)).willReturn(Optional.empty());

        // when
        loadProductPort.findById(1L);
        loadProductPort.findById(1L);

        // then
        verify(productRepository, times(2)).findByIdWithAllDetails(1L);
    }

    @Test
    void findStockQuantities_queriesEveryTime() {
        // given
        given(productRepository.findStockQuantities(1L)).willReturn(Map.of(100L, 5), Map.of(100L, 4));

        // when & then
        assertThat(loadProductPort.findStockQuantities(1L)).containsEntry(100L, 5);
        assertThat(loadProductPort.findStockQuantities(1L)).containsEntry(100L, 4);
    }
}
