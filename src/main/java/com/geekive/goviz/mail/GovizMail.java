package com.geekive.goviz.mail;

import java.io.IOException;
import java.util.UUID;

import org.springframework.core.io.ClassPathResource;
import org.springframework.web.util.HtmlUtils;

import jakarta.mail.MessagingException;
import jakarta.mail.Part;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;

// 모든 발송 메일에 같은 헤더와 본문 구조를 적용한다. 입력은 일반 텍스트만 받는다.
public record GovizMail(String title, String highlight, String caption, String notice) {
	private static String escape(String text) {
		return HtmlUtils.htmlEscape(text, "UTF-8").replace("\n", "<br>");
	}

	private String html(String logo) {
		return """
				<!doctype html>
				<html lang="ko">
				<head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"></head>
				<body style="margin:0;background:#f6f6fb">
				<div style="display:none;max-height:0;overflow:hidden">Goviz · %s</div>
				<table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0" bgcolor="#f6f6fb">
				<tr><td align="center" style="padding:32px 12px">
				<table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0" bgcolor="#ffffff"
					style="max-width:512px;border:1px solid #e9e8f1;border-radius:22px;font-family:Pretendard,'Apple SD Gothic Neo','Malgun Gothic',Arial,sans-serif;color:#15141c">
				<tr><td style="padding:28px 7%% 24px">
					<table role="presentation" cellspacing="0" cellpadding="0" border="0"><tr>
					<td><img src="cid:%s" width="32" height="32" alt="" style="display:block;border:0"></td>
					<td style="padding-left:7px;font:bold 25px Arial,sans-serif;letter-spacing:-1.4px">Goviz</td>
					</tr></table>
				</td></tr>
				<tr><td style="padding:0 7%% 26px">
					<h1 style="margin:0 0 20px;font-size:23px;line-height:1.4;letter-spacing:-0.8px;word-break:keep-all">%s</h1>
					<table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0" bgcolor="#f3f0ff" style="border-radius:15px">
					<tr><td align="center" style="padding:24px 8px">
						<div style="font:bold %s;color:#5d36d7;overflow-wrap:anywhere">%s</div>
						<div style="margin-top:9px;font-size:13px;line-height:1.6;color:#6348ac">%s</div>
					</td></tr></table>
				</td></tr>
				<tr><td style="border-top:1px solid #efedf5;padding:20px 7%% 24px;font-size:13px;line-height:1.8;color:#666572;word-break:keep-all">%s</td></tr>
				</table>
				</td></tr></table>
				</body></html>
				""".formatted(escape(caption), logo, escape(title),
						highlight.matches("[0-9]{8}") ? "32px/1.3 Arial,sans-serif;letter-spacing:4px"
								: "20px/1.55 Pretendard,Arial,sans-serif;letter-spacing:-0.5px", escape(highlight), escape(caption), escape(notice));
	}

	public void applyTo(MimeMessage message) throws MessagingException {
		message.setSubject("[Goviz] " + title, "UTF-8");
		var alternatives = new MimeMultipart("alternative");
		var plain = new MimeBodyPart();
		plain.setText(String.join("\n\n", "Goviz · " + title, highlight, caption, notice), "UTF-8");
		alternatives.addBodyPart(plain);

		// 외부 이미지 요청 없이 메일 자체에 로고를 포함한다.
		var related = new MimeMultipart("related");
		String cid = UUID.randomUUID() + "@goviz";
		var page = new MimeBodyPart();
		page.setText(html(cid), "UTF-8", "html");
		related.addBodyPart(page);
		var logo = new MimeBodyPart();
		try {
			byte[] png = new ClassPathResource("mail/goviz.png").getContentAsByteArray();
			logo.setDataHandler(new jakarta.activation.DataHandler(new jakarta.mail.util.ByteArrayDataSource(png, "image/png")));
		} catch (IOException e) {
			throw new MessagingException("Goviz mail logo unavailable", e);
		}
		logo.setDisposition(Part.INLINE);
		logo.setContentID("<" + cid + ">");
		related.addBodyPart(logo);
		var rich = new MimeBodyPart();
		rich.setContent(related);
		alternatives.addBodyPart(rich);
		message.setContent(alternatives);
	}
}
