package com.app.entity;

import java.io.Serializable;

import jakarta.persistence.*;
import lombok.Data;

@SuppressWarnings("serial")
@Data
@Entity
@Table(name = "Orderdetails")
public class OrderDetail implements Serializable {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	Long id;
	Integer quantity;
	Boolean reviewstatus;
	@Column(columnDefinition = "NVARCHAR(255)")
	String size;
	@ManyToOne
	@JoinColumn(name = "product_id")
	Product product;
	@ManyToOne
	@JoinColumn(name = "order_id")
	Order order;

	@Column(name = "unit_price")
	private Double unitPrice;
}
