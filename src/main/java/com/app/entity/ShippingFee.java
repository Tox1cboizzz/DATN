package com.app.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "shipping_fee")
@Data
public class ShippingFee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String province;
    private String district;

    private Double fee;
    private Double freeShipFrom;
    private Boolean isActive = true;
}
