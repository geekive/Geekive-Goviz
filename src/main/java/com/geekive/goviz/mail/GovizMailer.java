package com.geekive.goviz.mail;

import java.util.Properties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

@Component
public class GovizMailer {
	private final Session session;
	private final String username;
	private final String password;

	public GovizMailer(@Value("${goviz.mail.username:}") String username,
			@Value("${goviz.mail.password:}") String password) {
		this.username = username;
		this.password = password;
		var config = new Properties();
		config.setProperty("mail.smtp.host", "smtp.gmail.com");
		config.setProperty("mail.smtp.port", "465");
		config.setProperty("mail.smtp.ssl.enable", "true");
		config.setProperty("mail.smtp.ssl.checkserveridentity", "true");
		config.setProperty("mail.smtp.auth", "true");
		for (String option : new String[]{"connectiontimeout", "timeout", "writetimeout"})
			config.setProperty("mail.smtp." + option, "10000");
		session = Session.getInstance(config);
	}

	private Transport connect() throws MessagingException {
		if (username.isBlank() || password.isBlank()) throw new MessagingException("Missing mail configuration");
		Transport smtp = session.getTransport("smtp");
		smtp.connect(username, password);
		return smtp;
	}

	public void send(String email, GovizMail content) throws MessagingException {
		var message = new MimeMessage(session);
		var sender = new InternetAddress(username, true);
		try {
			sender.setPersonal("Goviz", "UTF-8");
		} catch (java.io.UnsupportedEncodingException e) {
			throw new MessagingException("Sender encoding", e);
		}
		message.setFrom(sender);
		message.setRecipient(Message.RecipientType.TO, new InternetAddress(email, true));
		content.applyTo(message);
		message.saveChanges();
		try (var smtp = connect()) {
			smtp.sendMessage(message, message.getAllRecipients());
		}
	}
}
