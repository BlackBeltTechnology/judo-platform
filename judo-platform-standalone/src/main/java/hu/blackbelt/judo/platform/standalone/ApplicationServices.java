package hu.blackbelt.judo.platform.standalone;

/*-
 * #%L
 * JUDO Platform Standalone
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import com.google.inject.AbstractModule;
import hu.blackbelt.email.api.EmailService;
import hu.blackbelt.email.impl.EmailServiceImpl;
import hu.blackbelt.email.impl.JavaMailSenderActivator;
import hu.blackbelt.judo.runtime.core.component.ApplicationModule;
import hu.blackbelt.osgi.i18n.api.EnumI18nService;
import hu.blackbelt.osgi.i18n.api.I18nService;
import hu.blackbelt.osgi.i18n.api.LocaleProvider;
import hu.blackbelt.osgi.i18n.resourcebundle.EnumI18nServiceImpl;
import hu.blackbelt.osgi.i18n.resourcebundle.I18nServiceImpl;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Hashtable;
import java.util.Map;

/** Services that only the components of the application use: emails and messages in several languages. */
final class ApplicationServices extends AbstractModule {

    private static final Logger log = LoggerFactory.getLogger(ApplicationServices.class);

    private final ApplicationModule application;
    private final PlatformSettings settings;

    ApplicationServices(final ApplicationModule application, final PlatformSettings settings) {
        this.application = application;
        this.settings = settings;
    }

    @Override
    protected void configure() {
        bind(I18nService.class).toInstance(new I18nServiceImpl() {
            @Override
            protected <T> Runnable publish(final Class<T> type, final T messages) {
                application.register(type, messages);
                return () -> { };
            }
        });
        bind(EnumI18nService.class).toInstance(new EnumI18nServiceImpl());
        if (!application.getAll(LocaleProvider.class).isEmpty()) {
            log.warn("The LocaleProvider of the application is not used: without Karaf the locale has to be given to I18nService.register");
        }

        final Map<String, Object> mail = settings.mail();
        if (mail.isEmpty()) {
            log.info("There is no email service: {} is false, and the host, user or password of a mail server is missing", PlatformSettings.variable("logSmtpServer"));
        } else {
            bind(EmailService.class).toInstance(new EmailServiceImpl(isLogServer(mail) ? new LogSender() : new JavaMailSenderActivator().getJavaMailSender(new Hashtable<>(mail))));
        }
    }

    /** Karaf starts an SMTP server that writes the emails to the log. Here they go there directly. */
    private boolean isLogServer(final Map<String, Object> mail) {
        return settings.flag("logSmtpServer") && mail.get("mail.smtp.host").equals(settings.text("logSmtpServerHost"))
                && mail.get("mail.smtp.port").equals(settings.text("logSmtpServerPort"));
    }

    private static final class LogSender extends JavaMailSenderImpl {

        @Override
        protected void doSend(final MimeMessage[] messages, final Object[] originals) {
            for (MimeMessage message : messages) {
                try {
                    message.saveChanges();
                    final ByteArrayOutputStream data = new ByteArrayOutputStream();
                    message.writeTo(data);
                    log.info("\nFrom: {}\nTo: {}\nData: \n{}", Arrays.toString(message.getFrom()), Arrays.toString(message.getAllRecipients()), data.toString(StandardCharsets.UTF_8));
                } catch (MessagingException | IOException e) {
                    throw new MailPreparationException(e);
                }
            }
        }
    }
}
