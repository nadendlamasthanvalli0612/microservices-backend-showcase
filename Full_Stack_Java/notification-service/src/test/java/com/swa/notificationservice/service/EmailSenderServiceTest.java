package com.swa.notificationservice.service;

import com.swa.proj3commonmodule.dto.EmailDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class EmailSenderServiceTest {

    private EmailDto newEmailDto;

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailSenderService emailSenderService;

    @BeforeEach
    public void beforeEach() {
        newEmailDto = createEmailDto();
        ReflectionTestUtils.setField(emailSenderService, "fromEmail", "noreply@swa.test");
    }

    private EmailDto createEmailDto() {
        EmailDto emailDto = new EmailDto();
        emailDto.setMessage("Hello World!");
        emailDto.setEmail("testmailswa@gmail.com");
        emailDto.setSubject("Test Mail");
        return emailDto;
    }

    @Test
    public void sendMail() {
        Boolean sent = emailSenderService.sendMail(newEmailDto);

        ArgumentCaptor<SimpleMailMessage> messageCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(messageCaptor.capture());
        SimpleMailMessage message = messageCaptor.getValue();
        assertTrue(sent);
        assertEquals("noreply@swa.test", message.getFrom());
        assertArrayEquals(new String[]{"testmailswa@gmail.com"}, message.getTo());
        assertEquals("Test Mail", message.getSubject());
        assertEquals("Hello World!", message.getText());
    }

    @Test
    public void sendMailReturnsFalseWhenMailSenderFails() {
        doThrow(new MailSendException("smtp unavailable")).when(mailSender).send(any(SimpleMailMessage.class));

        Boolean sent = emailSenderService.sendMail(newEmailDto);

        assertFalse(sent);
    }
}
