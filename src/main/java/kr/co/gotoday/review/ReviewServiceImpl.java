package kr.co.gotoday.review;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ReviewServiceImpl implements ReviewService{

	@Autowired
	ReviewMapper reviewMapper;
	
	private static final Logger log =
	        LoggerFactory.getLogger(ReviewServiceImpl.class);
	
	@Override
	public void createReview(ReviewVO reviewVO) {
		int result = reviewMapper.createReview(reviewVO);
		if (result < 1) {
			log.error("[리뷰 등록 실패] reviewVO={}", reviewVO);
			throw new RuntimeException("리뷰 등록 실패!");
		}
	}

	@Override
	public void updateReview(ReviewVO reviewVO) {
		int result = reviewMapper.updateReview(reviewVO);
		if (result < 1) {
			log.error("[리뷰 수정 실패] reviewVO={}", reviewVO);
			throw new RuntimeException("리뷰 수정 실패!");
		}
	}

	@Override
	public void deleteReview(int review_id, int userId) {
		int result = reviewMapper.deleteReview(review_id, userId);
		if (result < 1) {
			log.error("[리뷰 삭제 실패] reviewId={}, userId={}", review_id, userId);
			throw new RuntimeException("리뷰 삭제 실패!");
		}
	}

	@Override
	public ReviewVO findReviewById(int reviewId) {
		return reviewMapper.findOneReviewById(reviewId);
	}

	@Override
	public ReviewVO findReviewByReservationId(int reservationId) {
		return reviewMapper.findReviewByReservationId(reservationId);
	}

	@Override
	public boolean checkReviewExists(int reservationId) {
		return reviewMapper.checkReviewExistsById(reservationId) > 0;
	}

	@Override
	public List<ReviewVO> findReviewsByUserId(int user_id) {
		return reviewMapper.findReviewsByUserId(user_id);
	}

	@Override
	public List<ReviewVO> getReviewsByContentPaged(int content_id, int page, String sortType ) {
		int limit = 5;
	    int offset = (page - 1) * limit;
	    
	    Map<String, Object> map = new HashMap<String, Object>();
	    map.put("content_id", content_id);
	    map.put("limit", limit);
	    map.put("offset", offset);
	    map.put("sortType", sortType );

	    List<ReviewVO> list = reviewMapper.findReviewsByContentIdWithSort(map);

        for (ReviewVO r : list) {
            r.setMaskedEmail(maskEmail(r.getEmail()));
        }

        return list;
	}

	@Override
	public Map<String, Object> getRatingSummary(int content_id) {
		Map<String, Object> row = reviewMapper.findAvgRatingByStar(content_id);
		
	    Map<String, Object> result = new HashMap<>();
	    result.put("totalReviews", toInt(row, "total_reviews"));
	    result.put("avgRating", toDouble(row, "avg_rating"));

	    result.put("rating_5", toInt(row, "rating_5"));
	    result.put("rating_4", toInt(row, "rating_4"));
	    result.put("rating_3", toInt(row, "rating_3"));
	    result.put("rating_2", toInt(row, "rating_2"));
	    result.put("rating_1", toInt(row, "rating_1"));
	    return result;
	}

	private int toInt(Map<String, Object> row, String key) {
		if (row == null) return 0;
		Object val = row.get(key);
		return (val instanceof Number) ? ((Number) val).intValue() : 0;
	}

	private double toDouble(Map<String, Object> row, String key) {
		if (row == null) return 0.0;
		Object val = row.get(key);
		return (val instanceof Number) ? ((Number) val).doubleValue() : 0.0;
	}

	@Override
	public  Map<String, Double> getAvgRatingByTimeZone(int content_id) {
		List<Map<String, Object>> rows = reviewMapper.findAvgRatingByTimeSlot(content_id);

	    Map<String, Double> result = new HashMap<>();
	    for (Map<String, Object> row : rows) {
	        Object zoneObj = row.get("visited_time_zone");
	        Object avgObj  = row.get("avg_rating");

	        if (avgObj == null) continue;

	        String key;
	        if (zoneObj == null || zoneObj.toString().trim().isEmpty()) {
	            key = "always";   // 상시 전시
	        } else {
	            key = zoneObj.toString();
	        }

	        result.put(key, ((Number) avgObj).doubleValue());
	    }
	    return result;
	}
	
	
	@Override
	public List<ReviewVO> findReviewsByUserIdPaged(int user_id, int page, int limit) {
	    int offset = (page - 1) * limit;
	    
	    Map<String, Object> map = new HashMap<>();
	    map.put("user_id", user_id);
	    map.put("limit", limit);
	    map.put("offset", offset);
	    
	    return reviewMapper.findReviewsByUserIdPaged(map);
	}

	@Override
	public int countReviewsByUserId(int user_id) {
	    return reviewMapper.countReviewsByUserId(user_id);
	}
	
	private String maskEmail(String email) {
	    if (email == null || email.length() < 3) return "***";
	    return email.substring(0, 3) + "****";
	}
}
