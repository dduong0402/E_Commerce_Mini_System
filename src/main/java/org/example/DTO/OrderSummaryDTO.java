package org.example.DTO;

import lombok.Getter;
import lombok.Setter;

@Getter@Setter
public class OrderSummaryDTO {
    private Long orderId;
    private Double total;

    public OrderSummaryDTO(Long orderId, Double total){
        this.orderId = orderId;
        this.total = total;
    }
}
