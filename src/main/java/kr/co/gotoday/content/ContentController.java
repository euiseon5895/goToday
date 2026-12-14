package kr.co.gotoday.content;

import java.util.List;

import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import kr.co.gotoday.contentLike.ContentLikeService;
import kr.co.gotoday.review.ReviewService;
import kr.co.gotoday.review.ReviewVO;
import kr.co.gotoday.user.UserVO;

@Controller
public class ContentController {
	// 주입
	@Autowired
	private ContentService contentService;
	@Autowired
	private ContentLikeService contentLikeService;
	@Autowired
	private ReviewService reviewService;
	
	//상세보기 
	@GetMapping("/detail/{content_id}") // @pathVariable @RequestParam 햇갈려...
	public String contentDetail(
			Model model, 
			@PathVariable("content_id") int content_id, 
			@RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "latest") String sortType,
			@RequestParam(required = false) String tab,

			HttpSession session) {
	
		UserVO user = (UserVO) session.getAttribute("loginSess");

		//기업회원이면 그냥 내보냅시다요 
		
		
		Integer user_id = (user != null) ? user.getUser_id() : null;
		//content 
		ContentVO result = contentService.getDetailContents(content_id, user_id);
		if (result == null) {
			model.addAttribute("msg", "존재하지 않는 콘텐츠입니다.");
			model.addAttribute("cmd", "back");
			return "common/return";
		}
		if (user != null) {
	        int like = contentLikeService.checkContentLike(content_id, user.getUser_id());
	        result.setLiked(like);
	    }
		
		
		
		
		
		model.addAttribute("content", result);
		
		//리뷰 탭에 내용 뜨게 하기 위해서 추가함-가빈
		model.addAttribute("reviewList", reviewService.getReviewsByContentPaged(content_id, page, sortType));
	    model.addAttribute("ratingSummary", reviewService.getRatingSummary(content_id));
	    model.addAttribute("avgRatingByTimeZone", reviewService.getAvgRatingByTimeZone(content_id));
		    
		return "content/content_detail";
	}

	// 날짜 조회(.ajax)
	@GetMapping("/schedule/date")
	@ResponseBody
	public List<String> dateReservation(@RequestParam Integer content_id) {
		return contentService.getAvailableDatesByContent(content_id);
	}

	// 시간 조회 (.ajax)
	@GetMapping("/schedule/time")
	@ResponseBody
	public List<ContentScheduleVO> timeReservation(@RequestParam Integer content_id,
			@RequestParam String scheduled_at) {
		return contentService.getAvailableTimesByContent(content_id, scheduled_at);
	}

	//리뷰 더보기 버튼 누르면 해당 경로로 들어옴 -가빈
	@GetMapping("/content/{contentId}/reviews")
	public String loadMoreReviews(
	        @PathVariable int contentId,
	        @RequestParam int page,
	        @RequestParam(defaultValue = "latest") String sortType,
	        Model model) {

	    List<ReviewVO> list = reviewService.getReviewsByContentPaged(contentId, page, sortType);

	    model.addAttribute("reviewList", list);

	    return "review/review_list_by_content";
	}
	
	
}
