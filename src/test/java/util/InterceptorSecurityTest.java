package util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import kr.co.gotoday.user.UserVO;

class InterceptorSecurityTest {

	@Test
	void loginInterceptorBlocksUnauthenticatedPostJson() throws Exception {
		LoginInterceptor interceptor = new LoginInterceptor();
		MockHttpServletRequest req = new MockHttpServletRequest("POST", "/payment/cancel.do");
		req.setContentType("application/json");
		MockHttpServletResponse res = new MockHttpServletResponse();

		boolean allowed = interceptor.preHandle(req, res, new Object());

		assertFalse(allowed);
		assertEquals(401, res.getStatus());
		assertTrue(res.getContentAsString().contains("NO_AUTH"));
	}

	@Test
	void loginInterceptorAllowsAuthenticatedUser() throws Exception {
		LoginInterceptor interceptor = new LoginInterceptor();
		MockHttpServletRequest req = new MockHttpServletRequest("POST", "/payment/cancel.do");
		MockHttpSession session = new MockHttpSession();
		UserVO user = new UserVO();
		user.setUser_id(10);
		user.setEmail("user@example.com");
		session.setAttribute("loginSess", user);
		req.setSession(session);
		MockHttpServletResponse res = new MockHttpServletResponse();

		assertTrue(interceptor.preHandle(req, res, new Object()));
	}

	@Test
	void loginInterceptorRejectsExternalReferer() {
		assertEquals("/main", LoginInterceptor.extractSafeRedirect("https://evil.example/phish", "gotoday.kr", ""));
		assertEquals("/main", LoginInterceptor.extractSafeRedirect("//evil.example/phish", "gotoday.kr", ""));
		assertEquals("/detail/42?tab=review", LoginInterceptor.extractSafeRedirect("https://gotoday.kr/detail/42?tab=review", "gotoday.kr", ""));
	}

	@Test
	void adminInterceptorFailsClosedAndRejectsAtLessRegularUser() throws Exception {
		AdminInterceptor interceptor = new AdminInterceptor();

		// 1. Unauthenticated must be blocked
		MockHttpServletRequest anonReq = new MockHttpServletRequest("POST", "/admin/content_request/approve");
		anonReq.addHeader("X-Requested-With", "XMLHttpRequest");
		MockHttpServletResponse anonRes = new MockHttpServletResponse();
		assertFalse(interceptor.preHandle(anonReq, anonRes, new Object()));
		assertEquals(403, anonRes.getStatus());

		// 2. Non-admin with '@' omitted in email must still be blocked
		MockHttpServletRequest spoofReq = new MockHttpServletRequest("GET", "/admin/main");
		MockHttpSession spoofSession = new MockHttpSession();
		UserVO fakeAdmin = new UserVO();
		fakeAdmin.setEmail("fakeadmin");
		fakeAdmin.setAdmin(0);
		spoofSession.setAttribute("loginSess", fakeAdmin);
		spoofReq.setSession(spoofSession);
		MockHttpServletResponse spoofRes = new MockHttpServletResponse();
		assertFalse(interceptor.preHandle(spoofReq, spoofRes, new Object()));

		// 3. Explicit admin == 1 is allowed
		MockHttpServletRequest adminReq = new MockHttpServletRequest("GET", "/admin/main");
		MockHttpSession adminSession = new MockHttpSession();
		UserVO realAdmin = new UserVO();
		realAdmin.setEmail("admin");
		realAdmin.setAdmin(1);
		adminSession.setAttribute("loginSess", realAdmin);
		adminReq.setSession(adminSession);
		assertTrue(interceptor.preHandle(adminReq, new MockHttpServletResponse(), new Object()));
	}

	@Test
	void vendorInterceptorFailsClosedForAnonymousAndRegularUser() throws Exception {
		VendorInterceptor interceptor = new VendorInterceptor();

		MockHttpServletRequest anonReq = new MockHttpServletRequest("POST", "/vendor/content_update");
		assertFalse(interceptor.preHandle(anonReq, new MockHttpServletResponse(), new Object()));

		MockHttpServletRequest userReq = new MockHttpServletRequest("GET", "/vendor/main");
		MockHttpSession userSession = new MockHttpSession();
		UserVO normal = new UserVO();
		normal.setRole(0);
		userSession.setAttribute("loginSess", normal);
		userReq.setSession(userSession);
		assertFalse(interceptor.preHandle(userReq, new MockHttpServletResponse(), new Object()));

		MockHttpServletRequest vendorReq = new MockHttpServletRequest("GET", "/vendor/main");
		MockHttpSession vendorSession = new MockHttpSession();
		UserVO vendor = new UserVO();
		vendor.setRole(1);
		vendorSession.setAttribute("loginSess", vendor);
		vendorReq.setSession(vendorSession);
		assertTrue(interceptor.preHandle(vendorReq, new MockHttpServletResponse(), new Object()));
	}
}
