package kr.co.gotoday.reservation;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import kr.co.gotoday.content.ContentVO;

class ReservationCalculationTest {

	private final ReservationServiceImpl service = new ReservationServiceImpl();

	@Test
	void rejectsNegativeTicketQuantityExploit() {
		ReservationDTO dto = new ReservationDTO();
		dto.setAdult_qty(1);
		dto.setTeen_qty(-2);
		dto.setChild_qty(0);

		ContentVO content = new ContentVO();
		content.setAdult_price(10000);
		content.setTeen_price(5000);
		content.setChild_price(3000);

		assertThrows(IllegalArgumentException.class, () -> service.calculate(dto, content));
	}

	@Test
	void rejectsZeroOrOverLimitQuantity() {
		ContentVO content = new ContentVO();
		content.setAdult_price(10000);

		ReservationDTO zero = new ReservationDTO();
		assertThrows(IllegalArgumentException.class, () -> service.calculate(zero, content));

		ReservationDTO over = new ReservationDTO();
		over.setAdult_qty(11);
		assertThrows(IllegalArgumentException.class, () -> service.calculate(over, content));
	}

	@Test
	void calculatesTotalPriceForValidQuantities() {
		ReservationDTO dto = new ReservationDTO();
		dto.setAdult_qty(2);
		dto.setTeen_qty(1);
		dto.setChild_qty(1);

		ContentVO content = new ContentVO();
		content.setAdult_price(12000);
		content.setTeen_price(8000);
		content.setChild_price(5000);

		assertEquals(37000, service.calculate(dto, content));
	}
}
