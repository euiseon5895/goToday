package kr.co.gotoday.cancel;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

import kr.co.gotoday.payment.PaymentVO;
import kr.co.gotoday.reservation.ReservationVO;
import kr.co.gotoday.reservation.TossPaymentClient;

@Service
public class CancelServiceImpl implements CancelService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Autowired
    CancelMapper cancelMapper;
    @Autowired
    TossPaymentClient tossPaymentClient;

    @Value("${toss.payments.secret-key}")
    private String secretKey;

    @Value("${toss.payments.api-url}")
    private String apiUrl;

    // shortcut: Toss cancel HTTP call runs inside the DB transaction; split into CANCEL_PENDING two-phase flow if cancel volume grows.
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelPayment(String orderId, String cancelReason, int userId) throws Exception {
        PaymentVO payment = cancelMapper.findPaymentByOrderId(orderId);
        if (payment == null) throw new IllegalArgumentException("결제 정보를 찾을 수 없습니다.");

        int targetReservationId = payment.getReservation_id();
        ReservationVO reservation = cancelMapper.findReservationByReservationId(targetReservationId);
        if (reservation == null) throw new IllegalArgumentException("예약 정보를 찾을 수 없습니다.");

        validateCancelAllowed(payment, reservation, userId);

        boolean isFreePayment = "FREE".equalsIgnoreCase(payment.getPayment_method()) || payment.getAmount_price() == 0;

        int cancelAmount = 0;
        String refundStatusLog = "";

        if (isFreePayment) {
            cancelAmount = 0;
            refundStatusLog = "FREE_CANCEL";
        } else if ("가상계좌".equals(payment.getPayment_method()) && "WAITING_FOR_DEPOSIT".equals(payment.getPayment_status())) {
            tossPaymentClient.cancelPayment(payment.getPayment_key(), cancelReason);
            refundStatusLog = "CANCELED_BEFORE_DEPOSIT";
        } else {
            RefundPolicyResult policy = calculateRefundPolicy(reservation.getReserved_for_at(), payment.getAmount_price());
            cancelAmount = policy.cancelAmount;
            refundStatusLog = policy.refundStatusLog;

            if (cancelAmount > 0) {
                sendCancelRequestToToss(payment.getPayment_key(), cancelReason, cancelAmount, null);
            }
        }

        finalizeCancelInDb(payment, reservation, cancelAmount, refundStatusLog);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refundPayment(String orderId, String cancelReason, RefundReceiveAccountDTO refundReceiveAccountDTO, int userId)
            throws Exception {
        PaymentVO payment = cancelMapper.findPaymentByOrderId(orderId);
        if (payment == null) throw new IllegalArgumentException("결제 정보를 찾을 수 없습니다.");

        int targetReservationId = payment.getReservation_id();
        ReservationVO reservation = cancelMapper.findReservationByReservationId(targetReservationId);
        if (reservation == null) throw new IllegalArgumentException("예약 정보를 찾을 수 없습니다.");

        validateCancelAllowed(payment, reservation, userId);

        RefundPolicyResult policy = calculateRefundPolicy(reservation.getReserved_for_at(), payment.getAmount_price());
        if (policy.cancelAmount > 0) {
            sendCancelRequestToToss(payment.getPayment_key(), cancelReason, policy.cancelAmount, refundReceiveAccountDTO);
        }

        finalizeCancelInDb(payment, reservation, policy.cancelAmount, policy.refundStatusLog);
    }

    private void validateCancelAllowed(PaymentVO payment, ReservationVO reservation, int userId) {
        if (reservation.getUser_id() != userId) {
            throw new IllegalStateException("본인의 예약만 취소할 수 있습니다.");
        }
        if ("CANCELED".equalsIgnoreCase(payment.getPayment_status())
                || "CANCELED".equalsIgnoreCase(reservation.getReservation_status())) {
            throw new IllegalStateException("이미 취소된 예약입니다.");
        }
        if ("VISITED".equalsIgnoreCase(reservation.getReservation_status())) {
            throw new IllegalStateException("이미 이용 완료된 예약은 취소할 수 없습니다.");
        }
    }

    private RefundPolicyResult calculateRefundPolicy(String reservedForAt, long totalAmount) {
        LocalDate reservedDate = LocalDate.parse(reservedForAt);
        LocalDate today = LocalDate.now(KST);
        long daysBetween = ChronoUnit.DAYS.between(today, reservedDate);

        if (daysBetween >= 8) {
            return new RefundPolicyResult((int) totalAmount, "D-" + daysBetween + "_100%");
        } else if (daysBetween >= 7) {
            return new RefundPolicyResult((int) (totalAmount * 0.9), "D-" + daysBetween + "_90%");
        } else if (daysBetween >= 3) {
            return new RefundPolicyResult((int) (totalAmount * 0.7), "D-" + daysBetween + "_70%");
        } else if (daysBetween >= 1) {
            return new RefundPolicyResult((int) (totalAmount * 0.5), "D-" + daysBetween + "_50%");
        } else {
            throw new IllegalStateException("관람일 당일 및 지난 일정은 취소/환불이 불가합니다.");
        }
    }

    private void finalizeCancelInDb(PaymentVO payment, ReservationVO reservation, int cancelAmount, String refundStatusLog) {
        int targetReservationId = reservation.getReservation_id();
        cancelMapper.deleteCalendarByReservationId(targetReservationId);

        int cancelTicketCount = reservation.getAdult_qty() + reservation.getChild_qty() + reservation.getTeen_qty();
        int stockResult = cancelMapper.increaseTicketStock(reservation.getSchedule_id(), cancelTicketCount);

        payment.setPayment_status("CANCELED");
        payment.setRefund_status(refundStatusLog);
        payment.setCancel_amount(cancelAmount);

        int payResult = cancelMapper.updatePaymentCancelInfo(payment);
        int resResult = cancelMapper.updateReservationStatusToCancel(targetReservationId);

        if (payResult == 0 || resResult == 0 || stockResult == 0) {
            throw new RuntimeException("DB 상태 업데이트 실패");
        }
    }

    private void sendCancelRequestToToss(String paymentKey, String cancelReason, int cancelAmount,
            RefundReceiveAccountDTO refundReceiveAccountDTO) throws Exception {
        URL url = new URL("https://api.tosspayments.com/v1/payments/" + paymentKey + "/cancel");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        try {
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(10000);
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");

            String encodedAuth = Base64.getEncoder().encodeToString((secretKey + ":").getBytes(StandardCharsets.UTF_8));
            connection.setRequestProperty("Authorization", "Basic " + encodedAuth);
            connection.setDoOutput(true);

            Map<String, Object> body = new HashMap<>();
            body.put("cancelReason", cancelReason);
            body.put("cancelAmount", cancelAmount);
            if (refundReceiveAccountDTO != null) {
                Map<String, Object> refundAccount = new HashMap<>();
                refundAccount.put("bank", refundReceiveAccountDTO.getBank());
                refundAccount.put("accountNumber", refundReceiveAccountDTO.getAccountNumber());
                refundAccount.put("holderName", refundReceiveAccountDTO.getHolderName());
                body.put("refundReceiveAccount", refundAccount);
            }

            byte[] input = OBJECT_MAPPER.writeValueAsBytes(body);
            try (OutputStream os = connection.getOutputStream()) {
                os.write(input, 0, input.length);
            }

            int code = connection.getResponseCode();
            if (code != 200) {
                throw new Exception("토스 결제 취소 실패: 응답 코드 " + code);
            }
        } finally {
            connection.disconnect();
        }
    }

    private static class RefundPolicyResult {
        final int cancelAmount;
        final String refundStatusLog;

        RefundPolicyResult(int cancelAmount, String refundStatusLog) {
            this.cancelAmount = cancelAmount;
            this.refundStatusLog = refundStatusLog;
        }
    }
}