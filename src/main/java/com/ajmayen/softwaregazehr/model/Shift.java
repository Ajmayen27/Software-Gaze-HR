package com.ajmayen.softwaregazehr.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalTime;
import java.util.List;

@Entity
@Table(name = "shifts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Shift extends BaseEntity {

    @Column(nullable = false)
    private String name;

    private LocalTime startTime;
    private LocalTime endTime;

    private String description;

    @OneToMany(mappedBy = "shift", fetch = FetchType.LAZY)
    private List<Employee> employees;

}
