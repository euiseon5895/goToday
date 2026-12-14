package kr.co.gotoday.vendor;

import java.io.File;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import kr.co.gotoday.content.ContentScheduleVO;
import kr.co.gotoday.content.ContentVO;
import kr.co.gotoday.reservation.ReservationMapper;
import kr.co.gotoday.reservation.VendorReservationListDTO;
import kr.co.gotoday.reservation.VendorReservationSearchDTO;
import util.PageInfo;

@Service
public class VendorServiceImpl implements VendorService {
	@Autowired
	private VendorMapper vendorMapper;
	@Autowired
	private ReservationMapper reservationMapper;
	@Value("${upload.path}")
	private String uploadPath;

	private static final Set<String> ALLOWED_IMAGE_EXTS = Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp");
	private static final long MAX_SCHEDULE_DAYS = 365;

	private String savePosterFile(MultipartFile file) {
		String org = file.getOriginalFilename();
		if (org == null || !org.contains(".")) {
			throw new IllegalArgumentException("이미지 확장자가 올바르지 않습니다.");
		}
		String ext = org.substring(org.lastIndexOf(".")).toLowerCase(Locale.ROOT);
		if (!ALLOWED_IMAGE_EXTS.contains(ext)) {
			throw new IllegalArgumentException("허용되지 않은 파일 형식입니다: " + ext);
		}
		File dir = new File(uploadPath, "poster");
		if (!dir.exists()) {
			dir.mkdirs();
		}
		String filename = UUID.randomUUID().toString() + ext;
		try {
			file.transferTo(new File(dir, filename));
			return "/upload/poster/" + filename;
		} catch (Exception e) {
			throw new RuntimeException("포스터 저장 중 오류가 발생했습니다.", e);
		}
	}

	@Override
	@Transactional
	public int createContent(ContentVO contentVo, ContentScheduleVO contentScheduleVO, MultipartFile file,
			HttpServletRequest request, List<String> timeList, Integer total_ticket) {
		// 상시전시 에러 예방 코드
		if (contentScheduleVO == null) {
			contentScheduleVO = new ContentScheduleVO();
		}
		if (file != null && !file.isEmpty()) {
			contentVo.setMain_image_path(savePosterFile(file));
		}
		int r = vendorMapper.createContent(contentVo);

		if (r <= 0)
			return 0;

		if (timeList == null || timeList.isEmpty() || total_ticket == null)
			return r;

		int contentId = contentVo.getContent_id();

		// 시간대가 있을 때만 반복
		LocalDate startDate = LocalDate.parse(contentVo.getStart_at());
		LocalDate endDate = LocalDate.parse(contentVo.getEnd_at());
		if (endDate.isBefore(startDate) || ChronoUnit.DAYS.between(startDate, endDate) > MAX_SCHEDULE_DAYS) {
			throw new IllegalArgumentException("일정 기간은 최대 365일 이내여야 합니다.");
		}

		for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {

			String day = date.toString(); // yyyy-MM-dd

			for (String time : timeList) {
				if (time == null || time.trim().isEmpty())
					continue;

				contentScheduleVO.setContent_id(contentId);
				contentScheduleVO.setScheduled_at(day);
				contentScheduleVO.setTime_zone(time);
				contentScheduleVO.setCurrent_ticket(total_ticket);
				contentScheduleVO.setTotal_ticket(total_ticket);

				vendorMapper.createSchedule(contentScheduleVO);
			}
		}
		return r;
	}
	
	@Override
	public List<ContentVO> getAllContentForFilter(int userId) {
	    return vendorMapper.selectAllContentForFilter(userId);
	}

	@Override
	public Map<String, Object> getFilterList(int user_id, String keyword, String status, Integer page) {
		int pageSize = 5;
		int blockSize = 5;

		Map<String, Object> param = new HashMap<>();
		param.put("user_id", user_id);
		param.put("keyword", keyword);
		param.put("status", status);

		int count = vendorMapper.selectContentListCount(param);

		PageInfo pageInfo = PageInfo.of(count, page, pageSize, blockSize);
		param.put("offset", PageInfo.offset(page, pageSize));
		param.put("pageSize", pageSize);
		
		List<ContentVO> list = vendorMapper.selectContentList(param);

		Map<String, Object> result = new HashMap<>();
		result.put("list", list);
		result.put("pageInfo", pageInfo);
		return result;
	}

	@Override
	public Map<String, Object> findReservationByVendor(VendorReservationSearchDTO dto) {
		List<VendorReservationListDTO> list = reservationMapper.findReservationByVendor(dto);

		Map<String, Object> result = new HashMap<>();
		result.put("list", list);

		return result;
	}

	@Override
	public ContentVO getContent(Integer content_id) {
		return vendorMapper.selectContentOne(content_id);
	}

	@Override
	public List<ContentScheduleVO> getContentSchedule(Integer content_id) {
		List<ContentScheduleVO> list = vendorMapper.selectContentScheduleList(content_id);
		// 중복 제거
		Map<String, ContentScheduleVO> uniqueMap = new HashMap<>();

		for (ContentScheduleVO vo : list) {
			String time = vo.getTime_zone();
			if (time == null || time.trim().isEmpty())
				continue;

			// 최초 1개만 저장
			uniqueMap.putIfAbsent(time, vo);
		}
		return List.copyOf(uniqueMap.values());
	}

	@Override
	@Transactional
	public int updateContent(ContentVO contentVo, ContentScheduleVO contentScheduleVO, MultipartFile file,
			HttpServletRequest request, List<String> timeList, Integer total_ticket) {

		if (contentVo == null) {
			return 0;
		}
		ContentVO origin = vendorMapper.selectContentOne(contentVo.getContent_id());
		if (origin == null || origin.getUser_id() != contentVo.getUser_id()) {
			return 0;
		}
		if (file != null && !file.isEmpty()) {
			contentVo.setMain_image_path(savePosterFile(file));
		} else {
			contentVo.setMain_image_path(origin.getMain_image_path());
		}
		int r = vendorMapper.updateContent(contentVo);

		if (r <= 0)
			return 0;

		return r;
	}

	@Override
	public int updateReservationStatus(int reservation_id) { 
		return reservationMapper.updateReservationStatusById(reservation_id);
	}
	
	@Override
	public Integer findReservationWithVendorMoblieStatus(int reserve_id) { 
		return reservationMapper.findReservationWithVendorMoblieStatus(reserve_id);
	}
	
	@Override
	public VendorReservationListDTO findReservationByVendorMobile(int reserve_id) { 
		return reservationMapper.findReservationByVendorMobile(reserve_id);
	}
	
	
}
