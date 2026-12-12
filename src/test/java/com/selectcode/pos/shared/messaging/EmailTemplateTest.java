package com.selectcode.pos.shared.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class EmailTemplateTest {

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
