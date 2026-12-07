package com.kovil.seller.internal;

/** 사업자등록번호: 10 digits with the NTS check digit (weights 1,3,7,1,3,7,1,3,5 plus carry). */
final class RegNoValidator {

  private static final int[] WEIGHTS = {1, 3, 7, 1, 3, 7, 1, 3, 5};
  private static final int LENGTH = 10;
  private static final int MODULUS = 10;

  private RegNoValidator() {}

  static boolean isValid(String regNo) {
    if (regNo == null || regNo.length() != LENGTH || !regNo.chars().allMatch(Character::isDigit)) {
      return false;
    }
    int sum = 0;
    for (int i = 0; i < WEIGHTS.length; i++) {
      sum += digit(regNo, i) * WEIGHTS[i];
    }
    sum += digit(regNo, 8) * 5 / MODULUS;
    int check = (MODULUS - sum % MODULUS) % MODULUS;
    return check == digit(regNo, 9);
  }

  private static int digit(String value, int index) {
    return value.charAt(index) - '0';
  }
}
