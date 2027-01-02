package runners;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import org.junit.runner.RunWith;

@RunWith(Cucumber.class)
@CucumberOptions(
        features = "src/test/resources/features",
        glue = "stepdefinitions",
        tags = "@plant and not @empty-plants-db and not @manual-sales-precondition",
        plugin = {"pretty", "html:target/cucumber-plant-report.html", "io.qameta.allure.cucumber7jvm.AllureCucumber7Jvm"}
)
public class PlantTestRunner {
}