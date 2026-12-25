package com.shop.governance.application;

import java.util.List;

/** The numbers at the top of the admin page "AI safety". */
public record SafetyReport(List<GuardrailCount> blocks, long helpful, long notHelpful) {
}
