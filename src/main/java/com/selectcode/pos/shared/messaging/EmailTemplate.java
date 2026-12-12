package com.selectcode.pos.shared.messaging;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.web.util.HtmlUtils;

/**
 * The HTML look of every email, built from the plain text body (which is still sent alongside it). A link on its own
 * line becomes a button and a sign-in code is shown large. Inline styles and tables because mail apps need them.
 */
final class EmailTemplate {

	private static final Pattern LINK = Pattern.compile("(?m)^(https?://\\S+)$");

	private static final Pattern CODE = Pattern.compile("(code is: )(\\d{6})\\b");

	private static final String PAGE = """
			<!DOCTYPE html>
			<html lang="en">
			<head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"></head>
			<body style="margin:0;padding:0;background:#f2f4f5;font-family:Arial,Helvetica,sans-serif;color:#1f2628">
			<table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background:#f2f4f5">
			<tr><td align="center" style="padding:24px 12px">
			<table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="max-width:560px;background:#ffffff;border:1px solid #e1e6e7;border-radius:12px;overflow:hidden">
			<tr><td style="background:#0f5c52;padding:18px 28px;color:#ffffff;font-size:18px;font-weight:bold">%s</td></tr>
			<tr><td style="padding:28px">
			<h1 style="margin:0 0 16px;font-size:21px;line-height:1.3">%s</h1>
			<div style="font-size:15px;line-height:1.6;white-space:pre-wrap;word-break:break-word">%s</div>
			</td></tr>
			<tr><td style="padding:16px 28px;border-top:1px solid #e1e6e7;font-size:12px;color:#5f6b6e">Sent by %s. This is an automatic email.</td></tr>
			</table>
			</td></tr>
			</table>
			</body>
			</html>
			""";

	private static final String BUTTON = "<a href=\"$1\" style=\"display:inline-block;background:#0f5c52;color:#ffffff;"
			+ "text-decoration:none;font-weight:bold;padding:12px 22px;border-radius:8px\">%s</a>\n"
			+ "<span style=\"font-size:12px;color:#5f6b6e\">Button not working? Copy this link:\n$1</span>";

	private static final String CODE_BLOCK = "$1\n<span style=\"display:inline-block;margin-top:8px;background:#eef5f4;"
			+ "border-radius:8px;padding:12px 20px;font-family:monospace;font-size:30px;font-weight:bold;"
			+ "letter-spacing:6px\">$2</span>";

	private EmailTemplate() {
	}

	static String html(String subject, String body, String brand) {
		// Escape first: names and receipt lines are typed by users and must never become markup.
		String title = escape(subject);
		String text = escape(body.replace("\r\n", "\n").strip());
		text = LINK.matcher(text).replaceAll(BUTTON.formatted(Matcher.quoteReplacement(title)));
		text = CODE.matcher(text).replaceAll(CODE_BLOCK);
		String name = escape(brand);
		return PAGE.formatted(name, title, text, name);
	}

	private static String escape(String value) {
		return HtmlUtils.htmlEscape(value, "UTF-8");
	}

}
