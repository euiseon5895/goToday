package util;

import java.io.PrintWriter;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import kr.co.gotoday.user.UserVO;

@Component
public class AdminInterceptor implements HandlerInterceptor {
	@Override
	public boolean preHandle(HttpServletRequest request,
			HttpServletResponse response,
			Object handler) throws Exception {
		HttpSession sess = request.getSession(false);
		UserVO login = (sess != null) ? (UserVO) sess.getAttribute("loginSess") : null;

		if (login == null || login.getAdmin() != 1) {
			if (LoginInterceptor.isAjaxOrJsonRequest(request)) {
				response.setStatus(HttpServletResponse.SC_FORBIDDEN);
				response.setContentType("application/json; charset=UTF-8");
				PrintWriter out = response.getWriter();
				out.print("{\"success\":false,\"code\":\"NO_ADMIN\",\"message\":\"관리자만 접근 가능합니다.\"}");
				out.flush();
				return false;
			}
			HttpSession session = request.getSession();
			session.setAttribute("flashMessage", "관리자만 접근 가능합니다.");
			response.sendRedirect(request.getContextPath() + "/main");
			return false;
		}
		return true;
	}
}