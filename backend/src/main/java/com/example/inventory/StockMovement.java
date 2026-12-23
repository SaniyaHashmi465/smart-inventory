package com.example.inventory;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class StockMovement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) Batch batch;
    String type;
    int quantityChange;
    String reason;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by") User createdBy;
    Instant createdAt;
}