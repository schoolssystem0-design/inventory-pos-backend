package com.selectcode.pos.shared.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Links to the web app for emails and SMS. Every shop is reached at the same host under its code,
 * {@code <root-domain>/s/<code>/...}; the super admin portal is at {@code <root-domain>/platform} (sign-in at {@code /platform/login}).
 */
@Component
public class AppLinks {

	private final String scheme;

	private final String rootDomain;

	AppLinks(@Value("${app.web-scheme:http}") String scheme, @Value("${app.root-domain:localhost:3000}") String rootDomain) {
		this.scheme = scheme;
		this.rootDomain = rootDomain.replaceAll("^https?://", "").replaceAll("/+$", "");
	}

	public String shop(String shopCode, String path) {
		String normalized = path.startsWith("/") ? path : "/" + path;
		return scheme + "://" + rootDomain + "/s/" + shopCode + normalized;
	}

	public String platform(String path) {
		String normalized = path == null || path.isEmpty() ? "/" : path.startsWith("/") ? path : "/" + path;
		if ("/".equals(normalized)) {
			return scheme + "://" + rootDomain + "/platform";
		}
		if (normalized.startsWith("/platform")) {
			return scheme + "://" + rootDomain + normalized;
		}
		return scheme + "://" + rootDomain + "/platform" + normalized;
	}
}
