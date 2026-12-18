package com.ticketflow.paymentservice.adapter;

import com.ticketflow.paymentservice.enums.PaymentOutcome;
import com.ticketflow.paymentservice.enums.PaymentStatus;

public interface PaymentProviderAdapter {
    PaymentStatus simulate(PaymentOutcome outcome);
}
