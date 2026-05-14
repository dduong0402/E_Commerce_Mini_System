package org.example.Entity;

public enum OrderStatus {
    PENDING, //Vừa đặt hàng, chờ xử lý
    SHIPPED, //Đang giao hàng
    COMPLETED, //Giao hàng thành công
    CANCELLED; //Đã hủy
}
