package com.selectcode.pos.sales;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.selectcode.pos.support.IntegrationTest;
import com.selectcode.pos.support.Trading;
import org.junit.jupiter.api.Test;

class SimpleModeIT extends IntegrationTest {

	@Test
	void theSettingIsSavedAndTheTillGetsWhatPictureTilesNeed() throws Exception {
		TestShop shop = newShop("general");
		var o = shop.owner();
		var t = new Trading(o);
		o.get("/api/v1/shop/context").andExpect(jsonPath("$.user.simpleMode").value(false));
		o.patch("/api/v1/users/" + shop.ownerId(), "{\"simpleMode\":true}").andExpect(status().isOk())
			.andExpect(jsonPath("$.simpleMode").value(true));
		// Saving other fields leaves it alone.
		o.patch("/api/v1/users/" + shop.ownerId(), "{\"phone\":\"03001234567\"}").andExpect(status().isOk())
			.andExpect(jsonPath("$.simpleMode").value(true));
		o.get("/api/v1/shop/context").andExpect(jsonPath("$.user.simpleMode").value(true));

		long branch = t.defaultBranch();
		long sugar = t.product("Sugar", "150", "0");
		t.receive(t.supplier("Mill"), branch, sugar, "10", "120");
		o.get("/api/v1/pos/catalog").andExpect(jsonPath("$.items[0].sold").value("0.000"));
		long session = t.openTill(branch, "0");
		// Udhaar to someone new: no money taken, the whole bill goes on their account.
		o.postWithKey("/api/v1/sales", """
				{"tillSessionId":%d,"newCustomer":{"name":"Aslam","phone":"03007654321"},
				 "lines":[{"productId":%d,"qty":"2"}],"payments":[]}""".formatted(session, sugar), Trading.key())
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.due").value("300.00"))
			.andExpect(jsonPath("$.customerName").value("Aslam"));
		o.get("/api/v1/pos/catalog").andExpect(jsonPath("$.items[0].sold").value("2.000"));
		// The daily summary shows what went on udhaar today.
		o.get("/api/v1/dashboard").andExpect(jsonPath("$.udhaarToday").value("300.00"))
			.andExpect(jsonPath("$.salesToday").value("300.00"));
	}

	/** Udhaar "Received money": without the till feature the session the server keeps is used for cash. */
	@Test
	void cashUdhaarPaymentInAShopWithoutTheTillFeature() throws Exception {
		TestShop shop = newShop("general");
		var o = shop.owner();
		platformUser("SUPER_ADMIN").put("/api/v1/platform/shops/" + shop.id() + "/modules", "{\"till_sessions\":false}")
			.andExpect(status().isOk());
		Integer customer = Trading.read(o.post("/api/v1/customers", "{\"name\":\"Aslam\",\"openingBalance\":\"500\"}")
			.andExpect(status().isCreated()), "$.id");
		Integer session = Trading.read(o.get("/api/v1/till-sessions/current"), "$[0].id");
		o.postWithKey("/api/v1/customer-payments", """
				{"customerId":%d,"amount":"200","method":"CASH","tillSessionId":%d}""".formatted(customer, session),
				Trading.key()).andExpect(status().isCreated()).andExpect(jsonPath("$.balanceAfter").value("300.00"));
	}
}
