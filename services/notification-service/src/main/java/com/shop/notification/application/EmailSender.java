package com.shop.notification.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Sends one email now. For a real mail server, change only the "spring.mail" settings. */
@Component
public class EmailSender {

    private final JavaMailSender mailSender;
    private final String from;

    public EmailSender(JavaMailSender mailSender, @Value("${notification.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    public void send(UserInfo user, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(user.email());
        message.setSubject(subject);
        message.setText("Hello " + user.fullName() + ",\n\n" + text + "\n\nYour Kadai team");
        mailSender.send(message);
    }
}
