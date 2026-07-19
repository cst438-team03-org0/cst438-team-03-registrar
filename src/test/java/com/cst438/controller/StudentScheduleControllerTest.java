package com.cst438.controller;

import com.cst438.domain.*;
import com.cst438.dto.*;
import com.cst438.service.GradebookServiceProxy;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.EntityExchangeResult;
import org.springframework.test.web.reactive.server.WebTestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.Random;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class StudentScheduleControllerTest {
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

    // default behavior for a Mock bean
    // return 0 or null for a method that returns a value
    // for method that returns void, the mock method records the call but does nothing
    @MockitoBean
    GradebookServiceProxy gradebookService;
    Random random = new Random();

    @Test
    public void studentAddDropCourse() throws Exception {
        // creates a student user
        String email = "student" + random.nextInt(10000) + "@csumb.edu";
        String password = "test123";
        User student = new User();
        student.setName("test");
        student.setEmail(email);
        student.setType("STUDENT");
        student.setPassword(passwordEncoder.encode(password));
        userRepository.save(student);

        // login as student --> get token
        EntityExchangeResult<LoginDTO> dto = client.get().uri("/login")
            .headers(headers -> headers.setBasicAuth(email, password))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus().isOk()
            .expectBody(LoginDTO.class).returnResult();

        String jwt = dto.getResponseBody().jwt();
        assertNotNull(jwt);

        // use section1 from database
        int section = 1;

        // add course
        EntityExchangeResult<EnrollmentDTO> addResponse = client.post()
            .uri("/enrollments/sections/" + section)
            .headers(headers -> headers.setBearerAuth(jwt))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus().isOk()
            .expectBody(EnrollmentDTO.class).returnResult();

        EnrollmentDTO enrollmentDTO = addResponse.getResponseBody();
        assertTrue(enrollmentDTO.enrollmentId() > 0, "Enrollment Id should be assigned by the database");
        assertEquals(student.getId(), enrollmentDTO.studentId());

        // verify message from registrar -> gradebook called
        verify(gradebookService, times(1)).sendMessage(eq("addEnrollment"), any());

        // verify new enrollment added to db
        Enrollment enrollment = enrollmentRepository.findById(enrollmentDTO.enrollmentId()).orElse(null);
        assertNotNull(enrollment, "enrollment not in database");

        // verify adding same section fails
        client.post().uri("/enrollments/sections/" + section)
            .headers(headers ->headers.setBearerAuth(jwt))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus().isBadRequest()
            .expectBody()

            // check validation message
            .jsonPath("$.errors[?(@=='Student already enrolled in this section')]").exists();

        // drop a course
        client.delete().uri("/enrollments/" + enrollmentDTO.enrollmentId())
            .headers(headers -> headers.setBearerAuth(jwt))
            .exchange()
            .expectStatus().isOk();

        // check the course dropped in db
        enrollment = enrollmentRepository.findById(enrollmentDTO.enrollmentId()).orElse(null);
        assertNull(enrollment, "Enrollment still exists in database");

        // check message was called
        verify(gradebookService, times(1)).sendMessage(eq("deleteEnrollment"), any());
    }

    // ensure student can only drop their own courses
    @Test
    public void studentOnlyDropsTheirCourse() throws Exception {
        String emailA = "studentA" + random.nextInt(10000) + "@csumb.edu";
        String emailB = "studentB" + random.nextInt(10000) + "@csumb.edu";
        String password = "test123";

        // create studen A
        User studentA = new User();
        studentA.setName("Student A");
        studentA.setEmail(emailA);
        studentA.setType("STUDENT");
        studentA.setPassword(passwordEncoder.encode(password));
        userRepository.save(studentA);

        // create student B
        User studentB = new User();
        studentB.setName("Student B");
        studentB.setEmail(emailB);
        studentB.setType("STUDENT");
        studentB.setPassword(passwordEncoder.encode(password));
        userRepository.save(studentB);

        // login as student A --> get token
        EntityExchangeResult<LoginDTO> loginA = client.get().uri("/login")
            .headers(headers -> headers.setBasicAuth(emailA, password))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus().isOk()
            .expectBody(LoginDTO.class).returnResult();

        String jwtA = loginA.getResponseBody().jwt();
        assertNotNull(jwtA);

        // enrolls in section 1
        EntityExchangeResult<EnrollmentDTO> addResponse = client.post()
            .uri("/enrollments/sections/1")
            .headers(headers -> headers.setBearerAuth(jwtA))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus().isOk()
            .expectBody(EnrollmentDTO.class).returnResult();

        int enrollmentId = addResponse.getResponseBody().enrollmentId();

        // student B logging in
        EntityExchangeResult<LoginDTO> loginB = client.get().uri("/login")
            .headers(headers -> headers.setBasicAuth(emailB, password))
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus().isOk()
            .expectBody(LoginDTO.class).returnResult();

        String jwtB = loginB.getResponseBody().jwt();
        assertNotNull(jwtB);

        // student B attempts to drop course for student A
        client.delete().uri("/enrollments/" + enrollmentId)
            .headers(headers -> headers.setBearerAuth(jwtB))
            .exchange()
            .expectStatus().isBadRequest()
            .expectBody()
            .jsonPath("$.errors[?(@=='This enrollment does not belong to the logged in user.')]").exists();

        // confirm enrollment still shows for student A
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId).orElse(null);
        assertNotNull(enrollment, "Enrollment should not have been deleted as the wrong user");
    }

}
