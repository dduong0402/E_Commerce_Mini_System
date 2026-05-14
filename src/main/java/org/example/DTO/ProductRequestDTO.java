package org.example.DTO;

import lombok.Getter;
import lombok.Setter;

@Getter@Setter
public class ProductRequestDTO {
    private String name;
    private double price;
    private int stock;
}
