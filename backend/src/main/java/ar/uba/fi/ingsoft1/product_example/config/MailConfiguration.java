package ar.uba.fi.ingsoft1.product_example.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

@Configuration
public class MailConfiguration {

    @Bean
    JavaMailSender mailSender(
            @Value("${spring.mail.host:localhost}") String host,
            @Value("${spring.mail.port:25}") int port,
            @Value("${spring.mail.username:}") String username,
            @Value("${spring.mail.password:}") String password,
            @Value("${spring.mail.properties.mail.smtp.auth:false}") String auth,
            @Value("${spring.mail.properties.mail.smtp.starttls.enable:false}") String starttlsEnable,
            @Value("${spring.mail.properties.mail.smtp.starttls.required:false}") String starttlsRequired,
            @Value("${spring.mail.properties.mail.smtp.ssl.enable:false}") String sslEnable) {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost(host);
        mailSender.setPort(port);
        mailSender.setUsername(username);
        mailSender.setPassword(password);
        var props = mailSender.getJavaMailProperties();
        props.put("mail.smtp.auth", Boolean.parseBoolean(auth));
        props.put("mail.smtp.starttls.enable", Boolean.parseBoolean(starttlsEnable));
        props.put("mail.smtp.starttls.required", Boolean.parseBoolean(starttlsRequired));
        props.put("mail.smtp.ssl.enable", Boolean.parseBoolean(sslEnable));
        return mailSender;
    }
}
