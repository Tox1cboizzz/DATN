package com.app.dto;

import lombok.Data;

@Data
public class ReviewDTO {
    private Long orderDetailId;
    private int productId;
    private String username;
    private Integer rating;
    private String comment;
}
