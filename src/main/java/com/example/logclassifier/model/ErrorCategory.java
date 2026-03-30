package com.example.logclassifier.model;

/**
 * Sub-classification for {@link LogLevel#ERROR} lines. Non-error lines use {@code null}.
 */
public enum ErrorCategory {
    /** Payments, billing, external payment APIs. */
    PAYMENT,
    /** JDBC/SQL, connection pools, deadlocks. */
    DATABASE,
    /** Authn/authz, tokens, credentials. */
    AUTHENTICATION,
    /** Input/schema/business validation failures. */
    VALIDATION,
    /** Timeouts, sockets, TLS, DNS, connectivity. */
    NETWORK,
    /** Generic application/runtime failures (NPE, IllegalState, etc.). */
    APPLICATION,
    /** Error line did not match any category rule. */
    UNKNOWN
}
