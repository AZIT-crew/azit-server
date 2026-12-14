package com.youthexpedition.azit.modules.store.adapter.out.persistence.repository;

import com.youthexpedition.azit.infrastructure.common.query.CursorPageQuery;
import com.youthexpedition.azit.infrastructure.common.response.SliceResponse;
import com.youthexpedition.azit.infrastructure.config.QueryDslConfig;
import com.youthexpedition.azit.modules.store.application.port.out.query.ProductSummaryDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:product;MODE=MySQL;NON_KEYWORDS=VALUE",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(QueryDslConfig.class)
class ProductRepositoryTest {

    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("INSERT INTO brand (id, name, created_at, updated_at, created_by, updated_by) VALUES (1, '브랜드', NOW(), NOW(), 1, 1)");
    }

    @Test
    void findProducts_returnsOnlyProductsInStock_whenStockDiffers() {
        // given
        saveProduct(1L, 5);
        saveProduct(2L, 0, 0);  // 전체 품절
        saveProduct(3L);        // SKU 없음
        saveProduct(4L, 0, 1);  // 일부 SKU만 재고 있음

        // when
        SliceResponse<ProductSummaryDto> result = productRepository.findProducts(CursorPageQuery.of(null, 10));

        // then
        assertThat(result.content()).extracting(ProductSummaryDto::id).containsExactly(4L, 1L);
        assertThat(result.content().getFirst())
                .isEqualTo(new ProductSummaryDto(4L, "브랜드", "상품4", 10000L, 10, 9000L, null));
    }

    @Test
    void findProducts_hasNextIsTrue_whenResultExceedsSize() {
        // given
        saveProduct(1L, 1);
        saveProduct(2L, 1);
        saveProduct(3L, 1);

        // when
        SliceResponse<ProductSummaryDto> result = productRepository.findProducts(CursorPageQuery.of(null, 2));

        // then
        assertThat(result.content()).extracting(ProductSummaryDto::id).containsExactly(3L, 2L);
        assertThat(result.hasNext()).isTrue();
        assertThat(result.lastId()).isEqualTo(2L);
    }

    @Test
    void findProducts_hasNextIsFalse_whenResultEqualsSize() {
        // given
        saveProduct(1L, 1);
        saveProduct(2L, 1);

        // when
        SliceResponse<ProductSummaryDto> result = productRepository.findProducts(CursorPageQuery.of(null, 2));

        // then
        assertThat(result.content()).hasSize(2);
        assertThat(result.hasNext()).isFalse();
    }

    @Test
    void findProducts_returnsOlderProducts_whenCursorGiven() {
        // given
        saveProduct(1L, 1);
        saveProduct(2L, 1);
        saveProduct(3L, 1);

        // when
        SliceResponse<ProductSummaryDto> result = productRepository.findProducts(CursorPageQuery.of(3L, 10));

        // then
        assertThat(result.content()).extracting(ProductSummaryDto::id).containsExactly(2L, 1L);
    }

    @Test
    void findProducts_returnsEmptySlice_whenNoProducts() {
        // when
        SliceResponse<ProductSummaryDto> result = productRepository.findProducts(CursorPageQuery.of(null, 10));

        // then
        assertThat(result).isEqualTo(new SliceResponse<>(List.of(), false, null));
    }

    @Test
    void findProducts_usesFirstSlideImageAsThumbnail_whenMultipleImages() {
        // given
        saveProduct(1L, 1);
        saveImage(1L, "/second.jpg", 2, "SLIDE");
        saveImage(1L, "/first.jpg", 1, "SLIDE");
        saveImage(1L, "/detail.jpg", 0, "DETAIL");

        // when
        SliceResponse<ProductSummaryDto> result = productRepository.findProducts(CursorPageQuery.of(null, 10));

        // then
        assertThat(result.content().getFirst().thumbnailImageUrl()).isEqualTo("/first.jpg");
    }

    @Test
    void findStockQuantities_returnsStockOfGivenProduct() {
        // given
        saveProduct(1L, 3, 0);
        saveProduct(2L, 7);

        // when & then
        assertThat(productRepository.findStockQuantities(1L).values()).containsExactlyInAnyOrder(3, 0);
        assertThat(productRepository.findStockQuantities(99L)).isEmpty();
    }

    private void saveProduct(Long id, int... stockQuantities) {
        jdbcTemplate.update("""
                INSERT INTO product (id, brand_id, name, base_price, discount_rate, sale_price, shipping_fee, shipping_lead_time,
                                     created_at, updated_at, created_by, updated_by)
                VALUES (?, 1, ?, 10000, 10, 9000, 3000, 2, NOW(), NOW(), 1, 1)
                """, id, "상품" + id);

        for (int stockQuantity : stockQuantities) {
            jdbcTemplate.update("""
                    INSERT INTO product_sku (product_id, additional_price, stock_quantity, created_at, updated_at, created_by, updated_by)
                    VALUES (?, 0, ?, NOW(), NOW(), 1, 1)
                    """, id, stockQuantity);
        }
    }

    private void saveImage(Long productId, String imageUrl, int sortOrder, String imageType) {
        jdbcTemplate.update("""
                INSERT INTO product_image (product_id, image_url, sort_order, image_type, created_at, updated_at, created_by, updated_by)
                VALUES (?, ?, ?, ?, NOW(), NOW(), 1, 1)
                """, productId, imageUrl, sortOrder, imageType);
    }
}
