package com.example.inventory;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
public class SalesOrder {
    enum Status { COMPLETED, PARTIALLY_RETURNED, RETURNED, CANCELLED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
    String customer;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR) Status status = Status.COMPLETED;
    @ManyToOne(optional = false) @JoinColumn(name = "created_by") User createdBy;
    Instant createdAt = Instant.now();
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    List<SalesItem> items = new ArrayList<>();
}