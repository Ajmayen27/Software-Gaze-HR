package com.ajmayen.softwaregazehr.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.TableGenerator;
import lombok.*;

@Entity
@Table(name = "salary_groups")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryGroup extends BaseEntity{

    @Column(nullable = false, unique = true)
    private String name;

    private String description;

    // Basic salary percentage of CTC
    @Column(name = "basic_salary_percentage")
    @Builder.Default
    private Double basicSalaryPercentage = 50.0;
}
