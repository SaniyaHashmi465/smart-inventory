package com.example.inventory;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
public class Batch {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) Product product;
    String batchNumber;
    LocalDate expiryDate;
    int quantity;
    @Version int version;
}