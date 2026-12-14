package com.youthexpedition.azit.modules.store.application.port.out.query;

// 상품 목록 조회용
public record ProductSummaryDto(
        Long id,
        String brandName,         // 브랜드 이름
        String name,              // 상품 이름
        Long basePrice,           // 정가
        Integer discountRate,     // 할인율
        Long salePrice,           // 판매가
        String thumbnailImageUrl  // 첫 번째 슬라이드 이미지 (없으면 null)
) {
}
