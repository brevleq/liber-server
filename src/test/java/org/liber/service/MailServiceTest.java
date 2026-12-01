/*
 * Copyright (c) 2020 - 2026 Hudson Orsine Assumpção.
 *
 * This file is part of Liber Server.
 *
 * Liber Server is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or any later
 * version.
 *
 * Liber Server is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with Liber Server.  If not, see <https://www.gnu.org/licenses/>
 */

package org.liber.service;

import io.github.jhipster.config.JHipsterProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.liber.config.Constants;
import org.liber.domain.entities.User;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.MessageSource;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.thymeleaf.spring5.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.StringTemplateResolver;

import javax.mail.Message;
import javax.mail.Multipart;
import javax.mail.Session;
import javax.mail.internet.MimeMessage;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.liber.RandomData.randomEmail;
import static org.liber.RandomData.randomString;
import static org.liber.domain.entities.UserHelper.aUser;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link MailService}.
 */
@ExtendWith(MockitoExtension.class)
class MailServiceTest {

    private final String from = randomEmail();
    private final String baseUrl = "https://" + randomString() + ".com";
    private final MimeMessage mimeMessage = new MimeMessage((Session) null);
    @Mock
    private JavaMailSender javaMailSender;
    @Mock
    private MessageSource messageSource;
    private MailService sut;

    /**
     * Creates the service with mail properties that have a random sender and base URL, and a real template engine
     * that reads each template name as the template text ({@link SpringTemplateEngine#process} is final and can't be
     * mocked).
     */
    @BeforeEach
    void setUp() {
        JHipsterProperties jHipsterProperties = new JHipsterProperties();
        jHipsterProperties.getMail().setFrom(from);
        jHipsterProperties.getMail().setBaseUrl(baseUrl);
        StringTemplateResolver templateResolver = new StringTemplateResolver();
        templateResolver.setTemplateMode(TemplateMode.TEXT);
        SpringTemplateEngine templateEngine = new SpringTemplateEngine();
        templateEngine.setTemplateResolver(templateResolver);
        sut = new MailService(jHipsterProperties, javaMailSender, messageSource, templateEngine);
    }

    /**
     * Tests for {@link MailService#sendEmail(String, String, String, boolean, boolean)}.
     */
    @Nested
    class SendEmail {

        /**
         * Given a recipient, subject and content,
         * when a plain text email is sent,
         * then a message with that recipient, the configured sender, the subject and the content as plain text is sent.
         */
        @Test
        void shouldSendPlainTextMessageWhenEmailIsNotHtml() throws Exception {
            // given
            String to = randomEmail();
            String subject = randomString();
            String content = randomString();
            when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

            // when
            sut.sendEmail(to, subject, content, false, false);

            // then
            verify(javaMailSender).send(mimeMessage);
            assertThat(mimeMessage.getRecipients(Message.RecipientType.TO)).extracting(Object::toString).containsExactly(to);
            assertThat(mimeMessage.getFrom()).extracting(Object::toString).containsExactly(from);
            assertThat(mimeMessage.getSubject()).isEqualTo(subject);
            assertThat(mimeMessage.getContent()).isEqualTo(content);
            assertThat(mimeMessage.getDataHandler().getContentType()).startsWith("text/plain");
        }

        /**
         * Given HTML content,
         * when an HTML email is sent,
         * then the message content is sent as HTML.
         */
        @Test
        void shouldSendHtmlMessageWhenEmailIsHtml() throws Exception {
            // given
            String content = "<p>" + randomString() + "</p>";
            when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

            // when
            sut.sendEmail(randomEmail(), randomString(), content, false, true);

            // then
            verify(javaMailSender).send(mimeMessage);
            assertThat(mimeMessage.getContent()).isEqualTo(content);
            assertThat(mimeMessage.getDataHandler().getContentType()).startsWith("text/html");
        }

        /**
         * Given a multipart email,
         * when it is sent,
         * then the message is sent as multipart.
         */
        @Test
        void shouldSendMultipartMessageWhenEmailIsMultipart() throws Exception {
            // given
            when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

            // when
            sut.sendEmail(randomEmail(), randomString(), randomString(), true, false);

            // then
            verify(javaMailSender).send(mimeMessage);
            assertThat(mimeMessage.getContent()).isInstanceOf(Multipart.class);
        }

        /**
         * Given a mail server that fails to send,
         * when an email is sent,
         * then no exception is thrown.
         */
        @Test
        void shouldNotThrowWhenMailSenderFails() throws Exception {
            // given
            when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);
            doThrow(new MailSendException(randomString())).when(javaMailSender).send(mimeMessage);

            // when / then
            assertThatCode(() -> sut.sendEmail(randomEmail(), randomString(), randomString(), false, false))
                .doesNotThrowAnyException();
        }

        /**
         * Given an invalid recipient address,
         * when an email is sent,
         * then nothing is sent and no exception is thrown.
         */
        @Test
        void shouldNotSendWhenRecipientAddressIsInvalid() throws Exception {
            // given
            String invalidAddress = "<" + randomString();
            when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

            // when / then
            assertThatCode(() -> sut.sendEmail(invalidAddress, randomString(), randomString(), false, false))
                .doesNotThrowAnyException();
            verify(javaMailSender, never()).send(any(MimeMessage.class));
        }
    }

    /**
     * Tests for {@link MailService#sendEmailFromTemplate(User, String, String)}.
     */
    @Nested
    class SendEmailFromTemplate {

        /**
         * Given a user with an email,
         * when an email is sent from a template,
         * then the rendered template is sent as HTML to the user's email with the subject translated in the user's language.
         */
        @Test
        void shouldSendRenderedTemplateWithTranslatedSubjectWhenUserHasEmail() throws Exception {
            // given
            User user = aUser().withEmail(randomEmail()).withLangKey("pt-br").build();
            String content = "<p>" + randomString() + "</p>";
            String titleKey = randomString();
            String subject = randomString();
            when(messageSource.getMessage(titleKey, null, Locale.forLanguageTag("pt-br"))).thenReturn(subject);
            when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

            // when
            sut.sendEmailFromTemplate(user, content, titleKey);

            // then
            verify(javaMailSender).send(mimeMessage);
            assertThat(mimeMessage.getRecipients(Message.RecipientType.TO)).extracting(Object::toString)
                .containsExactly(user.getEmail());
            assertThat(mimeMessage.getSubject()).isEqualTo(subject);
            assertThat(mimeMessage.getContent()).isEqualTo(content);
            assertThat(mimeMessage.getDataHandler().getContentType()).startsWith("text/html");
        }

        /**
         * Given a user with an email and a language,
         * when an email is sent from a template,
         * then the template is rendered in the user's language with the user and the configured base URL.
         */
        @Test
        void shouldRenderTemplateWithUserAndBaseUrlInUserLanguage() throws Exception {
            // given
            User user = aUser().withLangKey("pt-br").build();
            String template = "[[${user.login}]] [[${baseUrl}]] [[${#locale}]]";
            String titleKey = randomString();
            when(messageSource.getMessage(titleKey, null, Locale.forLanguageTag("pt-br"))).thenReturn(randomString());
            when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

            // when
            sut.sendEmailFromTemplate(user, template, titleKey);

            // then
            assertThat(mimeMessage.getContent())
                .isEqualTo(user.getLogin() + " " + baseUrl + " " + Locale.forLanguageTag("pt-br"));
        }

        /**
         * Given a user without email,
         * when an email is sent from a template,
         * then no template is rendered and nothing is sent.
         */
        @Test
        void shouldNotSendWhenUserHasNoEmail() throws Exception {
            // given
            User user = aUser().withEmail(null).build();

            // when
            sut.sendEmailFromTemplate(user, randomString(), randomString());

            // then
            verifyNoInteractions(messageSource, javaMailSender);
        }

        /**
         * Given a user with an email but no language,
         * when an email is sent from a template,
         * then the email is sent with the template and subject in the default language
         * ({@link Constants#DEFAULT_LANGUAGE}).
         */
        @Test
        @Disabled("Bug: MailService.sendEmailFromTemplate throws NullPointerException when the user has no language")
        void shouldSendEmailInDefaultLanguageWhenUserHasNoLanguage() throws Exception {
            // given
            User user = aUser().withLangKey(null).build();
            String titleKey = randomString();
            String subject = randomString();
            Locale defaultLocale = Locale.forLanguageTag(Constants.DEFAULT_LANGUAGE);
            when(messageSource.getMessage(titleKey, null, defaultLocale)).thenReturn(subject);
            when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

            // when
            sut.sendEmailFromTemplate(user, "[[${#locale}]]", titleKey);

            // then
            verify(javaMailSender).send(mimeMessage);
            assertThat(mimeMessage.getSubject()).isEqualTo(subject);
            assertThat(mimeMessage.getContent()).isEqualTo(defaultLocale.toString());
        }
    }

    /**
     * Tests for {@link MailService#sendActivationEmail(User)}.
     */
    @Nested
    class SendActivationEmail {

        /**
         * Given a user with an email,
         * when the activation email is sent,
         * then the activation template is sent with the activation title.
         */
        @Test
        void shouldSendActivationTemplateWithActivationTitle() throws Exception {
            // given
            User user = aUser().withLangKey("pt-br").build();
            String subject = randomString();
            when(messageSource.getMessage("email.activation.title", null, Locale.forLanguageTag("pt-br"))).thenReturn(subject);
            when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

            // when
            sut.sendActivationEmail(user);

            // then
            verify(javaMailSender).send(mimeMessage);
            assertThat(mimeMessage.getRecipients(Message.RecipientType.TO)).extracting(Object::toString)
                .containsExactly(user.getEmail());
            assertThat(mimeMessage.getSubject()).isEqualTo(subject);
            assertThat(mimeMessage.getContent()).isEqualTo("mail/activationEmail");
        }
    }

    /**
     * Tests for {@link MailService#sendCreationEmail(User)}.
     */
    @Nested
    class SendCreationEmail {

        /**
         * Given a user with an email,
         * when the creation email is sent,
         * then the creation template is sent with the activation title.
         */
        @Test
        void shouldSendCreationTemplateWithActivationTitle() throws Exception {
            // given
            User user = aUser().withLangKey("pt-br").build();
            String subject = randomString();
            when(messageSource.getMessage("email.activation.title", null, Locale.forLanguageTag("pt-br"))).thenReturn(subject);
            when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

            // when
            sut.sendCreationEmail(user);

            // then
            verify(javaMailSender).send(mimeMessage);
            assertThat(mimeMessage.getRecipients(Message.RecipientType.TO)).extracting(Object::toString)
                .containsExactly(user.getEmail());
            assertThat(mimeMessage.getSubject()).isEqualTo(subject);
            assertThat(mimeMessage.getContent()).isEqualTo("mail/creationEmail");
        }
    }

    /**
     * Tests for {@link MailService#sendPasswordResetMail(User)}.
     */
    @Nested
    class SendPasswordResetMail {

        /**
         * Given a user with an email,
         * when the password reset email is sent,
         * then the password reset template is sent with the reset title.
         */
        @Test
        void shouldSendPasswordResetTemplateWithResetTitle() throws Exception {
            // given
            User user = aUser().withLangKey("pt-br").build();
            String subject = randomString();
            when(messageSource.getMessage("email.reset.title", null, Locale.forLanguageTag("pt-br"))).thenReturn(subject);
            when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);

            // when
            sut.sendPasswordResetMail(user);

            // then
            verify(javaMailSender).send(mimeMessage);
            assertThat(mimeMessage.getRecipients(Message.RecipientType.TO)).extracting(Object::toString)
                .containsExactly(user.getEmail());
            assertThat(mimeMessage.getSubject()).isEqualTo(subject);
            assertThat(mimeMessage.getContent()).isEqualTo("mail/passwordResetEmail");
        }
    }
}
