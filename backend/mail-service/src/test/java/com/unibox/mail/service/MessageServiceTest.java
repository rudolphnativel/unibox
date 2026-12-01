package com.unibox.mail.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.unibox.mail.config.MailServiceProperties;
import com.unibox.mail.dto.request.SendMessageRequest;
import com.unibox.mail.dto.response.PageResponse;
import com.unibox.mail.dto.response.SentMessageResponse;
import com.unibox.mail.entity.MailAccount;
import com.unibox.mail.entity.SentMessage;
import com.unibox.mail.exception.QuotaExceededException;
import com.unibox.mail.mapper.SentMessageMapperImpl;
import com.unibox.mail.repository.SentMessageRepository;
import com.unibox.mail.transport.MailConnector;
import com.unibox.mail.transport.OutgoingMessage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
class MessageServiceTest {

    private static final UUID OWNER = UUID.randomUUID();
    private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

    @Mock private MailAccountService accountService;
    @Mock private SentMessageRepository sentMessages;
    @Mock private MailConnector connector;

    private MessageService service;

    @BeforeEach
    void setUp() {
        MailServiceProperties properties =
                new MailServiceProperties(
                        new MailServiceProperties.Jwt("issuer", "audience", "http://unused"),
                        "unused",
                        false,
                        false,
                        Set.of(465),
                        Duration.ofSeconds(5),
                        2);
        service =
                new MessageService(
                        accountService,
                        sentMessages,
                        new SentMessageMapperImpl(),
                        connector,
                        properties,
                        Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void sendsFromTheAccountAddressAndRecordsTheMessage() {
        MailAccount account = new MailAccount();
        account.setEmailAddress("jane@example.com");
        account.setDisplayName("Jane");
        UUID accountId = UUID.randomUUID();
        when(accountService.find(OWNER, accountId)).thenReturn(account);
        when(sentMessages.save(any(SentMessage.class))).thenAnswer(call -> call.getArgument(0));

        SentMessageResponse response =
                service.send(
                        OWNER,
                        new SendMessageRequest(
                                accountId, List.of("bob@example.com"), null, "Hi", "Body"));

        ArgumentCaptor<OutgoingMessage> outgoing = ArgumentCaptor.forClass(OutgoingMessage.class);
        verify(connector).send(any(), outgoing.capture());
        assertThat(outgoing.getValue().from()).isEqualTo("jane@example.com");
        assertThat(outgoing.getValue().cc()).isEmpty();
        assertThat(response.to()).containsExactly("bob@example.com");
        assertThat(response.sentAt()).isEqualTo(NOW);
    }

    @Test
    void stopsAtTheHourlyQuotaBeforeContactingAnyServer() {
        when(sentMessages.countByUserIdAndSentAtAfter(OWNER, NOW.minus(Duration.ofHours(1))))
                .thenReturn(2L);

        assertThatThrownBy(
                        () ->
                                service.send(
                                        OWNER,
                                        new SendMessageRequest(
                                                UUID.randomUUID(),
                                                List.of("bob@example.com"),
                                                List.of(),
                                                "Hi",
                                                "Body")))
                .isInstanceOf(QuotaExceededException.class);

        verifyNoInteractions(connector);
        verify(sentMessages, never()).save(any());
    }

    @Test
    void pagesTheHistory() {
        SentMessage message =
                new SentMessage(OWNER, UUID.randomUUID(), "a@x.com,b@x.com", "", "Hi", NOW);
        when(sentMessages.findByUserIdOrderBySentAtDesc(OWNER, PageRequest.of(0, 10)))
                .thenReturn(new PageImpl<>(List.of(message), PageRequest.of(0, 10), 1));

        PageResponse<SentMessageResponse> page = service.sent(OWNER, PageRequest.of(0, 10));

        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.content().getFirst().to()).containsExactly("a@x.com", "b@x.com");
        assertThat(page.content().getFirst().cc()).isEmpty();
    }
}
