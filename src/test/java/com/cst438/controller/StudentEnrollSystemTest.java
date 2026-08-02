package com.cst438.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Wait;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class StudentEnrollSystemTest {

    // update this path to match your local chromedriver install
    static final String CHROME_DRIVER_FILE_LOCATION = "C:/chromedriver-win64/chromedriver-win64/chromedriver.exe";

    static final String URL = "http://localhost:5173";

    static final int DELAY = 2000;

    static final String STUDENT_EMAIL = "sama@csumb.edu";
    static final String STUDENT_PASSWORD = "samapass";

    static final String INSTRUCTOR_EMAIL = "ted@csumb.edu";
    static final String INSTRUCTOR_PASSWORD = "ted2025";

    static final String COURSE_ID = "cst599";
    static final String YEAR = "2025";
    static final String SEMESTER = "Fall";

    WebDriver driver;
    Wait<WebDriver> wait;

    @BeforeEach
    public void setUpDriver() {
        // set properties required by Chrome Driver
        System.setProperty("webdriver.chrome.driver", CHROME_DRIVER_FILE_LOCATION);
        ChromeOptions ops = new ChromeOptions();
        ops.addArguments("--remote-allow-origins=*");

        // start driver
        driver = new ChromeDriver(ops);
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(2));

        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        driver.manage().window().maximize();
        driver.get(URL);
    }

    @AfterEach
    public void quit() {
        driver.quit();
    }

    @Test
    public void studentDropsAndReEnrollsInSection() throws InterruptedException {

        login(STUDENT_EMAIL, STUDENT_PASSWORD);

        // student goes to schedule and then drops a course
        driver.findElement(By.id("scheduleLink")).click();
        selectTerm(YEAR, SEMESTER);

        WebElement scheduleRow = findRowContaining(COURSE_ID);
        assertNotNull(scheduleRow, "Expected " + COURSE_ID + " to appear on sama's schedule before dropping");

        WebElement dropButton = scheduleRow.findElement(By.xpath(".//button[text()='Drop']"));
        dropButton.click();
        confirmYes();
        Thread.sleep(DELAY);

        assertNull(findRowContainingOrNull(COURSE_ID), COURSE_ID + " should no longer be on sama's schedule");

        // student re-enrolls in the course
        driver.findElement(By.id("addCourseLink")).click();

        WebElement openSectionRow = findRowContaining(COURSE_ID);
        WebElement addButton = openSectionRow.findElement(By.xpath(".//button[text()='Add']"));
        addButton.click();
        confirmYes();
        Thread.sleep(DELAY);

        // verify cst599 has no grade yet on transcript
        driver.findElement(By.id("transcriptLink")).click();

        WebElement transcriptRow = findRowContaining(COURSE_ID);
        List<WebElement> cells = transcriptRow.findElements(By.tagName("td"));
        String grade = cells.get(cells.size() - 1).getText().trim();
        assertEquals("", grade, "Expected " + COURSE_ID + " on transcript to have no grade after re-enrolling");

        driver.findElement(By.id("logoutLink")).click();
        Thread.sleep(DELAY);

        // instructor checks roster
        login(INSTRUCTOR_EMAIL, INSTRUCTOR_PASSWORD);

        driver.findElement(By.cssSelector("input[placeholder='Year']")).sendKeys(YEAR);
        driver.findElement(By.tagName("select"))
            .findElement(By.xpath("//option[text()='" + SEMESTER + "']")).click();
        driver.findElement(By.xpath("//button[text()='Fetch Sections']")).click();
        Thread.sleep(DELAY);

        WebElement sectionRow = findRowContaining(COURSE_ID);
        sectionRow.findElement(By.linkText("Enrollments")).click();
        Thread.sleep(DELAY);

        List<WebElement> rosterRows = driver.findElements(By.xpath("//tbody/tr"));
        long samaCount = rosterRows.stream()
            .filter(row -> row.getText().toLowerCase().contains("sama"))
            .count();

        assertEquals(1, samaCount, "Expected sama to appear exactly once in the cst599 roster");

        driver.findElement(By.id("logoutLink")).click();
    }

    // helper functions below
    private void login(String email, String password) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("email")));
        WebElement emailField = driver.findElement(By.id("email"));
        WebElement passwordField = driver.findElement(By.id("password"));
        emailField.clear();
        emailField.sendKeys(email);
        passwordField.clear();
        passwordField.sendKeys(password);
        driver.findElement(By.id("loginButton")).click();
    }

    private void selectTerm(String year, String semester) {
        WebElement yearField = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("year")));
        WebElement semesterField = driver.findElement(By.id("semester"));
        yearField.clear();
        yearField.sendKeys(year);
        semesterField.clear();
        semesterField.sendKeys(semester);
        driver.findElement(By.id("selectTermButton")).click();
    }

    private void confirmYes() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.xpath("//div[@class='react-confirm-alert-button-group']/button[@label='Yes']")));
        driver.findElement(
            By.xpath("//div[@class='react-confirm-alert-button-group']/button[@label='Yes']")).click();
    }

    private WebElement findRowContaining(String text) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.xpath("//table")));
        return driver.findElement(By.xpath("//tr[td[contains(text(),'" + text + "')]]"));
    }

    private WebElement findRowContainingOrNull(String text) {
        List<WebElement> rows = driver.findElements(By.xpath("//tr[td[contains(text(),'" + text + "')]]"));
        return rows.isEmpty() ? null : rows.get(0);
    }
}