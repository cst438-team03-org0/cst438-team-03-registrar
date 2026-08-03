// Author: Flavio Cervantes
// Date: 08-03-2026
// Purpose : This test simulates the instructor's workflow of adding an assignment, grading students, and verifying the grades.
// it uses Selenium WebDriver to interact with the web application and validate the expected behavior.
// As long as back end is running and the frontend is running, this test should pass assuming the data in the database is correct and the application is functioning as expected.

package com.cst438.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

public class InstructorAssignmentFlowTest {

    private WebDriver driver;
    private WebDriverWait wait;


    private final String FRONTEND_URL = "http://localhost:5173";
    private final String INSTRUCTOR_EMAIL = "ted@csumb.edu";
    private final String INSTRUCTOR_PASSWORD = "ted2025";


    @BeforeEach
    public void setUp() {
        // --- 2. SELENIUM SETUP ---
        System.setProperty("webdriver.chrome.driver", "C:\\tmp\\chromedriver-win64\\chromedriver.exe");
        ChromeOptions options = new ChromeOptions();
         options.addArguments("--headless");
        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    @AfterEach
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }


    @Test
    public void testInstructorAssignmentFlow() throws Exception {
        String randomTitle = "Test Assignment " + UUID.randomUUID().toString().substring(0, 8);
        String dueDate = "10/15/2025"; // Matches Fall 2025 term window

        //  Log in as instructor
        driver.get(FRONTEND_URL);

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("email"))).sendKeys(INSTRUCTOR_EMAIL);
        driver.findElement(By.id("password")).sendKeys(INSTRUCTOR_PASSWORD);
        driver.findElement(By.id("loginButton")).click();

        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.tagName("h2"), "Instructor Sections"));

        // Query 2025 Fall
        WebElement yearInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("yearInput")));
        yearInput.clear();
        yearInput.sendKeys("2025"); 

        Select semesterSelect = new Select(driver.findElement(By.id("semesterSelect")));
        semesterSelect.selectByVisibleText("Fall");

        driver.findElement(By.id("fetchSectionsButton")).click();

        // Find row for CST599 and click Assignments  
        wait.until(ExpectedConditions.numberOfElementsToBeMoreThan(By.tagName("tr"), 1));
        WebElement cst599Row = findRowByCellText("cst599");
        assertTrue(cst599Row != null, "CST599 row should be present");

        WebElement assignmentsLink = cst599Row.findElement(By.linkText("Assignments"));
        assignmentsLink.click();

        // Add a new assignment
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("addAssignmentButton"))).click();

        WebElement titleInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("titleInput")));
        titleInput.clear();
        titleInput.sendKeys(randomTitle);

        WebElement dueDateInput = driver.findElement(By.id("dueDateInput"));
        dueDateInput.clear();
        dueDateInput.sendKeys(dueDate);

        driver.findElement(By.id("saveButton")).click();

        // Wait until modal disappears
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.id("addAssignmentDialog")));

        //  Verify the assignment is added to the table
        wait.until(ExpectedConditions.textToBePresentInElementLocated(By.tagName("tbody"), randomTitle));
        WebElement assignmentRow = findRowByCellText(randomTitle);
        assertTrue(assignmentRow != null, "New assignment row wasn't found after the save!");

        // Open grading dialog
        WebElement gradeButton = assignmentRow.findElement(By.xpath(".//button[contains(text(),'Grade')]"));
        gradeButton.click();

        // --- PAUSE ---
        try { Thread.sleep(5000); } catch (InterruptedException e) { e.printStackTrace(); }
        // -------------------

   
        // Enter scores 60, 88, 98 for the 3 enrolled students
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("scoreInput-0")));
        setScoreInput("0", "60");
        setScoreInput("1", "88");
        setScoreInput("2", "98");

        driver.findElement(By.id("saveGradesButton")).click();
        // Wait for save to complete before closing
        wait.until(ExpectedConditions.elementToBeClickable(By.id("saveGradesButton")));
        driver.findElement(By.id("closeGradesButton")).click();

        // Wait until grading dialog closes
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.id("gradeDialog")));

        // Re-open grading dialog and verify scores
        assignmentRow = findRowByCellText(randomTitle);
        gradeButton = assignmentRow.findElement(By.xpath(".//button[contains(text(),'Grade')]"));
        gradeButton.click();

  
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("scoreInput-0")));

        assertEquals("60", getScoreInputValue("0"), "Score for student 0 should be 60");
        assertEquals("88", getScoreInputValue("1"), "Score for student 1 should be 88");
        assertEquals("98", getScoreInputValue("2"), "Score for student 2 should be 98");

        // Lastly close dialog
        driver.findElement(By.id("closeGradesButton")).click();
    }

    private WebElement findRowByCellText(String text) {
        List<WebElement> rows = driver.findElements(By.tagName("tr"));
        for (WebElement row : rows) {
            if (row.getText().toLowerCase().contains(text.toLowerCase())) {
                return row;
            }
        }
        return null;
    }

    private void setScoreInput(String cellId, String value) {
        WebElement scoreInput = driver.findElement(By.id("scoreInput-" + cellId));
        scoreInput.click();
        scoreInput.sendKeys(Keys.chord(Keys.CONTROL, "a"));
        scoreInput.sendKeys(value);
    }

    private String getScoreInputValue(String cellId) {
        WebElement scoreInput = driver.findElement(By.id("scoreInput-" + cellId));
        return scoreInput.getAttribute("value");
    }
}