package com.rxbridge.dispensing.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "labels")
@Getter
@Setter
@NoArgsConstructor
public class Label {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "dispensing_order_id", nullable = false)
    private UUID dispensingOrderId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "label_data", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> labelData;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt = Instant.now();

    @Column(name = "printed_at")
    private Instant printedAt;
}
