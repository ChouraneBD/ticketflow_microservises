package com.ticketflow.paymentservice.adapter;

import com.ticketflow.paymentservice.enums.PaymentOutcome;
import com.ticketflow.paymentservice.enums.PaymentStatus;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Profile;

@Component
@Profile("demo & !prod & !production")
public class SimulatedPaymentAdapter implements PaymentProviderAdapter {

    @Override
    public PaymentStatus simulate(PaymentOutcome outcome) {
        return switch (outcome) {
            case SUCCESS -> PaymentStatus.SUCCEEDED;
            case FAILURE -> PaymentStatus.FAILED;
            case CANCELLED -> PaymentStatus.CANCELLED;
        };
    }
}
