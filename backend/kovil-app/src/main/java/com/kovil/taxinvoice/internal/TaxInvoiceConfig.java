package com.kovil.taxinvoice.internal;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(TaxInvoiceProperties.class)
class TaxInvoiceConfig {}
