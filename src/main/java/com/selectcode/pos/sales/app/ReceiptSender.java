package com.selectcode.pos.sales.app;

import com.selectcode.pos.notifications.app.Notifier;
import com.selectcode.pos.sales.app.SaleQueries.ReceiptView;
import com.selectcode.pos.sales.app.SaleQueries.SaleLineView;
import com.selectcode.pos.shared.web.ApiException;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Sends a receipt by email (NTF-05) or SMS (when the shop's SMS module is on). */
@Service
public class ReceiptSender {

	public record SendReceipt(String email, String phone) {
	}

	public record Sent(boolean email, boolean sms) {
	}

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US);

	private final SaleQueries queries;

	private final Notifier notifier;

	ReceiptSender(SaleQueries queries, Notifier notifier, JdbcTemplate jdbc) {
		this.queries = queries;
		this.notifier = notifier;
	}

	@Transactional
	public Sent send(long saleId, SendReceipt in) {
		ReceiptView r = queries.receipt(saleId);
		if (in == null || (blank(in.email()) && blank(in.phone()))) {
			throw ApiException.field("email", "required", "Enter an email or phone number");
		}
		String body = emailBody(r);
		boolean email = !blank(in.email()) && notifier.email(in.email(), "receipt",
				"Receipt " + r.sale().number() + " from " + r.businessName(), body, null);
		boolean sms = !blank(in.phone()) && notifier.sms(in.phone(), "receipt", r.businessName() + ": invoice "
				+ r.sale().number() + " Rs " + r.sale().total() + ". Thank you!", null, false);
		if (!email && !sms) {
			throw ApiException.rule("not_sent", blank(in.email()) ? "SMS receipts are not switched on for this shop"
					: "Enter a valid email address");
		}
		return new Sent(email, sms);
	}

	/** Tab-separated lines become table rows in the HTML email; the first line is the shop's name. */
	private static String emailBody(ReceiptView r) {
		var s = r.sale();
		StringBuilder body = new StringBuilder(r.businessName()).append('\n');
		if (r.address() != null) {
			body.append(r.address()).append('\n');
		}
		if (r.phones() != null) {
			body.append("Ph: ").append(r.phones()).append('\n');
		}
		body.append("\nInvoice ").append(s.number()).append("\nDate: ").append(DATE.format(s.date())).append('\n');
		if (s.customerName() != null) {
			body.append("Customer: ").append(s.customerName()).append('\n');
		}
		body.append("\nItem\tQty × Rate\tAmount\n");
		for (SaleLineView l : s.lines()) {
			body.append(l.productName());
			if (l.serial() != null) {
				body.append(" (IMEI ").append(l.serial()).append(')');
			}
			body.append('\t').append(l.qty()).append(" × ").append(money(l.price())).append('\t')
				.append(money(l.total())).append('\n');
		}
		body.append("\nSubtotal\tRs ").append(money(s.subtotal())).append('\n');
		BigDecimal discount = new BigDecimal(s.lineDiscount()).add(new BigDecimal(s.billDiscount()));
		if (discount.signum() > 0) {
			body.append("Discount\t−Rs ").append(money(discount.toPlainString())).append('\n');
		}
		if (r.showTax() && new BigDecimal(s.tax()).signum() > 0) {
			body.append("Tax\tRs ").append(money(s.tax())).append('\n');
		}
		body.append("Total\tRs ").append(money(s.total())).append('\n');
		body.append("Paid\tRs ").append(money(s.paid())).append('\n');
		if (new BigDecimal(s.due()).signum() > 0) {
			body.append("Due\tRs ").append(money(s.due())).append('\n');
		}
		if (r.returnPolicy() != null) {
			body.append('\n').append(r.returnPolicy()).append('\n');
		}
		body.append('\n').append(r.footer() == null ? "Thank you for shopping with us!" : r.footer());
		return body.toString();
	}

	private static String money(String amount) {
		return String.format(Locale.US, "%,.2f", new BigDecimal(amount));
	}

	private static boolean blank(String s) {
		return s == null || s.isBlank();
	}
}
