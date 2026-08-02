package com.app.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.*;
import lombok.Data;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@SuppressWarnings("serial")
@Data
@Entity
@Table(name = "products")
@JsonIgnoreProperties(ignoreUnknown = true)
public class Product implements Serializable {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	Integer id;
	String name;
	String image;
	String image1;
	String image2;
	String image3;
	String description;
	Double price;
	@Temporal(TemporalType.DATE)
	@Column(name = "createdate")
	Date createDate = new Date();
	Boolean available;
	@ManyToOne
	@JoinColumn(name = "categoryid")
	Category category;
	@ManyToOne
	@JoinColumn(name = "brand_id")
	Brand brand;
	@ManyToOne
	@JoinColumn(name = "color_id")
	Color color;
	@JsonIgnore
	@OneToMany(mappedBy = "product")
	List<OrderDetail> orderDetails;
	@JsonIgnore
	@OneToMany(mappedBy = "product")
	List<ProductSize> productSizes;

	@Column(name = "discount_rate", precision = 5, scale = 2)
	private BigDecimal discountRate;

	@Override
	public String toString() {
		return "Product{" +
				"id=" + id +
				", name='" + name + '\'' +
				", price=" + price +
				", color='" + color + '\'' +
				'}';
		// KHÔNG in orders, images hay các quan hệ khác
	}

	public Double getPrice() {
		if (productSizes != null && !productSizes.isEmpty()) {
			return productSizes.stream()
					.filter(ps -> ps != null && ps.getPrice() != null && ps.getPrice() > 0)
					.mapToDouble(ProductSize::getPrice)
					.min()
					.orElse(this.price != null ? this.price : 0D);
		}
		return this.price != null ? this.price : 0D;
	}

	@Transient
	@JsonIgnore
	public int getTotalQuantity() {
		if (productSizes == null)
			return 0;
		return productSizes.stream()
				.mapToInt(ProductSize::getQuantity)
				.sum();
	}
}
