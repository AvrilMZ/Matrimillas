package ar.uba.fi.ingsoft1.product_example.services.notifications;

import ar.uba.fi.ingsoft1.product_example.model.user.User;

record NotificationMail(User recipient, String subject, String body) {}
