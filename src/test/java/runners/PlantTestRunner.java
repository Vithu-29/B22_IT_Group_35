package runners;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import org.junit.runner.RunWith;

@RunWith(Cucumber.class)
@CucumberOptions(
        features = "src/test/resources/features",
        glue = "stepdefinitions",
        tags = "@plant-api and not @manual-sales-precondition",
        plugin = {"pretty", "html:target/cucumber-plant-api-report.html"}
)
public class PlantTestRunner {
}