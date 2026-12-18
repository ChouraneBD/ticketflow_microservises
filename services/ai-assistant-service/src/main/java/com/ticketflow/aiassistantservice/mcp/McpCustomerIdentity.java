package com.ticketflow.aiassistantservice.mcp;

/**
 * Integration contract for the trusted authentication/linked account layer.
 * Resolve the verified customer for EACH invocation; return null if unlinked.
 * Never use an LLM argument, a raw client header, or a shared fixed identity.
 * The provider must be bound to the current invocation, including across
 * any transport/executor boundary. Without a provider, private tools deny access.
 */
@FunctionalInterface
public interface McpCustomerIdentity {
    String currentCustomerId();
}
