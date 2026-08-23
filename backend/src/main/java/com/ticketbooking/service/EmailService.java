package com.ticketbooking.service;

import com.ticketbooking.entity.*;
import com.ticketbooking.repository.EmailLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final EmailLogRepository emailLogRepository;

    @Value("${app.email.from}")
    private String fromEmail;

    @Value("${app.email.enabled}")
    private boolean emailEnabled;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    public EmailService(JavaMailSender mailSender, EmailLogRepository emailLogRepository) {
        this.mailSender = mailSender;
        this.emailLogRepository = emailLogRepository;
    }

    @Async
    public void sendBookingConfirmationAsync(Booking booking, User user, Event event, List<BookingSeat> seats) {
        String subject = "Booking Confirmation - " + booking.getReference();
        StringBuilder html = new StringBuilder();
        html.append("<html><body style='font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto;'>");
        html.append("<div style='background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); padding: 30px; text-align: center; border-radius: 10px 10px 0 0;'>");
        html.append("<h1 style='color: white; margin: 0;'>🎬 Booking Confirmed!</h1>");
        html.append("</div>");
        html.append("<div style='background: #f8f9fa; padding: 30px; border-radius: 0 0 10px 10px;'>");
        html.append("<h2 style='color: #333;'>").append(event.getTitle()).append("</h2>");
        html.append("<table style='width: 100%; border-collapse: collapse;'>");
        html.append("<tr><td style='padding: 8px 0; color: #666;'>Booking Reference:</td><td style='padding: 8px 0; font-weight: bold;'>").append(booking.getReference()).append("</td></tr>");
        html.append("<tr><td style='padding: 8px 0; color: #666;'>Customer:</td><td style='padding: 8px 0;'>").append(user.getFullName()).append("</td></tr>");
        html.append("<tr><td style='padding: 8px 0; color: #666;'>Venue:</td><td style='padding: 8px 0;'>").append(event.getVenue().getName()).append("</td></tr>");
        html.append("<tr><td style='padding: 8px 0; color: #666;'>Date:</td><td style='padding: 8px 0;'>").append(event.getEventDate()).append("</td></tr>");
        html.append("<tr><td style='padding: 8px 0; color: #666;'>Time:</td><td style='padding: 8px 0;'>").append(event.getStartTime()).append("</td></tr>");

        html.append("<tr><td style='padding: 8px 0; color: #666;'>Seats:</td><td style='padding: 8px 0;'>");
        for (BookingSeat bs : seats) {
            html.append(bs.getEventSeat().getSeat().getLabel()).append(" (")
                .append(bs.getEventSeat().getCategory().getName()).append(") - ₹")
                .append(bs.getPricePaid()).append("<br>");
        }
        html.append("</td></tr>");
        html.append("<tr><td style='padding: 8px 0; color: #666; font-weight: bold;'>Total:</td><td style='padding: 8px 0; font-weight: bold; font-size: 18px; color: #667eea;'>₹").append(booking.getTotalAmount()).append("</td></tr>");
        html.append("</table>");

        if (booking.getQrCodeData() != null) {
            html.append("<div style='text-align: center; margin: 20px 0;'>");
            html.append("<p style='color: #666;'>Scan this QR code at the venue:</p>");
            html.append("<img src='").append(booking.getQrCodeData()).append("' alt='QR Code' style='width: 200px; height: 200px;'/>");
            html.append("</div>");
        }

        html.append("<p style='text-align: center; color: #999; font-size: 12px; margin-top: 30px;'>This is an automated confirmation. Please keep this email for your records.</p>");
        html.append("</div></body></html>");

        sendEmail(user.getEmail(), subject, html.toString(), user, "BOOKING_CONFIRMATION");
    }

    @Async
    public void sendWaitlistOfferAsync(User user, Event event, String seatLabel, String token,
                                        LocalDateTime expiresAt, String frontendUrl) {
        String subject = "🎫 Seat Available! Complete your booking for " + event.getTitle();
        String acceptUrl = frontendUrl + "/waitlist/accept/" + token;

        StringBuilder html = new StringBuilder();
        html.append("<html><body style='font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto;'>");
        html.append("<div style='background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%); padding: 30px; text-align: center; border-radius: 10px 10px 0 0;'>");
        html.append("<h1 style='color: white; margin: 0;'>🎉 Great News!</h1>");
        html.append("<p style='color: white;'>A seat is now available</p>");
        html.append("</div>");
        html.append("<div style='background: #f8f9fa; padding: 30px; border-radius: 0 0 10px 10px;'>");
        html.append("<h2 style='color: #333;'>").append(event.getTitle()).append("</h2>");
        html.append("<p>Seat <strong>").append(seatLabel).append("</strong> has become available!</p>");
        html.append("<p>You have until <strong>").append(expiresAt.format(DateTimeFormatter.ofPattern("HH:mm, dd MMM yyyy"))).append("</strong> to complete your booking.</p>");
        html.append("<div style='text-align: center; margin: 20px 0;'>");
        html.append("<a href='").append(acceptUrl).append("' style='background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: white; padding: 15px 30px; text-decoration: none; border-radius: 5px; font-size: 16px; font-weight: bold;'>Accept & Book Now</a>");
        html.append("</div>");
        html.append("<p style='color: #999; font-size: 12px;'>If you don't complete the booking in time, the seat will be offered to the next person in the waitlist.</p>");
        html.append("</div></body></html>");

        sendEmail(user.getEmail(), subject, html.toString(), user, "WAITLIST_OFFER");
    }

    private void sendEmail(String to, String subject, String htmlContent, User user, String type) {
        EmailLog log = new EmailLog();
        log.setUser(user);
        log.setRecipientEmail(to);
        log.setSubject(subject);
        log.setEmailType(type);
        log.setStatus("PENDING");

        try {
            if (emailEnabled) {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
                helper.setFrom(fromEmail);
                helper.setTo(to);
                helper.setSubject(subject);
                helper.setText(htmlContent, true);
                mailSender.send(message);

                log.setStatus("SENT");
                log.setSentAt(LocalDateTime.now());
                logger.info("Email sent to {} - {}", to, subject);
            } else {
                log.setStatus("SKIPPED");
                logger.info("Email sending disabled. Would have sent to {} - {}", to, subject);
            }
        } catch (Exception e) {
            log.setStatus("FAILED");
            log.setErrorMessage(e.getMessage());
            logger.error("Failed to send email to {} - {}", to, subject, e);
        }

        emailLogRepository.save(log);
    }
}
