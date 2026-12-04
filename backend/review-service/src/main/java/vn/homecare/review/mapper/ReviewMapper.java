package vn.homecare.review.mapper;

import java.math.BigDecimal;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.review.dto.response.ReputationScoreResponse;
import vn.homecare.review.dto.response.ReviewModerationItemResponse;
import vn.homecare.review.dto.response.ReviewResponse;
import vn.homecare.review.entity.ReputationScore;
import vn.homecare.review.entity.Review;

/** Review and ReputationScore mappers (NM-0286). */
@Mapper(componentModel = "spring", imports = BigDecimal.class)
public interface ReviewMapper {

    @Mapping(target = "id", source = "review.id")
    @Mapping(target = "targetType", expression = "java(review.getTargetType().name())")
    @Mapping(target = "status", expression = "java(review.getStatus().name())")
    ReviewResponse toResponse(Review review, boolean suggestComplaint);

    @Mapping(target = "targetType", expression = "java(review.getTargetType().name())")
    @Mapping(target = "status", expression = "java(review.getStatus().name())")
    ReviewModerationItemResponse toModerationItem(Review review);

    ReputationScoreResponse toReputationResponse(ReputationScore score);
}
