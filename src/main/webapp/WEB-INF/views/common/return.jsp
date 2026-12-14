<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<!DOCTYPE html>
<html lang="ko">
<head>
<meta charset="UTF-8">
<title>알림 | GoToday</title>
</head>
<body data-msg="${fn:escapeXml(msg)}" data-cmd="${fn:escapeXml(cmd)}" data-url="${fn:escapeXml(url)}">
<script>
	(function() {
		var body = document.body;
		var msg = body.getAttribute('data-msg');
		var cmd = body.getAttribute('data-cmd');
		var url = body.getAttribute('data-url');
		if (msg) {
			alert(msg);
		}
		if (cmd === 'back') {
			history.back();
		} else if (cmd === 'move' && url) {
			location.href = url;
		}
	})();
</script>
</body>
</html>