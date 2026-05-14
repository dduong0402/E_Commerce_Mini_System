package org.example.DTO;

import lombok.Getter;
import lombok.Setter;

import java.util.Map;

@Getter@Setter
public class OrderRequestDTO {
    private Long userId;
    Map<Long,Integer> items; //idProduct - quantity
}
