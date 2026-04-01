package com.ajmayen.softwaregazehr.model;

import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Entity
@Table(name = "locations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Location extends BaseEntity{

    @Column(nullable = false)
    private String name;

    private String address;
    private String city;
    private String country;

    @OneToMany(mappedBy = "location", fetch = FetchType.LAZY)
    private List<Employee> employees;
}
