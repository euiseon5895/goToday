<%@ page contentType="text/html; charset=UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core"%>
<link
	href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined"
	rel="stylesheet" />
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/admin_sidebar.css">
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/reserve_pay_manage.css">
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/vendor_content_manage.css">
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/vendor_content_create.css">

<aside class="sidebar">
	<div class="sidebar-header">
		<h1 class="logo">GoToday</h1>
		<p class="logo-sub">VENDOR MANAGEMENT</p>
	</div>

	<nav class="sidebar-nav">
		<ul>
			<li class="sidebar-item"><a href="${pageContext.request.contextPath}/vendor/content_manage?"  target="vendorFrame"><span
					class="material-symbols-outlined">dashboard</span> 콘텐츠 관리</a></li>
			<li class="sidebar-item"><a href="${pageContext.request.contextPath}/vendor/reserve_pay_manage?"  target="vendorFrame"><span
					class="material-symbols-outlined">description</span> 예약 관리</a></li>
			<li class="sidebar-item"><a href="${pageContext.request.contextPath}/replyVendor/index?isIframe=true"  target="vendorFrame"><span
					class="material-symbols-outlined">support_agent</span> 관리자 문의하기</a></li>
		
					
			<li class="sidebar-item"><a href="${pageContext.request.contextPath}/mypage/logout"
				onclick="return confirmLogout();"><span
					class="material-symbols-outlined">logout</span> 로그아웃</a></li>
		</ul>
	</nav>

	<div class="sidebar-footer">
		<div class="user-box">
			<p class="user-role">Signed in as</p>
			<div class="name-wrapper user-name-trigger">
				<strong class="user-name"> <c:choose>
						<c:when test="${not empty loginSess}">
		                        <c:out value="${loginSess.name}" />
		                    </c:when>
						<c:otherwise>
		                        잘못된 접근입니다.
		                    </c:otherwise>
					</c:choose>
				</strong> 
				<a href="${pageContext.request.contextPath}/main" class="home-icon-btn" title="메인으로 이동"> <span
					class="material-symbols-outlined">home</span>
				</a>
			</div>
		</div>
	</div>
</aside>

<script>
	const ctx = '${pageContext.request.contextPath}';

	function confirmLogout() {
		if (confirm("로그아웃 하시겠습니까?")) {
			return true;
		} else {
			return false;
		}
	}
    
    document.addEventListener('DOMContentLoaded', function() {
        const sidebarItems = document.querySelectorAll('.sidebar-item');
        const defaultPath = "${pageContext.request.contextPath}/vendor/content_manage";

        sidebarItems.forEach(item => {
            const link = item.querySelector('a');
            const href = link.getAttribute('href');

            // 1. 초기 로드 시 활성화 체크
            if (href.includes(defaultPath)) {
                item.classList.add('active');
            }

            // 2. 클릭 시 활성화 변경
            link.addEventListener('click', function() {
                sidebarItems.forEach(i => i.classList.remove('active'));
                item.classList.add('active');
            });
        });
    });
</script>
