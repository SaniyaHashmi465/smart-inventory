package com.example.inventory;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;

@Entity
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    String sku;
    String name;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) Category category;
    @ManyToOne(fetch = FetchType.LAZY) Supplier supplier;
    @Column(precision = 12, scale = 2) BigDecimal price;
    int reorderLevel;
    @Version int version;
}