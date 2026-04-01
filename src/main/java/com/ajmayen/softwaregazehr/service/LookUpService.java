package com.ajmayen.softwaregazehr.service;


import com.ajmayen.softwaregazehr.customException.DuplicateResourceException;
import com.ajmayen.softwaregazehr.customException.ResourceNotFoundException;
import com.ajmayen.softwaregazehr.dto.LookupRequest;
import com.ajmayen.softwaregazehr.model.*;
import com.ajmayen.softwaregazehr.repository.*;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class LookUpService {

    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final ShiftRepository shiftRepository;
    private final LocationRepository locationRepository;
    private final SalaryGroupRepository salaryGroupRepository;

    // ── Department ────────────────────────────────────────────────────────────

    public List<Department> getAllDepartments() {
        return departmentRepository.findAll();
    }

    @Transactional
    public Department createDepartment(LookupRequest.DepartmentRequest req) {
        if (departmentRepository.existsByNameIgnoreCase(req.getName())) {
            throw new DuplicateResourceException("Department already exists: " + req.getName());
        }
        return departmentRepository.save(Department.builder()
                .name(req.getName())
                .description(req.getDescription())
                .build());
    }

    @Transactional
    public Department updateDepartment(Long id, LookupRequest.DepartmentRequest req) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department", id));
        dept.setName(req.getName());
        dept.setDescription(req.getDescription());
        return departmentRepository.save(dept);
    }

    @Transactional
    public void deleteDepartment(Long id) {
        if (!departmentRepository.existsById(id))
            throw new ResourceNotFoundException("Department", id);
        departmentRepository.deleteById(id);
    }

    // ── Designation ───────────────────────────────────────────────────────────

    public List<Designation> getAllDesignations(Long departmentId) {
        return departmentId != null
                ? designationRepository.findByDepartmentId(departmentId)
                : designationRepository.findAll();
    }

    @Transactional
    public Designation createDesignation(LookupRequest.DesignationRequest req) {
        Designation designation = Designation.builder()
                .name(req.getName())
                .description(req.getDescription())
                .build();
        if (req.getDepartmentId() != null) {
            designation.setDepartment(departmentRepository.findById(req.getDepartmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department", req.getDepartmentId())));
        }
        return designationRepository.save(designation);
    }

    @Transactional
    public Designation updateDesignation(Long id, LookupRequest.DesignationRequest req) {
        Designation d = designationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Designation", id));
        d.setName(req.getName());
        d.setDescription(req.getDescription());
        if (req.getDepartmentId() != null) {
            d.setDepartment(departmentRepository.findById(req.getDepartmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department", req.getDepartmentId())));
        }
        return designationRepository.save(d);
    }

    @Transactional
    public void deleteDesignation(Long id) {
        if (!designationRepository.existsById(id))
            throw new ResourceNotFoundException("Designation", id);
        designationRepository.deleteById(id);
    }

    // ── Shift ─────────────────────────────────────────────────────────────────

    public List<Shift> getAllShifts() {
        return shiftRepository.findAll();
    }

    @Transactional
    public Shift createShift(LookupRequest.ShiftRequest req) {
        if (shiftRepository.existsByNameIgnoreCase(req.getName())) {
            throw new DuplicateResourceException("Shift already exists: " + req.getName());
        }
        return shiftRepository.save(Shift.builder()
                .name(req.getName())
                .startTime(req.getStartTime())
                .endTime(req.getEndTime())
                .description(req.getDescription())
                .build());
    }

    @Transactional
    public Shift updateShift(Long id, LookupRequest.ShiftRequest req) {
        Shift shift = shiftRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Shift", id));
        shift.setName(req.getName());
        shift.setStartTime(req.getStartTime());
        shift.setEndTime(req.getEndTime());
        shift.setDescription(req.getDescription());
        return shiftRepository.save(shift);
    }

    @Transactional
    public void deleteShift(Long id) {
        if (!shiftRepository.existsById(id))
            throw new ResourceNotFoundException("Shift", id);
        shiftRepository.deleteById(id);
    }

    // ── Location ──────────────────────────────────────────────────────────────

    public List<Location> getAllLocations() {
        return locationRepository.findAll();
    }

    @Transactional
    public Location createLocation(LookupRequest.LocationRequest req) {
        if (locationRepository.existsByNameIgnoreCase(req.getName())) {
            throw new DuplicateResourceException("Location already exists: " + req.getName());
        }
        return locationRepository.save(Location.builder()
                .name(req.getName())
                .address(req.getAddress())
                .city(req.getCity())
                .country(req.getCountry())
                .build());
    }

    @Transactional
    public Location updateLocation(Long id, LookupRequest.LocationRequest req) {
        Location loc = locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Location", id));
        loc.setName(req.getName());
        loc.setAddress(req.getAddress());
        loc.setCity(req.getCity());
        loc.setCountry(req.getCountry());
        return locationRepository.save(loc);
    }

    @Transactional
    public void deleteLocation(Long id) {
        if (!locationRepository.existsById(id))
            throw new ResourceNotFoundException("Location", id);
        locationRepository.deleteById(id);
    }

    // ── Salary Group ──────────────────────────────────────────────────────────

    public List<SalaryGroup> getAllSalaryGroups() {
        return salaryGroupRepository.findAll();
    }

    @Transactional
    public SalaryGroup createSalaryGroup(LookupRequest.SalaryGroupRequest req) {
        if (salaryGroupRepository.existsByNameIgnoreCase(req.getName())) {
            throw new DuplicateResourceException("Salary group already exists: " + req.getName());
        }
        return salaryGroupRepository.save(SalaryGroup.builder()
                .name(req.getName())
                .description(req.getDescription())
                .basicSalaryPercentage(req.getBasicSalaryPercentage())
                .build());
    }

    @Transactional
    public SalaryGroup updateSalaryGroup(Long id, LookupRequest.SalaryGroupRequest req) {
        SalaryGroup sg = salaryGroupRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SalaryGroup", id));
        sg.setName(req.getName());
        sg.setDescription(req.getDescription());
        sg.setBasicSalaryPercentage(req.getBasicSalaryPercentage());
        return salaryGroupRepository.save(sg);
    }

    @Transactional
    public void deleteSalaryGroup(Long id) {
        if (!salaryGroupRepository.existsById(id))
            throw new ResourceNotFoundException("SalaryGroup", id);
        salaryGroupRepository.deleteById(id);
    }
}
