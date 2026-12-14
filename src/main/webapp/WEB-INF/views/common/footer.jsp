<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core"%>
<style>
    .site-footer {
        background-color: #fff;
        border-top: 1px solid #eee;
        padding: 50px 0; 
        color: #666;
        font-family: 'Pretendard', sans-serif;
        padding-top: 20px;
    }

    .footer-container {
        max-width: 1200px;
        margin: 0 auto;
        padding: 0 20px;
        display: flex;
        align-items: flex-start; 
        gap: 50px; 
    }

    .footer-logo {
        flex-shrink: 0; 
        width: 150px;   
    }

    .footer-logo img {
        width: 100%;
        height: auto;
        display: block;
    }

    .footer-content {
        flex: 1;
        font-size: 13px;
        line-height: 1.8;
    }

    .company-name {
        font-size: 15px;
        font-weight: 700;
        color: #333;
        margin-bottom: 10px;
    }

    .info-line {
        display: flex;
        flex-wrap: wrap;
        gap: 0 15px;
        margin-bottom: 2px;
    }

    .info-line span, .info-line a {
        color: #777;
        position: relative;
    }

    .info-line span:not(:last-child)::after {
        content: "";
        display: inline-block;
        width: 1px;
        height: 10px;
        background-color: #ddd;
        margin-left: 15px;
        vertical-align: middle;
    }

    .footer-content a {
        text-decoration: none;
        font-weight: 500;
    }

    .footer-content a:hover {
        text-decoration: underline;
    }

    .copyright {
        margin-top: 15px;
        font-size: 12px;
        color: #aaa;
        letter-spacing: 0.5px;
    }

    .footer-right {
        flex-shrink: 0;
        width: 220px;
        text-align: right;
    }

    .sgi-logo {
        display: flex;
        align-items: center;
        justify-content: flex-end;
        gap: 8px;
        margin-bottom: 8px;
    }

    .sgi-logo img {
        height: 18px;
    }

    .escrow-info {
        font-size: 11px;
        color: #999;
        line-height: 1.5;
    }
</style>

<footer class="site-footer">
    <div class="footer-container">
        <div class="footer-logo">
            <img src="<c:url value='/img/logo3.png'/>" alt="GoToday 로고">
        </div>

        <div class="footer-content">
            <div class="company-name">GoToday</div>
            <div class="info-line">
                <span>전시·팝업스토어 예매 플랫폼</span>
                <span>서울특별시 마포구 월드컵북로4길 77</span>
            </div>
            <div class="info-line">
                <span>문의 : <a href="${pageContext.request.contextPath}/reply/index" style="color: #333; font-weight: 700;">1:1 고객 문의</a></span>
                <span><a href="${pageContext.request.contextPath}/replyVendor/index" style="color: #333; font-weight: 700;">업체 문의</a></span>
            </div>
            <div class="copyright">
                Copyright &copy; GoToday. All Rights Reserved.
            </div>
        </div>

        <div class="footer-right">
            <div class="escrow-info">
                토스페이먼츠 결제 연동 및<br>
                안전 예매 서비스를 제공합니다.
            </div>
        </div>
    </div>
</footer>