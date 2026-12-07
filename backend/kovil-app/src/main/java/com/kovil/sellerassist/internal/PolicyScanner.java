package com.kovil.sellerassist.internal;

import com.kovil.sellerassist.api.SellerAssistDtos.PolicyFlag;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Keyword screen for counterfeit and prohibited-item wording (ko, en, zh, vi). */
final class PolicyScanner {

  private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
  private static final List<Rule> RULES =
      List.of(
          new Rule(
              "COUNTERFEIT_TERM",
              Pattern.compile(
                  "\\breplica\\b|\\bfake\\b|\\bcounterfeit\\b|\\bsuper\\s?copy\\b"
                      + "|짝퉁|레플리카|仿冒|高仿|hàng giả|hàng nhái",
                  FLAGS)),
          new Rule(
              "PROHIBITED_ITEM",
              Pattern.compile(
                  "\\bfirearms?\\b|\\bnarcotics?\\b|\\bdrugs?\\b|마약|총기|毒品|枪支|ma túy|súng", FLAGS)));

  private PolicyScanner() {}

  static List<PolicyFlag> scan(String text) {
    List<PolicyFlag> flags = new ArrayList<>();
    for (Rule rule : RULES) {
      Matcher matcher = rule.pattern().matcher(text);
      if (matcher.find()) {
        flags.add(new PolicyFlag(rule.code(), matcher.group()));
      }
    }
    return List.copyOf(flags);
  }

  private record Rule(String code, Pattern pattern) {}
}
