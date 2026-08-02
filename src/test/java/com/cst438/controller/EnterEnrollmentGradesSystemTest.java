package com.cst438.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import java.time.Duration;
import java.util.List;

public class EnterEnrollmentGradesSystemTest {
    
    WebDriver driver;
    WebDriverWait wait;
    
    static final String URL = "http://localhost:5173";
    static final String INSTRUCTOR_EMAIL = "ted@csumb.edu";
    static final String INSTRUCTOR_PASSWORD = "ted2025";
    static final String STUDENT_EMAIL = "samb@csumb.edu";
    static final String STUDENT_PASSWORD = "sambpass";

    @BeforeEach
    public void setupDriver() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*");

        driver = new ChromeDriver(options);
        driver.manage().window().maximize();
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        driver.get(URL);
    }

    @AfterEach
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    // Test implementation for entering enrollment grades
    @Test
    public void enterEnrollmentGrades() {

        wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.id("email"))).sendKeys(INSTRUCTOR_EMAIL);
        wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.id("password"))).sendKeys(INSTRUCTOR_PASSWORD);
        wait.until(ExpectedConditions.elementToBeClickable(
            By.id("loginButton"))).click();

        wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.id("homeLink")));

        WebElement yearInput = wait.until(
            ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("input[placeholder='Year']")));
        yearInput.sendKeys("2025");

        Select semester = new Select(
            driver.findElement(By.tagName("select")));
        semester.selectByVisibleText("Fall");

        driver.findElement(
            By.xpath("//button[text()='Fetch Sections']")).click();

        WebElement sectionRow = wait.until(
            ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//tr[td[text()='cst599']]")));

        sectionRow.findElement(
            By.linkText("Enrollments")).click();
        wait.until(ExpectedConditions.urlContains("/enrollments"));

        List<WebElement> gradeInputs = wait.until(
            ExpectedConditions.visibilityOfAllElementsLocatedBy(
                By.cssSelector("input[type='text']")));

        // Enter grades for each student
        String [] grades = {"A", "B+", "C"};

        for (int i = 0; i < gradeInputs.size(); i++) {
            gradeInputs.get(i).clear();
            gradeInputs.get(i).sendKeys(grades[i]);
        }

        driver.findElement(
            By.xpath("//button[text()='Save Grades']")).click();
        wait.until(ExpectedConditions.textToBePresentInElementLocated(
            By.tagName("body"), "Grades saved"));

        driver.findElement(
            By.id("logoutLink")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.id("loginButton")));

        //Login as student and verify grade
        wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.id("email"))).sendKeys(STUDENT_EMAIL);
        wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.id("password"))).sendKeys(STUDENT_PASSWORD);
        wait.until(ExpectedConditions.elementToBeClickable(
            By.id("loginButton"))).click();


        wait.until(ExpectedConditions.elementToBeClickable(
            By.id("transcriptLink"))).click();

        WebElement transcriptRow = wait.until(
            ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//tr[td[text()='cst599']]")));

        WebElement gradeCell = transcriptRow.findElement(
            By.xpath("./td[7]"));

        assertEquals("B+", gradeCell.getText());
    }

}