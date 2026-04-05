package com.ajmayen.softwaregazehr.model;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;


import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "departments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Department extends BaseEntity {


    @Column(nullable = false, unique = true)
    private String name;

    private String description;

    @JsonIgnore
    @OneToMany(mappedBy = "department", fetch = FetchType.LAZY)
    private List<Employee> employees;
}
