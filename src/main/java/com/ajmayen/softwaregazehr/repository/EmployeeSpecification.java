package com.ajmayen.softwaregazehr.repository;

import com.ajmayen.softwaregazehr.model.Employee;
import com.ajmayen.softwaregazehr.model.EmployeeStatus;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class EmployeeSpecification implements  Specification<Employee> {

    private final EmployeeStatus status;
    private final Long locationId;
    private final Long departmentId;
    private final Long designationId;
    private final Long shiftId;
    private final String search;

    private EmployeeSpecification(EmployeeStatus status, Long locationId, Long departmentId,
                                  Long designationId, Long shiftId, String search) {
        this.status       = status;
        this.locationId   = locationId;
        this.departmentId = departmentId;
        this.designationId = designationId;
        this.shiftId      = shiftId;
        this.search       = search;
    }

    public static Specification<Employee> withFilters(EmployeeStatus status, Long locationId,
                                                      Long departmentId, Long designationId,
                                                      Long shiftId, String search) {
        return new EmployeeSpecification(status, locationId, departmentId,
                designationId, shiftId, search);
    }

    @Override
    public jakarta.persistence.criteria.Predicate toPredicate(
            Root<Employee> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb) {

        List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();

        if (status != null) {
            predicates.add(cb.equal(root.get("status"), status));
        }

        if (locationId != null) {
            predicates.add(cb.equal(root.get("location").get("id"), locationId));
        }

        if (departmentId != null) {
            predicates.add(cb.equal(root.get("department").get("id"), departmentId));
        }

        if (designationId != null) {
            predicates.add(cb.equal(root.get("designation").get("id"), designationId));
        }

        if (shiftId != null) {
            predicates.add(cb.equal(root.get("shift").get("id"), shiftId));
        }

        if (search != null && !search.isBlank()) {
            String likePattern = "%" + search.toLowerCase() + "%";
            predicates.add(cb.or(
                    cb.like(cb.lower(root.get("name")),         likePattern),
                    cb.like(cb.lower(root.get("workingEmail")), likePattern),
                    cb.like(cb.lower(root.get("workingPhone")), likePattern),
                    cb.like(cb.lower(root.get("employeeId")),   likePattern)
            ));
        }

        return cb.and(
                predicates.toArray(new jakarta.persistence.criteria.Predicate[0])
        );
    }
}
