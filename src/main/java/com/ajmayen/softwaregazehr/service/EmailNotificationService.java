package com.ajmayen.softwaregazehr.service;

import com.ajmayen.softwaregazehr.model.SupportTicket;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailNotificationService {

    private final JavaMailSender mailSender;

    @Value("${support.email:support@softwaregazehr.com}")
    private String supportEmail;

    @Async
    public void sendTicketCreatedToAdmin(SupportTicket ticket) {
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setTo(supportEmail);
            mail.setSubject("[New Ticket] " + ticket.getTicketNumber() + " - " + ticket.getTitle());
            mail.setText(
                    "A new support ticket has been submitted.\n\n" +
                    "Ticket #: " + ticket.getTicketNumber() + "\n" +
                    "Title: " + ticket.getTitle() + "\n" +
                    "Category: " + ticket.getCategory() + "\n" +
                    "Priority: " + ticket.getPriority() + "\n" +
                    "Client: " + ticket.getClient().getName() + " (" + ticket.getClient().getContactEmail() + ")\n\n" +
                    "Please log in to the admin panel to review and assign this ticket."
            );
            mailSender.send(mail);
            log.info("Ticket-created email sent to admin for ticket {}", ticket.getTicketNumber());
        } catch (Exception e) {
            log.error("Failed to send ticket-created email for ticket {}: {}", ticket.getTicketNumber(), e.getMessage());
        }
    }

    @Async
    public void sendTicketResolvedToClient(SupportTicket ticket) {
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setTo(ticket.getClient().getContactEmail());
            mail.setSubject("[Resolved] Your ticket " + ticket.getTicketNumber() + " has been resolved");
            mail.setText(
                    "Dear " + ticket.getClient().getName() + ",\n\n" +
                    "Your support ticket has been resolved.\n\n" +
                    "Ticket #: " + ticket.getTicketNumber() + "\n" +
                    "Title: " + ticket.getTitle() + "\n" +
                    "Resolution: " + ticket.getResolutionNote() + "\n\n" +
                    "If you are satisfied with the resolution, please close the ticket. " +
                    "If the issue persists, you can reopen it from your portal.\n\n" +
                    "Thank you for contacting support."
            );
            mailSender.send(mail);
            log.info("Ticket-resolved email sent to client {} for ticket {}", ticket.getClient().getContactEmail(), ticket.getTicketNumber());
        } catch (Exception e) {
            log.error("Failed to send ticket-resolved email for ticket {}: {}", ticket.getTicketNumber(), e.getMessage());
        }
    }

    @Async
    public void sendNewMessageNotificationToClient(SupportTicket ticket) {
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setTo(ticket.getClient().getContactEmail());
            mail.setSubject("[Update] New reply on ticket " + ticket.getTicketNumber());
            mail.setText(
                    "Dear " + ticket.getClient().getName() + ",\n\n" +
                    "The support team has replied to your ticket.\n\n" +
                    "Ticket #: " + ticket.getTicketNumber() + "\n" +
                    "Title: " + ticket.getTitle() + "\n\n" +
                    "Please log in to your portal to view the reply and respond."
            );
            mailSender.send(mail);
            log.info("New-message email sent to client {} for ticket {}", ticket.getClient().getContactEmail(), ticket.getTicketNumber());
        } catch (Exception e) {
            log.error("Failed to send message notification for ticket {}: {}", ticket.getTicketNumber(), e.getMessage());
        }
    }
}
