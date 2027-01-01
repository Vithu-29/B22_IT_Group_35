package runners;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import org.junit.runner.RunWith;

@RunWith(Cucumber.class)
@CucumberOptions(
        features = "src/test/resources/features",
        glue = "stepdefinitions",
        tags = "@plant-ui and not @empty-plants-db",
        plugin = {"pretty", "html:target/cucumber-plant-ui-report.html"}
)
public class PlantTestRunner {
}