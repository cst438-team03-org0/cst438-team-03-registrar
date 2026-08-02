package com.cst438.systemtest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Login as ted, navigate to sections for 2025/Fall
 * Open Assignments for CST599, add a new assignment save, close
 * Verify the new assignment shows in the table
 * Logout
 * Login as samb, navigate to view assignments for 2025/Fall
 * Verify the new assignment appears with a blank score.
 *
 * @author Ariya Briscoe
 * @since 7/30/2026
 */

public class StudentViewAssignmentsSystemTest {
  WebDriver driver;
  WebDriverWait wait;
  Random random = new Random();
  static final String URL = "http://localhost:5173";
  static final String INSTRUCTOR_EMAIL = "ted@csumb.edu";
  static final String INSTRUCTOR_PASSWORD = "ted2025";
  static final String STUDENT_EMAIL = "samb@csumb.edu";
  static final String STUDENT_PASSWORD = "sambpass";

  @BeforeEach
  public void setUpDriver() throws Exception {
    ChromeOptions ops = new ChromeOptions();
    ops.addArguments("--remote-allow-origins=*");
    driver = new ChromeDriver(ops);
    driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(2));
    wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    driver.get(URL);
  }

  @AfterEach
  public void tearDown() {
    driver.quit();
  }

  // login, then wait
  private void login(String email, String password, String waitForId) {
    driver.findElement(By.id("email")).sendKeys(email);
    driver.findElement(By.id("password")).sendKeys(password);
    driver.findElement(By.id("loginButton")).click();
    wait.until(ExpectedConditions.visibilityOfElementLocated(By.id(waitForId)));
  }

  @Test
  public void studentViewAssignments() throws Exception {
    // login as ted
    login(INSTRUCTOR_EMAIL, INSTRUCTOR_PASSWORD, "homeLink");

    // enter year and semester (no ids on this page, use placeholder/tag/text)
    driver.findElement(By.cssSelector("input[placeholder='Year']")).sendKeys("2025");
    new Select(driver.findElement(By.tagName("select"))).selectByVisibleText("Fall");
    driver.findElement(By.xpath("//button[text()='Fetch Sections']")).click();

    // click on Assignments link
    wait.until(ExpectedConditions.visibilityOfElementLocated(By.linkText("Assignments")));
    driver.findElement(By.linkText("Assignments")).click();
    wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("addAssignmentButton")));

    // click on add assignment button
    driver.findElement(By.id("addAssignmentButton")).click();
    wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("titleInput")));

    // new title
    String newTitle = "assignment" + random.nextInt(1000);
    driver.findElement(By.id("titleInput")).sendKeys(newTitle);
    driver.findElement(By.id("dueDateInput")).sendKeys("10/03/2025");

    // click save
    driver.findElement(By.id("saveButton")).click();

    // wait for the new assignment to actually appear in the table
    WebElement newAssignmentCell = wait.until(ExpectedConditions.visibilityOfElementLocated(
        By.xpath("//td[text()='" + newTitle + "']")));
    assertTrue(newAssignmentCell.isDisplayed(), "expected new assignment to appear in the table");

    // logout ted
    driver.findElement(By.id("logoutLink")).click();
    wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("email")));

    // login as samb (StudentLayout has no homeLink id, but viewAssignmentsLink already exists)
    login(STUDENT_EMAIL, STUDENT_PASSWORD, "viewAssignmentsLink");

    // navigate to the assignments page (this click was missing before)
    driver.findElement(By.id("viewAssignmentsLink")).click();

    // enter year and semester (this page DOES use SelectTerm, so these ids are real)
    driver.findElement(By.id("year")).sendKeys("2025");
    driver.findElement(By.id("semester")).sendKeys("Fall");
    driver.findElement(By.id("selectTermButton")).click();

    // wait for and get the row containing the new assignment
    WebElement row = wait.until(ExpectedConditions.visibilityOfElementLocated(
        By.xpath("//tr[td[text()='" + newTitle + "']]")));

    // from that row, get the score cell (4th column)
    WebElement scoreCell = row.findElement(By.xpath("./td[4]"));
    assertTrue(scoreCell.getText().isEmpty(), "expected score to be blank for the new assignment");
  }
}
