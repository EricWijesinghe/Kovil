package com.kovil.auth.internal;

/** Who a session is for. Staff sessions get short access tokens and a shorter absolute lifetime. */
enum Audience {
  CUSTOMER,
  STAFF
}
