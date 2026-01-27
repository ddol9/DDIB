package com.a406.ddib.ticketing.domain.performance.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "performance_option")
public class PerformanceOption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "option_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performance_id")
    private Performance performance;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_option_id")
    private PerformanceOption parent;

    @Column(nullable = false)
    private String type;

    @Column(name = "performace_value", nullable = false)
    private String value;

    @Column(name = "display_order")
    private int displayOrder;

    private String status;

    @Builder
    public PerformanceOption(Performance performance, PerformanceOption parent, String type, String value, int displayOrder, String status) {
        this.performance = performance;
        this.parent = parent;
        this.type = type;
        this.value = value;
        this.displayOrder = displayOrder;
        this.status = status;
    }
}
