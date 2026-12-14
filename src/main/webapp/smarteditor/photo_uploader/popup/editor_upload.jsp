<%@page import="java.net.URLDecoder"%>
<%@ page contentType="text/html; charset=utf-8" %>
<%@ page import="java.util.*" %>
<%@ page import="java.io.*" %>
<%@ page import="util.*"%>
<%@ page import="com.oreilly.servlet.MultipartRequest" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core"%>
<%!
private String escHtml(String s) {
    if (s == null) return "";
    return s.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;");
}
%>
<%
if (session.getAttribute("loginSess") == null) {
    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
    out.print("Unauthorized");
    return;
}

String uploadRoot = System.getenv("UPLOAD_PATH");
if (uploadRoot == null || uploadRoot.trim().isEmpty()) {
    uploadRoot = application.getRealPath("/upload");
}

String realUploadPath = uploadRoot + File.separator + "editor";
String savePath = "/upload/editor/";
Set<String> allowedExts = new HashSet<String>(Arrays.asList(".jpg", ".jpeg", ".png", ".gif", ".webp"));

int EDITOR_MAXSIZE = 20 * 1024 * 1024;

File moveDir = new File(realUploadPath);
if (!moveDir.exists()) {
    moveDir.mkdirs();
}

MultipartRequest multi =
    new MultipartRequest(
        request,
        realUploadPath,
        EDITOR_MAXSIZE,
        "utf-8",
        new MyFileRenamePolicy()
    );

String callback = multi.getParameter("callback");
String callback_func = multi.getParameter("callback_func");

if (callback == null || !callback.startsWith("/smarteditor/") || callback.contains("..")) {
    callback = "/smarteditor/photo_uploader/popup/callback.html";
}
if (callback_func == null || callback_func.equals("null") || !callback_func.matches("^[A-Za-z0-9_]+$")) {
    callback_func = "tmp";
}

int fileCount = 0;
boolean invalidExt = false;

Enumeration fileNameParams = multi.getFileNames();
String[] imgAlts = multi.getParameterValues("image_alt");
String[] widths = multi.getParameterValues("width");
%>
<!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.0 Transitional//EN" "http://www.w3.org/TR/xhtml1/DTD/xhtml1-transitional.dtd">
<html xmlns="http://www.w3.org/1999/xhtml">
<head>
<meta http-equiv="Content-Type" content="text/html; charset=utf-8" />
</head>
<body onload="document.frm.submit();">
<form action="<%=escHtml(callback)%>" method="post" id="frm" name="frm">
	<input type="hidden" name="callback_func" value="<%=escHtml(callback_func)%>" />
	<input type="hidden" name="bNewLine" value="true" />
<%
if (fileNameParams.hasMoreElements()) {
	while (fileNameParams.hasMoreElements()) {
		String fileName = (String) fileNameParams.nextElement();
		String file_name = multi.getFilesystemName(fileName);
		String org_value = multi.getOriginalFileName(fileName);
		if (file_name != null && !"".equals(file_name)) {
			String ext = file_name.contains(".") ? file_name.substring(file_name.lastIndexOf(".")).toLowerCase(Locale.ROOT) : "";
			if (!allowedExts.contains(ext)) {
				File uploaded = new File(realUploadPath, file_name);
				if (uploaded.exists()) uploaded.delete();
				invalidExt = true;
				continue;
			}
			%>
			<input type="hidden" name="sFileName" value="<%=escHtml(org_value)%>" />
			<input type="hidden" name="sFileURL" value="<%=escHtml(request.getContextPath() + savePath + file_name)%>" />
			<% if (imgAlts != null && fileCount < imgAlts.length) { %>
			<input type="hidden" name="alt" value="<%=escHtml(URLDecoder.decode(imgAlts[fileCount], "utf-8"))%>" />
			<% } %>
			<% if (widths != null && fileCount < widths.length) { %>
			<input type="hidden" name="width" value="<%=escHtml(widths[fileCount])%>" />
			<% } %>
			<%
			fileCount++;
		}
	}
	if (fileCount > 0) { %>
	<input type="hidden" name="fileCnt" value="<%=fileCount%>" />
	<% } else { %>
	<input type="hidden" name="errstr" value="<%= invalidExt ? "invalid_extension" : "error" %>" />
	<% }
} else {
%>
	<input type="hidden" name="errstr" value="error" />
<%
}
%>
</form>
</body>
</html>
