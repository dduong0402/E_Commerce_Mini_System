package org.example;

import org.example.DTO.*;
import org.example.Entity.OrderStatus;
import org.example.Service.OrderService;
import org.example.Service.ProductService;

import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

public class App 
{
    public static Scanner sc = new Scanner(System.in);

    public static void main( String[] args )
    {
//        ProductService productService = new ProductService();

        /*productService.getProductWithPage(2,4).forEach(product ->
                System.out.println("Id: "+product.getId()+" - Name: "+product.getName()+" - Price: "+product.getPrice()+" - Stock: "+product.getStock()));*/

        /*ProductRequestDTO dto = new ProductRequestDTO();
        System.out.print("Enter Name:");String name = sc.nextLine();dto.setName(name);
        System.out.print("Enter Price:");double price = sc.nextDouble();sc.nextLine();dto.setPrice(price);
        System.out.print("Enter Stock:");int stock = sc.nextInt();sc.nextLine();dto.setStock(stock);

        productService.createProduct(dto);*/

        OrderService orderService = new OrderService();

        OrderRequestDTO order1 = new OrderRequestDTO();
        order1.setUserId(2L);
        order1.setItems(Map.of(1L,5));

        OrderRequestDTO order2 = new OrderRequestDTO();
        order2.setUserId(2L);
        Map<Long,Integer> items = new HashMap<>();
        items.put(7L,15);
        items.put(1L,7);
        order2.setItems(items);

        orderService.createOrder(order1);
        orderService.createOrder(order2);

//        orderService.updateStatus(1L, OrderStatus.CANCELLED);

        /*orderService.getOrderWithTotal(2L).forEach(orderSummaryDTO ->
                System.out.println("OrderId: "+orderSummaryDTO.getOrderId()+" - Total:"+orderSummaryDTO.getTotal()));
        */
    }
}
