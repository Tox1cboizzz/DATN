package com.app.entity;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import lombok.Data;

@SuppressWarnings("serial")
@Data
@Entity
@Table(name = "Orders")
public class Order implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    String address;
    String phoneNumber;
    Float totalAmount;
    Boolean pay;
    String status;
    @Temporal(TemporalType.DATE)
    Date createDate = new Date();

    @ManyToOne
    @JoinColumn(name = "Username", referencedColumnName = "username")
    Account account;
    String paymentMethod;

    @ManyToOne
    @JoinColumn(name = "voucher_id")
    Voucher voucher;

    @Column(name = "discount_amount")
    Double discountAmount;

    @Column(name = "subtotal")
    Double subtotal;

    @JsonIgnore
    @OneToMany(mappedBy = "order")
    List<OrderDetail> orderDetails;

    @Column(name = "shipping_fee")
    private Double shippingFee = 0.0;

    @Column(name = "province")
    private String province;

    @Column(name = "district")
    private String district;

    @Column(name = "order_type")
    private String orderType;

}
