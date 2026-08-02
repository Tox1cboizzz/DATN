package com.app.dto;

import java.math.BigDecimal;
import java.util.Date;

public interface ProductTableDTO {
    Integer getId();
    String getImage();
    String getImage1();
    String getImage2();
    String getImage3();
    Integer getTotalQuantity();
    String getName();
    String getBrandName();
    Integer getBrandId();
    String getColorName();
    Integer getColorId();
    String getCategoryName();
    Integer getCategoryId();
    Double getPrice();
    BigDecimal getDiscountRate();
    String getDescription();
    Boolean getAvailable();
    Date getCreateDate();
}