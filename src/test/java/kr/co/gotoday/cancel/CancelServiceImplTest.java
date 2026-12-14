package kr.co.gotoday.cancel;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import kr.co.gotoday.payment.PaymentVO;
import kr.co.gotoday.reservation.ReservationVO;
import kr.co.gotoday.reservation.TossPaymentClient;

class CancelServiceImplTest {

	private static class StubTossClient extends TossPaymentClient {
		boolean called = false;

		@Override
		public void cancelPayment(String paymentKey, String cancelReason) {
			called = true;
		}
	}

	private CancelServiceImpl buildService(PaymentVO payment, ReservationVO reservation,
			AtomicInteger stockRestored, StubTossClient tossClient) {
		CancelMapper mapper = (CancelMapper) Proxy.newProxyInstance(
				CancelMapper.class.getClassLoader(),
				new Class<?>[] { CancelMapper.class },
				(proxy, method, args) -> {
					switch (method.getName()) {
						case "findPaymentByOrderId":
							return payment;
						case "findReservationByReservationId":
							return reservation;
						case "deleteCalendarByReservationId":
							return 1;
						case "increaseTicketStock":
							stockRestored.addAndGet((Integer) args[1]);
							return 1;
						case "updatePaymentCancelInfo":
						case "updateReservationStatusToCancel":
							return 1;
						default:
							return null;
					}
				});
		CancelServiceImpl service = new CancelServiceImpl();
		service.cancelMapper = mapper;
		service.tossPaymentClient = tossClient;
		return service;
	}

	@Test
	void rejectsCancelWhenRequesterDoesNotOwnReservation() {
		PaymentVO payment = new PaymentVO();
		payment.setOrder_key("ORDER_123");
		payment.setReservation_id(1);
		payment.setPayment_status("DONE");

		ReservationVO reservation = new ReservationVO();
		reservation.setReservation_id(1);
		reservation.setUser_id(100);
		reservation.setReservation_status("DONE");

		AtomicInteger stockRestored = new AtomicInteger();
		StubTossClient toss = new StubTossClient();
		CancelServiceImpl cancelService = buildService(payment, reservation, stockRestored, toss);

		assertThrows(IllegalStateException.class,
				() -> cancelService.cancelPayment("ORDER_123", "단순 변심", 999));
		assertEquals(0, stockRestored.get());
		assertFalse(toss.called);
	}

	@Test
	void rejectsDuplicateCancelOnAlreadyCanceledReservation() {
		PaymentVO payment = new PaymentVO();
		payment.setOrder_key("ORDER_123");
		payment.setReservation_id(1);
		payment.setPayment_status("CANCELED");

		ReservationVO reservation = new ReservationVO();
		reservation.setReservation_id(1);
		reservation.setUser_id(100);
		reservation.setReservation_status("CANCELED");

		AtomicInteger stockRestored = new AtomicInteger();
		StubTossClient toss = new StubTossClient();
		CancelServiceImpl cancelService = buildService(payment, reservation, stockRestored, toss);

		assertThrows(IllegalStateException.class,
				() -> cancelService.cancelPayment("ORDER_123", "중복 취소", 100));
		assertEquals(0, stockRestored.get());
		assertFalse(toss.called);
	}

	@Test
	void cancelsFreeReservationWithOrderPrefixWithoutTossCall() throws Exception {
		PaymentVO payment = new PaymentVO();
		payment.setOrder_key("ORDER_free-uuid");
		payment.setReservation_id(2);
		payment.setPayment_method("FREE");
		payment.setAmount_price(0);
		payment.setPayment_status("DONE");

		ReservationVO reservation = new ReservationVO();
		reservation.setReservation_id(2);
		reservation.setUser_id(100);
		reservation.setSchedule_id(55);
		reservation.setAdult_qty(2);
		reservation.setReservation_status("DONE");

		AtomicInteger stockRestored = new AtomicInteger();
		StubTossClient toss = new StubTossClient();
		CancelServiceImpl cancelService = buildService(payment, reservation, stockRestored, toss);

		cancelService.cancelPayment("ORDER_free-uuid", "일정 변경", 100);

		assertEquals("FREE_CANCEL", payment.getRefund_status());
		assertEquals("CANCELED", payment.getPayment_status());
		assertEquals(2, stockRestored.get());
		assertFalse(toss.called);
	}
}
