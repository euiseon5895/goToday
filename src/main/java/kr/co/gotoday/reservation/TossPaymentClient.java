package kr.co.gotoday.reservation;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import kr.co.gotoday.payment.PaymentVO;


@Component
public class TossPaymentClient {
private static final Logger log = LoggerFactory.getLogger(TossPaymentClient.class);
	
	@Value("${toss.payments.secret-key}")
	private String secretKey;
	
	@Value("${toss.payments.api-url}")
	private String apiUrl;
	
	//Authorization 헤더 생성
	private String getAuthorizationHeader() {
		byte[] encodedBytes = Base64.getEncoder()
				.encode((secretKey + ":").getBytes(StandardCharsets.UTF_8));
		return "Basic " + new String(encodedBytes);
	}
	
	@Autowired 
	ReservationMapper reservationMapper;
	
	//토스 API 공통 호출 메서드
	private JSONObject callTossApi(String endpoint, JSONObject requestBody) {
		HttpURLConnection connection = null;
		OutputStream outputStream = null;
		InputStream responseStream = null;
		Reader reader = null;

		try {
			log.info("디버깅 중: requestBody={}", requestBody);
			// HTTP 연결 설정
			URL url = new URL(apiUrl + endpoint);
			connection = (HttpURLConnection) url.openConnection();
			connection.setConnectTimeout(5000);
			connection.setReadTimeout(10000);
			connection.setRequestProperty("Authorization", getAuthorizationHeader());
			connection.setRequestProperty("Content-Type", "application/json");
			connection.setRequestMethod("POST");
			connection.setDoOutput(true);

			// 요청 전송
			outputStream = connection.getOutputStream();
			outputStream.write(requestBody.toString().getBytes(StandardCharsets.UTF_8));
			outputStream.flush();

			// 응답 처리
			int responseCode = connection.getResponseCode();
			boolean isSuccess = responseCode == 200;

			responseStream = isSuccess ? 
					connection.getInputStream() : connection.getErrorStream();
			if (responseStream == null) {
				throw new RuntimeException("토스 API 응답 본문이 비어 있습니다. status=" + responseCode);
			}
			reader = new InputStreamReader(responseStream, StandardCharsets.UTF_8);

			JSONParser parser = new JSONParser();
			JSONObject tossResponse = (JSONObject) parser.parse(reader);

			// 실패 시 예외 발생
			if (!isSuccess) {
				String errorMessage = (String) tossResponse.get("message");
				String errorCode = (String) tossResponse.get("code");
				log.error("[토스 API 실패] code={}, message={}", errorCode, errorMessage);
				throw new RuntimeException("토스 API 호출 실패: " + errorMessage);
			}

			return tossResponse;

		} catch (Exception e) {
			throw new RuntimeException("토스 API 호출 중 오류 발생: " + e.getMessage(), e);
		} finally {
			// 리소스 정리
			if (reader != null) try { reader.close(); } catch (Exception ignored) {}
			if (responseStream != null) try { responseStream.close(); } catch (Exception ignored) {}
			if (outputStream != null) try { outputStream.close(); } catch (Exception ignored) {}
			if (connection != null) connection.disconnect();
		}
	}
	
	//결제 승인
	public PaymentVO confirmPayment(String paymentKey, String orderId, int amount) {
		// 요청 데이터 생성
		JSONObject requestBody = new JSONObject();
		requestBody.put("orderId", orderId);
		requestBody.put("amount", String.valueOf(amount));
		requestBody.put("paymentKey", paymentKey);

		log.info("[paymentKey 확인]: paymentKey={}", paymentKey);
		// API 호출
		JSONObject tossResponse = callTossApi("/confirm", requestBody);
		
		log.info("[토스 결제 승인 성공] paymentKey={}, orderId={}", paymentKey, orderId);

		// 토스에서 넘긴 정보가 우리 서버 값과 같은지 마지막 최종 점검
		String tossOrderId = (String) tossResponse.get("orderId");
		if(!orderId.equals(tossOrderId)) {
			log.error("[토스 반환 주문키 불일치] expected={}, actual={}", orderId, tossOrderId);
			throw new RuntimeException("토스 반환된 orderId 불일치");
		}
		
		Number tossAmount = (Number) tossResponse.get("totalAmount");
		if(tossAmount.intValue() != amount) {
			log.error("[토스 반환 가격 불일치] expected={}, actual={}", amount, tossAmount);
			throw new RuntimeException("토스 반환된 amount 불일치");
		}
		
		// PaymentVO 생성 및 반환
		PaymentVO paymentVO = new PaymentVO();
		paymentVO.setPayment_key((String) tossResponse.get("paymentKey"));
		paymentVO.setOrder_key((String) tossResponse.get("orderId"));
		paymentVO.setPayment_method((String) tossResponse.get("method"));
		paymentVO.setPayment_status((String) tossResponse.get("status"));
		paymentVO.setAmount_price(tossAmount.intValue());
		paymentVO.setRefund_status("NONE");

		return paymentVO;
	}
	
	public boolean verifyOrderDoneWithToss(String orderId) {
		if (orderId == null || orderId.trim().isEmpty()) {
			return false;
		}
		HttpURLConnection connection = null;
		try {
			URL url = new URL(apiUrl + "/orders/" + java.net.URLEncoder.encode(orderId, "UTF-8"));
			connection = (HttpURLConnection) url.openConnection();
			connection.setConnectTimeout(5000);
			connection.setReadTimeout(10000);
			connection.setRequestProperty("Authorization", getAuthorizationHeader());
			connection.setRequestMethod("GET");

			if (connection.getResponseCode() != 200) {
				return false;
			}
			try (InputStream is = connection.getInputStream();
				 Reader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
				JSONObject tossResponse = (JSONObject) new JSONParser().parse(reader);
				return "DONE".equals(tossResponse.get("status"))
						&& orderId.equals(tossResponse.get("orderId"));
			}
		} catch (Exception e) {
			log.error("[토스 주문 상태 조회 실패] orderId={}", orderId, e);
			return false;
		} finally {
			if (connection != null) connection.disconnect();
		}
	}

	//결제 취소
	public void cancelPayment(String paymentKey, String cancelReason) {
		// 요청 데이터 생성
		JSONObject requestBody = new JSONObject();
		requestBody.put("paymentKey", paymentKey);
		requestBody.put("cancelReason", cancelReason);

		// API 호출
		callTossApi("/" + paymentKey + "/cancel", requestBody);
		
		log.info("[토스 결제 취소 성공] orderId={}, reason={}", paymentKey, cancelReason);
	}
	
	public void cancelPayment(String paymentKey, String cancelReason, String refundAccount) {
		// 요청 데이터 생성
		JSONObject requestBody = new JSONObject();
		requestBody.put("paymentKey", paymentKey);
		requestBody.put("cancelReason", cancelReason);
		requestBody.put("refundAccount", refundAccount);

		// API 호출
		callTossApi("/" + paymentKey + "/cancel", requestBody);
		
		log.info("[토스 결제 취소 성공] orderId={}, reason={}", paymentKey, cancelReason);
	}
}