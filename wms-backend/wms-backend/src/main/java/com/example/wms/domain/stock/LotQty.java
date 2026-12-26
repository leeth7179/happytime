package com.example.wms.domain.stock;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LotQty(LocalDate expiryDate, BigDecimal qty) {}
