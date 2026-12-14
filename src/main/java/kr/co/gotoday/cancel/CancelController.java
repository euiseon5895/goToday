package kr.co.gotoday.cancel;

import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

import kr.co.gotoday.user.UserVO;

@Controller
public class CancelController {

    @Autowired
    CancelService cancelService;

    @PostMapping("/payment/cancel.do")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> cancelPayment(@RequestBody Map<String, Object> params, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        UserVO login = (UserVO) session.getAttribute("loginSess");
        if (login == null) {
            result.put("success", false);
            result.put("msg", "로그인이 필요합니다.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        try {
            String orderId = (String) params.get("orderId");
            String reason = (String) params.get("reason");
            if (orderId == null || orderId.trim().isEmpty()) {
                result.put("success", false);
                result.put("msg", "주문 정보가 누락되었습니다.");
                return ResponseEntity.badRequest().body(result);
            }
            if (reason == null || reason.trim().isEmpty()) {
                reason = "단순 변심";
            }

            cancelService.cancelPayment(orderId, reason, login.getUser_id());

            result.put("success", true);
            result.put("msg", "결제가 정상적으로 취소되었습니다.");
            return ResponseEntity.ok(result);

        } catch (IllegalArgumentException | IllegalStateException e) {
            result.put("success", false);
            result.put("msg", e.getMessage());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("msg", "취소 처리 중 오류가 발생했습니다.");
            return ResponseEntity.ok(result);
        }
    }

    @PostMapping("/payment/account/refund.do")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> refundPayment(@RequestBody Map<String, Object> params, HttpSession session) {
        Map<String, Object> result = new HashMap<>();
        UserVO login = (UserVO) session.getAttribute("loginSess");
        if (login == null) {
            result.put("success", false);
            result.put("msg", "로그인이 필요합니다.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(result);
        }

        try {
            String orderId = (String) params.get("orderId");
            String reason = (String) params.get("reason");
            String bank = (String) params.get("bank");
            String accountNumber = (String) params.get("accountNumber");
            String holderName = (String) params.get("holderName");

            if (orderId == null || orderId.trim().isEmpty()) {
                result.put("success", false);
                result.put("msg", "주문 정보가 누락되었습니다.");
                return ResponseEntity.badRequest().body(result);
            }
            if (reason == null || reason.trim().isEmpty()) {
                reason = "단순 변심";
            }
            if (bank == null || bank.trim().isEmpty()
                    || accountNumber == null || accountNumber.trim().isEmpty()
                    || holderName == null || holderName.trim().isEmpty()) {
                result.put("success", false);
                result.put("msg", "환불 계좌 정보가 누락되었습니다.");
                return ResponseEntity.badRequest().body(result);
            }

            RefundReceiveAccountDTO refundReceiveAccount = new RefundReceiveAccountDTO(bank, accountNumber, holderName);
            cancelService.refundPayment(orderId, reason, refundReceiveAccount, login.getUser_id());

            result.put("success", true);
            result.put("msg", "결제가 정상적으로 취소되었습니다.");
            return ResponseEntity.ok(result);

        } catch (IllegalArgumentException | IllegalStateException e) {
            result.put("success", false);
            result.put("msg", e.getMessage());
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("msg", "환불 처리 중 오류가 발생했습니다.");
            return ResponseEntity.ok(result);
        }
    }
}