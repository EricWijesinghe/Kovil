package com.kovil.fraud.internal;

import com.kovil.fraud.api.FraudAction;
import java.util.List;

record RiskResult(int score, FraudAction action, List<String> signals) {}
