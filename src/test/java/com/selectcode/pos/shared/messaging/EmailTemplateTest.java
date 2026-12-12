package com.selectcode.pos.shared.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class EmailTemplateTest {

	@Test
	void receiptHasTheShopNameOnTopAndItemRows() throws Exception {
		String html = EmailTemplate.html("Receipt INV-000123 from Ali Mobiles",
				"Ali Mobiles\nShop 12, Hall Road\n\nInvoice INV-000123\nDate: 13 Dec 2026\n\n"
						+ "Item\tQty × Rate\tAmount\nSamsung <A15> (IMEI 356789012345678)\t1 × 45,000.00\t45,000.00\n\n"
						+ "Subtotal\tRs 45,000.00\nTotal\tRs 45,000.00\nPaid\tRs 45,000.00\n\nThank you!",
				"Tirvex Tech POS");

		assertThat(html).contains(">Ali Mobiles</td>").contains("Samsung &lt;A15&gt;").doesNotContain("\t");
		assertThat(html).contains("<table").contains(">Rs 45,000.00</td>");
		Files.writeString(Path.of("target", "receipt-email-preview.html"), html);
	}

	@Test
	void escapesUserTextAndTurnsLinksAndCodesIntoBlocks() throws Exception {
		String html = EmailTemplate.html("Reset your password", """
				Hello <b>Ali</b>,

				Your sign-in code is: 482913

				https://pos.example.com/reset?token=abc&shop=x
				""", "Tom & Co");

		assertThat(html).contains("&lt;b&gt;Ali&lt;/b&gt;").doesNotContain("<b>").contains("Tom &amp; Co");
		assertThat(html).contains("<a href=\"https://pos.example.com/reset?token=abc&amp;shop=x\"");
		assertThat(html).contains(">482913</span>");
		// A preview to open in a browser.
		Files.writeString(Path.of("target", "email-preview.html"), html);
	}

}
