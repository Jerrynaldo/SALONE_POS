package com.salonepos.models;
import java.math.BigDecimal;
public record SaleResult(String saleId, String receiptNumber, BigDecimal total, String status) {}
