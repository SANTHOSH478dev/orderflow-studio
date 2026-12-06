package com.orderpulse.service;

import com.orderpulse.model.OrderStatus;
import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.common.AttributesBuilder;
import io.opentelemetry.api.logs.Logger;
import io.opentelemetry.api.logs.Severity;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Map;

/**
 * Emits business telemetry events to both SLF4J logs and Azure Monitor Application Insights
 * via the OpenTelemetry Logs Bridge using the 'microsoft.custom_event.name' attribute.
 *
 * When running locally without the Application Insights Java Agent attached,
 * GlobalOpenTelemetry.get() safely acts as a no-op so the app never fails.
 *
 * Privacy rule: NEVER pass passwords, tokens, emails, or customer names into telemetry.
 */
public class TelemetryService {

    private static final org.slf4j.Logger log = LoggerFactory.getLogger(TelemetryService.class);
    private static final AttributeKey<String> CUSTOM_EVENT_NAME_KEY =
            AttributeKey.stringKey("microsoft.custom_event.name");

    public void trackOrderCreated(long orderId, int quantity) {
        emitEvent("OrderCreated", Severity.INFO, Map.of(
                "orderId", String.valueOf(orderId),
                "quantity", String.valueOf(quantity),
                "status", OrderStatus.CREATED.name()
        ));
    }

    public void trackOrderUpdated(long orderId, String updateType, OrderStatus status) {
        emitEvent("OrderUpdated", Severity.INFO, Map.of(
                "orderId", String.valueOf(orderId),
                "updateType", updateType,
                "status", status.name()
        ));
    }

    public void trackOrderCancelled(long orderId, OrderStatus previousStatus) {
        emitEvent("OrderCancelled", Severity.INFO, Map.of(
                "orderId", String.valueOf(orderId),
                "previousStatus", previousStatus.name()
        ));
    }

    public void trackInvalidOrderRequest(String reasonCode) {
        emitEvent("InvalidOrderRequest", Severity.WARN, Map.of(
                "reason", reasonCode
        ));
    }

    public void trackInvalidStatusTransition(long orderId, OrderStatus currentStatus, OrderStatus targetStatus) {
        log.warn("Invalid status update: orderId={}, from={}, to={}", orderId, currentStatus, targetStatus);
        emitEvent("InvalidStatusTransition", Severity.WARN, Map.of(
                "orderId", String.valueOf(orderId),
                "fromStatus", currentStatus.name(),
                "toStatus", targetStatus == null ? "NULL" : targetStatus.name()
        ));
    }

    public void trackLoginFailed() {
        // Count-only event: deliberately excludes email, username, or IP PII
        emitEvent("LoginFailed", Severity.WARN, Collections.emptyMap());
    }

    protected void emitEvent(String eventName, Severity severity, Map<String, String> properties) {
        log.info("BusinessEvent name={} props={}", eventName, properties);
        try {
            Logger otelLogger = GlobalOpenTelemetry.get().getLogsBridge().get("com.orderpulse.telemetry");
            AttributesBuilder attrBuilder = Attributes.builder().put(CUSTOM_EVENT_NAME_KEY, eventName);
            properties.forEach(attrBuilder::put);

            otelLogger.logRecordBuilder()
                    .setSeverity(severity)
                    .setBody(eventName)
                    .setAllAttributes(attrBuilder.build())
                    .emit();
        } catch (Exception e) {
            // Never break business transactions if telemetry fails
            log.debug("OpenTelemetry emit skipped: {}", e.getMessage());
        }
    }
}
