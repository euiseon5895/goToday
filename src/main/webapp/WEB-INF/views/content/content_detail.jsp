<%@ page language="java" contentType="text/html; charset=UTF-8"
	pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c"%>
<!DOCTYPE html>
<html lang="ko">
<head>
<meta charset="UTF-8" />
<title>GoToday | ${content.title}</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/content_detail.css">
<script src="https://code.jquery.com/jquery-3.7.1.min.js"></script>
<script
	src='https://cdn.jsdelivr.net/npm/fullcalendar@6.1.8/index.global.min.js'></script>


<script>
// FlashAttribute로 보낸 "msg"가 있다면 alert을 띄웁니다.
var msg = "${msg}";
if(msg) {
    alert(msg);
}
$(function() {
      //탭전환
      $(".tab-item").click(function() {
      	// 클릭한 탭의 순서 (0, 1, 2)
      	const index = $(this).index(); 
      	//탭 이름 
      	const tabCategory=$(this).data("type");
      	const content_id=$("#content_id").val();
      	
      	const urlParams = new URLSearchParams(window.location.search);
      	const inquiryPage = urlParams.get("inquiryPage") || 1;

          //활성화 스타일 변경 (누르면 그 페이지에 맞게 띄움)
      	$(".tab-item").removeClass("active");
          $(this).addClass("active");
          
          // 패널 표시 전환 -> 모든패널을 숨기고 클릭한 순서에 맞는거만 보여줌 
          $(".tab-panel").removeClass("active").hide();
          const currentPanel = $(".tab-panel").eq(index);
          currentPanel.addClass("active").show();
          
          if(tabCategory !== "detail" && tabCategory !=="review") {   
          //패널 가시성 조절
          
          $.ajax({
          	url: "${pageContext.request.contextPath}/detail/tab/"+tabCategory,
          	type:"GET", //목록 조회는 get
          	data:{
          		content_id:content_id,
          		inquiryPage: inquiryPage
          	},
          	success:function(data){
          		 currentPanel.html(data);
          	}
          	
          	
          })
          }

    
      });
      //  문의사항 페이지네이션(AJAX) - 탭 내부에서 동작
      $(document).on("click", ".inquiry-page", function(e){
        e.preventDefault();

        const page = $(this).data("page");
        const content_id = $("#content_id").val();

        $.ajax({
          url: "${pageContext.request.contextPath}/detail/tab/inquiry",
          type: "GET",
          data: { content_id: content_id, inquiryPage: page },
          success: function(html){
            // inquiry 탭 패널(3번째)만 갱신
            $(".tab-panel").eq(2).html(html);

            // 주소만 바꾸기(새로고침 없음)
            history.replaceState(null, "", "?tab=inquiry&inquiryPage=" + encodeURIComponent(page));
          }
        });
      });

      
  	//이전페이지로 이동한 것처럼 
  	const urlParams = new URLSearchParams(window.location.search);
      const tabName = urlParams.get('tab');

      if (tabName === 'inquiry') {
          // 탭 메뉴 중에서 inquiry 타입을 찾아서 클릭 시뮬레이션
          $(".tab-item[data-type='inquiry']").trigger("click");
          
          $('html, body').animate({
              scrollTop: $(".tab-wrapper").offset().top - 100
          }, 300);
      }
      let selectedDate = null;
      let selectedTime = null;
      let scheduleId = null;

      if("${content.content_id}"=='' ) {
      	$(".container").hide();
      	setTimeout(function() {
              alert("해당 콘텐츠를 찾을 수 없습니다.");
          }, 10);
          return;
      }
        const isReservable= "${content.contentReservation}" === "1" ? 1:0;
        if(isReservable==0) {$(".btn-reserve").prop("disabled", true)
     							 			  .addClass("is-disabled")
    							    $("#btn-reservation-detail").html("이 컨텐츠는 현장 대기만 가능하므로, 예매가 불가합니다.");
        }
        else{
      	  $("#btn-reservation-detail").hide();
  }
        
    // 달력 로드
    const calendarEl = document.getElementById('calendar');
    if (calendarEl) {
    	
    	// 1. JSP 변수에서 시작일과 종료일 가져오기 (문자열 자르기 포함)
        const startDate = "${content.start_at}".substring(0, 10);
        const endDate = "${content.end_at}".substring(0, 10);
        const today = new Date().toISOString().slice(0,10);
     // 2. 종료일 포함(inclusive)을 위해 하루 더하기
        // JS의 Date 객체는 현재 지역 시간을 기준으로 하므로 시간 오차를 방지하기 위해 
        // 단순 날짜 더하기 로직을 사용합니다.
        let endDateObj = new Date(endDate);
        endDateObj.setDate(endDateObj.getDate() + 1);
        
        
     // yyyy-mm-dd 형식으로 변환
        let finalEndDate = endDateObj.toISOString().substring(0, 10);
     
        const calendar = new FullCalendar.Calendar(calendarEl, {
            initialView: 'dayGridMonth',
            locale: 'ko',
            timeZone: 'local',     // 한국시간기준으로 바꿔주는것
            height: 'auto',
            headerToolbar: { left: 'prev', center: 'title', right: 'next' },
      
         // 3. 전시 기간 배경색 입히기 (핑크색)
            events: [
                {
                    start: startDate,
                    end: finalEndDate,
                    display: 'background',
                    backgroundColor: '#ffe3ee', // 연한 핑크색
                    allDay: true
                }
            ],
            dateClick: function(info) {
            	// 모든 날짜 클릭 가능
                $(".fc-daygrid-day").css("background", ""); // 이전 선택 초기화
                $(info.dayEl).css("background", "rgba(77, 195, 255, 0.3)"); // 클릭한 날짜 강조
               const todayDate= new Date();
               todayDate.setHours(0, 0, 0, 0);  
                if(info.date<todayDate){
            		alert("지난 날짜는 불가합니다. 다른 날짜를 선택해주세요.");
            		return;
            	}
                
                selectedDate = info.dateStr;
                fetchTimes(selectedDate);
            }
        });
        calendar.render();
    }

    // 시간 조회
    function fetchTimes(date) {
        $.ajax({
            url: "${pageContext.request.contextPath}/schedule/time",
            data: { content_id: $("#content_id").val(), scheduled_at: date },
            success: function(res) {
                let html = `<span class="time-title">\${date} 시간 선택</span>`;
                if(!res || res.length === 0) {
                    html += "<p style='font-size:12px; color:#999; margin-top:20px;'>예정된 회차가 없습니다.</p>";
                } else {
                    res.forEach(sch => {
                    	const isSoldOut = sch.current_ticket === 0;
                        const disabledAttr = isSoldOut ? 'disabled' : '';
                        const soldOutClass = isSoldOut ? 'sold-out' : '';
                        const ticketText = isSoldOut ? '매진' : `\${sch.current_ticket}석`;
                        
                    	
                        html += `
                            <label class="time-option \${soldOutClass}">
                                <input type="radio" name="sch_radio" data-id="\${sch.schedule_id}" data-time="\${sch.time_zone}">
                                <span style="flex:1; margin-left:10px;">\${sch.time_zone}</span>
                                <span style="font-size:12px; \${isSoldOut ? 'color:#e74c3c; font-weight:bold;' : ''}">\${ticketText}</span>
                            </label>`;
                    });
                }
                $(".reservation_timezone").html(html);
                selectedTime = null;
                scheduleId = null;
                
                $(".time-option.sold-out").on("click", function(e) {
                    e.preventDefault();
                    alert("해당 시간대는 매진되었습니다.");
                    return false;
                });
            }
        });
    }

    $(document).on("change", "input[name='sch_radio']", function() {
        selectedTime = $(this).data("time");
        scheduleId = $(this).data("id");
    });
    

 
	
    //추가-의선 캘박 
    $(".btn-save-cal").click(function() {
        // 1. 변수에 값이 있는지 확인
        if(!selectedDate) {
            alert("관람하실 날짜를 먼저 선택해주세요.");
            return;
        }

        const contentId = $("#content_id").val();
        
        // 2. 캘린더 패키지로 데이터 전송 (AJAX)
        $.ajax({
            url: "${pageContext.request.contextPath}/calendar/add", 
            type: "POST",
            contentType: "application/json",
            data: JSON.stringify({
                "contentId": contentId,
                "date": selectedDate,  // 변수에 저장된 날짜 (예: 2026-01-20)
                "time": selectedTime   
            }),
            success: function(res) {
                if (res.success) {
                    alert("📅 " + res.msg); // "나의 캘린더에 저장되었습니다!"
                } else {
                    alert(res.msg); // "로그인이 필요합니다." 
                    if (res.msg.includes("로그인")) {
                        location.href = "${pageContext.request.contextPath}/member/login";
                    }
                }
            },
            error: function() {
                alert("서버 통신 중 오류가 발생했습니다.");
            }
        });
    });
    
    // 예매하기
    $(".btn-reserve").click(function() {
        if(!selectedDate || !selectedTime || !scheduleId) {
            alert("날짜와 시간을 선택해주세요.");
            return;
        }
    
        $.post("${pageContext.request.contextPath}/reserve/schedule.do", {
            content_id: $("#content_id").val(),
            reserved_for_at: selectedDate,
            time_zone: selectedTime,
            schedule_id: scheduleId,
            content_time: "${content.content_time}"        
        	}).done(function(res){
        	if (res === "OK") {
	       		location.href = "${pageContext.request.contextPath}/reserve/quantity.do";
            } else {
                alert(res);
            }
        }).fail(function(res){
        	const msg = res && res.responseText;
            alert(msg || "예약 요청 중 오류가 발생했습니다.");
        });
    });

    // 좋아요 토글 - 깨짐 방지를 위해 코드로 변경
    $("#likeBtn").click(function() {
    	const userRole = "${loginSess.role}"; 
        
        if (userRole === "1") {
            alert("관리자 계정은 '좋아요' 기능을 이용할 수 없습니다.");
            return; // AJAX 실행 방지
        }
    	const heart = $(this).find(".heart-icon");
        const count = $(this).find(".like-count-num");
        const content_id = heart.data("content-id");
       
        $.ajax({
            url: "${pageContext.request.contextPath}/heart",
            type: "POST",
            contentType: 'application/json',
            data: JSON.stringify({ content_id: content_id }),
            success: function(res) {
                if (!res) {
                    alert("로그인이 필요한 서비스입니다.");
                    location.href = "${pageContext.request.contextPath}/member/login";
                    return;
                }
                // JavaScript에서도 코드로 변경
                if (res.liked == 1) {
                    heart.html("&#x1F499;"); // 파란 하트
                    $("#likeBtn").addClass("active-liked");
                } else {
                    heart.html("&#x1F90D;"); // 흰 하트
                    $("#likeBtn").removeClass("active-liked");
                }
                count.text(res.count_num);
            },
            error: function() {  }
        });
    });
    //트위터 클릭시 해당 프로필로 이동 . 근데 만약 트위터 주소가 없으면 버튼 블락 처리해야하지 않을까? 클릭을 못하도록 . 
    	if("${content.x_url}"=="")$("#x").hide();
    	if("${content.instagram_url}"=="") $("#ig").hide();
    	$("#x").click(function(){
    		window.location.href= "${content.x_url}";
    	})
    	$("#ig").click(function(){
    		window.location.href= "${content.instagram_url}";
    	})
    	

  // url 공유 -> web share API
$("#link").click(async function() { // async 사용 해야하는 이유
    const shareData = {
        title: "GoToday ! " + "${content.title}", 
        text: "멋진 전시/팝업 정보를 확인해보세요!", 
        url: window.location.href 
    };

    try {
        if (navigator.share) {
            await navigator.share(shareData);
        } else {
            
            const tempInput = document.createElement("input");
            document.body.appendChild(tempInput);
            tempInput.value = window.location.href;
            tempInput.select();
            document.execCommand("copy");
            document.body.removeChild(tempInput);
            alert("주소가 복사되었습니다.");
        }
    } catch(err) {
        console.log("공유하기 에러 발생:", err);
    }
});
    	
    	
    	
    //예약 처리 여부 -> 만약 상태가 종료이면 reservation-div를 hidden처리
   $(document).ready(function() {
    // 1. data-status 값을 가져옴
    const contentStatus = $("#confirmStatus").data("status");
    
    
    if(contentStatus === "STATUS_CLOSED" || contentStatus === "종료") {
    	$(".reservation-div").html(`
    	        <div style="background: #f8f9fa; padding: 40px; text-align: center; border-radius: 10px; border: 1px dashed #ccc;">
    	            <p style="font-size: 18px; font-weight: bold; color: #999;">🔒 관람이 종료된 콘텐츠입니다.</p>
    	            <p style="font-size: 14px; color: #bbb; margin-top: 10px;">다음에 더 좋은 전시로 찾아뵙겠습니다.</p>
    	        </div>
    	    `);
    }
});
    

});

    //  상세 페이지 들어갔을 때 최근본페이지 기능에 넣으려고 만든 부분
	document.addEventListener("DOMContentLoaded", function () {
  		if (window.GoTodayRecentViewed) {
    		GoTodayRecentViewed.add({
      		id: "${content.content_id}",
      		title: "${content.title}",
            image: "<c:url value='${content.main_image_path}'/>",
      		url: "${pageContext.request.contextPath}/detail/${content.content_id}",
      		location: "${content.location}"
    		});
  		}
	});


</script>
</head>
<body>
	<%@ include file="/WEB-INF/views/common/header.jsp" %>
	<%@ include file="/WEB-INF/views/common/recentViewed.jspf" %>


	<div class="container">
		<div class="breadcrumb">
			콘텐츠 > ${content.contentKindName} > <span>#${content.category}</span>
		</div>

		<div class="content-title-area">
			<div>
				<h1>${content.title}</h1>
				<p style="margin-top: 8px; color: var(--text-gray);">${content.start_at.substring(0,10)}
					~ ${content.end_at.substring(0,10)}  |  ${content.location} 📍</p>
			</div>
			<div class="sns-group">
				<img src="https://cdn-icons-png.flaticon.com/512/5968/5968958.png"
					alt="X" style="width: 22px; margin-left: 10px;" id="x"> <img
					src="https://cdn-icons-png.flaticon.com/512/1384/1384031.png"
					alt="IG" style="width: 22px; margin-left: 10px;" id="ig"> <img
					src="https://cdn-icons-png.flaticon.com/512/1358/1358023.png"
					alt="Link" style="width: 22px; margin-left: 10px;"id="link">
			</div>
		</div>

		<div class="main-box">
			<section class="poster-side">
				<img class="poster-img"
					src="${pageContext.request.contextPath}${content.main_image_path}"
					alt="포스터">
					<c:if test="${loginSess.role!=1}">
				<button type="button"
					class="poster-like-btn ${content.liked == 1 ? 'active-liked' : ''}"
					id="likeBtn">
					<span class="heart-icon" data-content-id="${content.content_id}">
						<c:choose>
							<c:when test="${content.liked == 1}">&#x1F499;</c:when>
							<c:otherwise>&#x1F90D;</c:otherwise>
						</c:choose>
					</span> <span class="like-count-num">${content.like_count}</span>
				</button>
				</c:if>
				<c:if test="${loginSess.role==1}">
				<button type="button" class="poster-like-btn" style="cursor: default; opacity: 0.8;">
                <span class="heart-icon">
                    <c:choose>
                        <c:when test="${content.liked == 1}">&#x1F499;</c:when>
                        <c:otherwise>&#x1F90D;</c:otherwise>
                    </c:choose>
                </span> 
                <span class="like-count-num">${content.like_count}</span>
            </button>
				</c:if>
			</section>

			<section class="info-side">
				<table class="info-table">
					<tr>
						<th>소개</th>
						<td>${content.description}</td>
					</tr>
					<tr>
						<th>관람료</th>
						<td>성인 ${content.adult_price}원 / 청소년 ${content.teen_price}원</td>
					</tr>
					<tr>
						<th>운영시간</th>
						<td>${content.content_time}</td>
					</tr>
					<tr>
						<th>수령방법</th>
						<td>${content.reservationTypeLabel}</td>
					</tr>
					<tr>
						<th>상태</th>
						<td id="confirmStatus" data-status="${content.contentStatusCurrent}">${content.contentStatusCurrent}</td>
					</tr>
				</table>
				<div class="reservation-div">
				<div class="reserve-section">
					<div id="calendar"></div>
					<div class="time-selector">
						<div class="reservation_timezone">
							<span class="time-title">시간대 선택</span>
							<p style="font-size: 12px; color: #999; margin-top: 20px;">먼저
								달력에서 날짜를 선택해주세요.</p>
						</div>
					</div>
				</div>

				<div class="action-btns">
					<input type="hidden" id="content_id" value="${content.content_id}">
					<button class="btn-reserve">예매하기</button>
					<button class="btn-save-cal">캘린더 저장</button>
				</div>
				</div>
				<div id="btn-reservation-detail">
				
				</div>
			</section>
		</div>

		<div class="tab-wrapper">
			<ul class="tab-menu">
				<li class="tab-item active" data-type="detail">상세정보</li>
				<li class="tab-item" data-type="review">리뷰</li>
				<li class="tab-item" data-type="inquiry">문의사항</li>
			</ul>

			<div class="tab-content">
				<section class="tab-panel active">
					<div class="detail-content">${content.detail_description}</div>
					<img
						src="${pageContext.request.contextPath}${content.main_image_path}"
						class="detail-img">
				</section>
				<section class="tab-panel">
					<jsp:include page="/WEB-INF/views/review/review_list_by_content.jsp" />
				</section>
				<section class="tab-panel">
				<div class="spinner"></div>
   				     문의사항을 불러오고 있습니다...
  			  </section>
			</div>
		</div>
	</div>
</body>
</html>
