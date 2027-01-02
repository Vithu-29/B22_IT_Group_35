package runners;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import org.junit.runner.RunWith;

@RunWith(Cucumber.class)
@CucumberOptions(
        features = "src/test/resources/features",
        glue = "stepdefinitions",
        tags = "@registration and not @manual-inactive-user",
        plugin = {"pretty", "html:target/cucumber-registration-report.html","io.qameta.allure.cucumber7jvm.AllureCucumber7Jvm"}
)
public class RegistrationTestRunner {
}