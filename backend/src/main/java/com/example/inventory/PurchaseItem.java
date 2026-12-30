package com.example.inventory;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class PurchaseItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "order_id") PurchaseOrder order;
    @ManyToOne(optional = false) Product product;
    int quantity;
    int received;
    @Column(precision = 12, scale = 2) BigDecimal unitCost;
}