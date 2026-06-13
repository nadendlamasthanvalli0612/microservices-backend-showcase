package com.swa.notificationservice.controller;

import com.swa.notificationservice.service.EmailSenderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NotificationControllerTest {

    private EmailSenderService emailSenderService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        emailSenderService = mock(EmailSenderService.class);
        NotificationController controller = new NotificationController();
        ReflectionTestUtils.setField(controller, "emailSenderService", emailSenderService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void sendCandidateNotificationSendsMail() throws Exception {
        mockMvc.perform(post("/notification/candidate/send-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"candidate@example.com\",\"subject\":\"Profile\",\"message\":\"Created\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string("Mail Send Successfully..."));

        verify(emailSenderService).sendMail(any());
    }

    @Test
    void sendRecruiterNotificationSendsMail() throws Exception {
        mockMvc.perform(post("/notification/recruiter/send-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"recruiter@example.com\",\"subject\":\"Job\",\"message\":\"Created\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string("Mail Send Successfully..."));

        verify(emailSenderService).sendMail(any());
    }
}
