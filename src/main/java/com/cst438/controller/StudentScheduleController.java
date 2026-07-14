package com.cst438.controller;

import com.cst438.domain.*;
import com.cst438.dto.EnrollmentDTO;
import com.cst438.dto.SectionDTO;
import com.cst438.service.GradebookServiceProxy;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@RestController
public class StudentScheduleController {

    private final EnrollmentRepository enrollmentRepository;
    private final SectionRepository sectionRepository;
    private final UserRepository userRepository;
    private final GradebookServiceProxy gradebook;

    public StudentScheduleController(
            EnrollmentRepository enrollmentRepository,
            SectionRepository sectionRepository,
            UserRepository userRepository,
            GradebookServiceProxy gradebook
    ) {
        this.enrollmentRepository = enrollmentRepository;
        this.sectionRepository = sectionRepository;
        this.userRepository = userRepository;
        this.gradebook = gradebook;
    }


    @PostMapping("/enrollments/sections/{sectionNo}")
    @PreAuthorize("hasAuthority('SCOPE_ROLE_STUDENT')")
    public EnrollmentDTO addCourse(
            @PathVariable int sectionNo,
            Principal principal ) throws Exception  {

        /* create and save an EnrollmentEntity relate enrollment to the student's User entity and to the Section entity check that student is not already enrolled in the section check that the current date is not before addDate, not after addDeadline  of the section's term.
		*/
        User student = userRepository.findByEmail(principal.getName());

        if (student == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No student has this email.");
        }

        Section section = sectionRepository.findById(sectionNo).orElse(null);

        if (section == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Section not found.");
        }

        // verify student not already enrolled
        Enrollment exists = enrollmentRepository.findEnrollmentBySectionNoAndStudentId(sectionNo, student.getId());

        if (exists != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Student already enrolled in this section");
        }

        // verify current date is within registration window
        Term term = section.getTerm();
        Date current = new Date(System.currentTimeMillis());

        if (current.before(term.getAddDate()) || current.after(term.getAddDeadline())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You are not within the window to register. Please check again within this time frame.");
        }

        Enrollment enrollment = new Enrollment();
        enrollment.setSection(section);
        enrollment.setStudent(student);
        enrollment.setGrade(null);
        enrollmentRepository.save(enrollment);

        EnrollmentDTO result = toDTO(enrollment);

        // inform gradebook svc to create record of this
        gradebook.sendMessage("addEnrollment", result);

		// Return an EnrollmentDTO with the id of the Enrollment and other fields.

		return result;
    }

    // student drops a course
    @DeleteMapping("/enrollments/{enrollmentId}")
    @PreAuthorize("hasAuthority('SCOPE_ROLE_STUDENT')")
    public void dropCourse(@PathVariable("enrollmentId") int enrollmentId, Principal principal) throws Exception {

        /* check that enrollment belongs to the logged in student and that today is not after the dropDeadLine for the term.
        */
        User student = userRepository.findByEmail(principal.getName());

        if (student == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No student has this email.");
        }

        Enrollment enrollment = enrollmentRepository.findById(enrollmentId).orElse(null);

        if (enrollment == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enrollment not found");
        }

        // verify logged in student has enrollment
        if (enrollment.getStudent().getId() != student.getId()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This enrollment does not belong to the logged in user.");
        }

        // check current date is before deadline to drop course
        Term term = enrollment.getSection().getTerm();
        Date current = new Date(System.currentTimeMillis());

        if (current.after(term.getDropDeadline())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The deadline to drop this term has passed.");
        }

        enrollmentRepository.deleteById(enrollmentId);

        // notify gradebook svc to remove from record
        gradebook.sendMessage("deleteEnrollment", enrollmentId);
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
