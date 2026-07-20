package com.cst438.controller;

import com.cst438.domain.*;
import com.cst438.dto.EnrollmentDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
public class StudentController {

    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;

    public StudentController(
        EnrollmentRepository enrollmentRepository,
        UserRepository userRepository
    ) {
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
    }

    // retrieve schedule for student for a term
    @GetMapping("/enrollments")
    @PreAuthorize("hasAuthority('SCOPE_ROLE_STUDENT')")
    public List<EnrollmentDTO> getSchedule(
        @RequestParam("year") int year,
        @RequestParam("semester") String semester,
        Principal principal) {

        /* use the EnrollmentController findByYearAndSemsterOrderByCourseId method to retrieve the enrollments given the year, semester and id of the logged in student.
         */
        User student = userRepository.findByEmail(principal.getName());

        // verify email is valid
        if (student == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No student has this email.");
        }

        List<Enrollment> enrollments = enrollments = enrollmentRepository.findByYearAndSemesterOrderByCourseId(year, semester, student.getId());

        // Return a list of EnrollmentDTO.
        return enrollments.stream()
            .map(StudentController::toDTO)
            .collect(Collectors.toList());
    }

    // return transcript for student
        // added RequestParam to allow student to filter search
    @GetMapping("/transcripts")
    @PreAuthorize("hasAuthority('SCOPE_ROLE_STUDENT')")
    public List<EnrollmentDTO> getTranscript(
        @RequestParam(value = "year", required = false) Integer year,
        @RequestParam(value = "semester", required = false) String semester,
        Principal principal) {

        /* use the EnrollmentController findEnrollmentsByStudentIdOrderByTermId method to retrieve the enrollments given the id of the logged in student.
         */
        User student = userRepository.findByEmail(principal.getName());

        // verify email is valid
        if (student == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No student has this email.");
        }

        List<Enrollment> enrollments = enrollmentRepository.findEnrollmentsByStudentIdOrderByTermId(student.getId());

        // Return a list of EnrollmentDTO.
        return enrollments.stream()
            .filter(e -> year == null || e.getSection().getTerm().getYear() == year)
            .filter(e -> semester == null || e.getSection().getTerm().getSemester().equalsIgnoreCase(semester))
            .map(StudentController::toDTO)
            .collect(Collectors.toList());
    }

    // convert enrollment entity to DTO
    private static EnrollmentDTO toDTO(Enrollment e) {
        Section s = e.getSection();
        Course c = s.getCourse();
        Term t = s.getTerm();
        User student = e.getStudent();

        return new EnrollmentDTO(
            e.getEnrollmentId(),
            e.getGrade(),
            student.getId(),
            student.getName(),
            student.getEmail(),
            c.getCourseId(),
            c.getTitle(),
            s.getSectionId(),
            s.getSectionNo(),
            s.getBuilding(),
            s.getRoom(),
            s.getTimes(),
            c.getCredits(),
            t.getYear(),
            t.getSemester()
        );
    }

}