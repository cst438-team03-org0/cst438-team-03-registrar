package com.cst438.controller;

import com.cst438.domain.*;
import com.cst438.dto.EnrollmentDTO;
import com.cst438.dto.LoginDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.reactive.server.EntityExchangeResult;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.*;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

// getSchedule & getTranscript Testing
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class StudentControllerUnitTest {
    @Autowired
    private WebTestClient client;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private SectionRepository sectionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    Random random = new Random();

    @Test
    public void studentGetsSchedule() throws Exception {
        // creates a student user
        String email = "student" + random.nextInt(10000) + "@csumb.edu";
        String password = "test123";
        User student = new User();
        student.setName("test");
        student.setEmail(email);
        student.setType("STUDENT");
        student.setPassword(passwordEncoder.encode(password));
        userRepository.save(student);

        // enroll student
        List<Section> sections = sectionRepository.findByLikeCourseIdAndYearAndSemester("cst489", 2026, "Fall");
        assertFalse(sections.isEmpty(), "Expected at least one section for cst489, 2026 Fall");
        Section section = sections.get(0);
        Enrollment enrollment = new Enrollment();
        enrollment.setSection(section);
        enrollment.setStudent(student);
        enrollment.setGrade(null);
        enrollmentRepository.save(enrollment);

        // login as student --> get token
        EntityExchangeResult<LoginDTO> dto = client.get().uri("/login")
            .headers(headers -> headers.setBasicAuth(email, password))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus().isOk()
            .expectBody(LoginDTO.class).returnResult();

        String jwt = dto.getResponseBody().jwt();
        assertNotNull(jwt);

        // get stdent's schedule
        EntityExchangeResult<EnrollmentDTO[]> scheduleResponse = client.get()
            .uri("/enrollments?year=" + section.getTerm().getYear() + "&semester=" + section.getTerm().getSemester())
            .headers(headers -> headers.setBearerAuth(jwt))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus().isOk()
            .expectBody(EnrollmentDTO[].class).returnResult();

        List<EnrollmentDTO> schedule = List.of(scheduleResponse.getResponseBody());
        assertEquals(1, schedule.size(), "Expected enrollment in schedule");
        assertEquals(section.getCourse().getCourseId(),schedule.get(0).courseId());
        assertEquals(student.getId(), schedule.get(0).studentId());

        // request term with no enrollments
        EntityExchangeResult<EnrollmentDTO[]> emptyResponse = client.get()
            .uri("/enrollments?year=2099&semester=Spring")
            .headers(headers -> headers.setBearerAuth(jwt))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus().isOk()
            .expectBody(EnrollmentDTO[].class).returnResult();

        assertEquals(0, emptyResponse.getResponseBody().length, "Expected 0 enrollments for this term");
    }

    @Test
    public void studentGetsTranscript() throws Exception {
        // creates a student user
        String email = "student" + random.nextInt(10000) + "@csumb.edu";
        String password = "test123";
        User student = new User();
        student.setName("test");
        student.setEmail(email);
        student.setType("STUDENT");
        student.setPassword(passwordEncoder.encode(password));
        userRepository.save(student);

        // enroll student, but add grade for transcript checking
        List<Section> sections = sectionRepository.findByLikeCourseIdAndYearAndSemester("cst489", 2026, "Fall");
        assertFalse(sections.isEmpty(), "Expected at least one section for cst489, 2026 Fall");
        Section section = sections.get(0);
        Enrollment enrollment = new Enrollment();
        enrollment.setSection(section);
        enrollment.setStudent(student);
        enrollment.setGrade("A");
        enrollmentRepository.save(enrollment);

        // login as student --> get token
        EntityExchangeResult<LoginDTO> dto = client.get().uri("/login")
            .headers(headers -> headers.setBasicAuth(email, password))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus().isOk()
            .expectBody(LoginDTO.class).returnResult();

        String jwt = dto.getResponseBody().jwt();
        assertNotNull(jwt);

        // requesting transcript
        EntityExchangeResult<EnrollmentDTO[]> transcriptResponse = client.get()
            .uri("/transcripts")
            .headers(headers -> headers.setBearerAuth(jwt))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus().isOk()
            .expectBody(EnrollmentDTO[].class).returnResult();

        List<EnrollmentDTO> transcript = List.of(transcriptResponse.getResponseBody());
        assertEquals(1, transcript.size(), "Expected exactly one completed course");
        assertEquals(section.getCourse().getCourseId(), transcript.get(0).courseId());
        assertEquals("A", transcript.get(0).grade(), "Grade on transcript is incorrect");
    }
}
