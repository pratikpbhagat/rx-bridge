package com.rxbridge.patient.billing;

import com.rxbridge.patient.domain.Order;
import com.rxbridge.patient.domain.Treatment;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Wraps the Stripe Java SDK. Uses inline price_data (no pre-provisioned
 * Stripe Products/Prices required) so this runs against any fresh Stripe test
 * account out of the box.
 */
@Service
public class StripeService {

    @Value("${rxbridge.web-base-url:http://localhost:3000}")
    private String webBaseUrl;

    public Session createOneOffCheckoutSession(Order order, Treatment treatment) throws StripeException {
        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(webBaseUrl + "/account/orders/" + order.getId() + "?checkout=success")
                .setCancelUrl(webBaseUrl + "/account/orders/" + order.getId() + "?checkout=cancelled")
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency("gbp")
                                .setUnitAmount(toMinorUnits(order.getTotalAmount()))
                                .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName(treatment.getName())
                                        .build())
                                .build())
                        .build())
                .putMetadata("orderId", order.getId().toString())
                .build();
        return Session.create(params);
    }

    public Session createSubscriptionCheckoutSession(Order order, Treatment treatment) throws StripeException {
        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.SUBSCRIPTION)
                .setSuccessUrl(webBaseUrl + "/account/subscriptions?checkout=success")
                .setCancelUrl(webBaseUrl + "/account/subscriptions?checkout=cancelled")
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency("gbp")
                                .setUnitAmount(toMinorUnits(order.getTotalAmount()))
                                .setRecurring(SessionCreateParams.LineItem.PriceData.Recurring.builder()
                                        .setIntervalCount(treatment.getBillingIntervalDays().longValue())
                                        .setInterval(SessionCreateParams.LineItem.PriceData.Recurring.Interval.DAY)
                                        .build())
                                .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName(treatment.getName())
                                        .build())
                                .build())
                        .build())
                .putMetadata("orderId", order.getId().toString())
                .build();
        return Session.create(params);
    }

    private long toMinorUnits(BigDecimal amount) {
        return amount.multiply(BigDecimal.valueOf(100)).longValueExact();
    }
}
