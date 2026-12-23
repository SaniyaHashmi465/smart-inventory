package com.example.inventory;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Supplier {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    String name;
    String email;
}