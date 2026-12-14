package util;

import java.io.PrintWriter;
import java.net.URI;
import java.net.URLEncoder;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import kr.co.gotoday.user.UserVO;

@Component
public class LoginInterceptor implements HandlerInterceptor {

	@Override
	public boolean preHandle(HttpServletRequest request,
			HttpServletResponse response,
			Object handler) throws Exception {
		HttpSession sess = request.getSession(false);
		UserVO login = (sess != null) ? (UserVO) sess.getAttribute("loginSess") : null;

		if (login != null) {
			return true;
		}

		if (isAjaxOrJsonRequest(request)) {
			response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
			response.setContentType("application/json; charset=UTF-8");
			PrintWriter out = response.getWriter();
			out.print("{\"success\":false,\"code\":\"NO_AUTH\",\"message\":\"로그인이 필요합니다.\"}");
			out.flush();
			return false;
		}

		String contextPath = request.getContextPath();
		String redirectUrl = extractSafeRedirect(request.getHeader("Referer"), request.getServerName(), contextPath);
		String encodedUrl = URLEncoder.encode(redirectUrl, "UTF-8");

		response.setContentType("text/html; charset=utf-8");
		PrintWriter out = response.getWriter();
		out.print("<script>");
		out.print("alert('로그인 후 사용 가능합니다.');");
		out.print("top.location.href='" + contextPath + "/member/login?redirect=" + encodedUrl + "';");
		out.print("</script>");
		out.flush();
		return false;
	}

	static boolean isAjaxOrJsonRequest(HttpServletRequest request) {
		String requestedWith = request.getHeader("X-Requested-With");
		if ("XMLHttpRequest".equalsIgnoreCase(requestedWith)) {
			return true;
		}
		String accept = request.getHeader("Accept");
		if (accept != null && accept.contains("application/json") && !accept.contains("text/html")) {
			return true;
		}
		String contentType = request.getContentType();
		return contentType != null && contentType.toLowerCase().contains("application/json");
	}

	static String extractSafeRedirect(String referer, String serverName, String contextPath) {
		if (referer == null || referer.isEmpty()) {
			return "/main";
		}
		try {
			URI uri = URI.create(referer);
			if (uri.getHost() != null && serverName != null && !uri.getHost().equalsIgnoreCase(serverName)) {
				return "/main";
			}
			String path = uri.getRawPath();
			if (path == null || !path.startsWith("/") || path.startsWith("//")) {
				return "/main";
			}
			if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
				path = path.substring(contextPath.length());
				if (path.isEmpty()) {
					path = "/main";
				}
			}
			String query = uri.getRawQuery();
			return (query != null && !query.isEmpty()) ? path + "?" + query : path;
		} catch (IllegalArgumentException e) {
			return "/main";
		}
	}
}






