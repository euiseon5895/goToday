package kr.co.gotoday.cancel;

public interface CancelService {

    void cancelPayment(String orderId, String cancelReason, int userId) throws Exception;
    void refundPayment(String orderId, String cancelReason, RefundReceiveAccountDTO refundReceiveAccountDTO, int userId) throws Exception;
}