package com.devsync.domain.enums;

/**
 * Severity bands for merge conflict predictions.
 * Derived from the weighted overlap score:
 *  CRITICAL  >= 0.75
 *  HIGH      >= 0.50
 *  MEDIUM    >= 0.25
 *  LOW        < 0.25
 */
public enum ConflictSeverity {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}
