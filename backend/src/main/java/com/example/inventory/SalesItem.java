package com.example.inventory;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class SalesItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "order_id") SalesOrder order;
    @ManyToOne(optional = false) Batch batch;
    int quantity;
    int returnedQty;
    @Column(precision = 12, scale = 2) BigDecimal unitPrice;
}