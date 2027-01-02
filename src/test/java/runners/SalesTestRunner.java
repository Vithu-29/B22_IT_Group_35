package runners;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import org.junit.runner.RunWith;

@RunWith(Cucumber.class)
@CucumberOptions(
        features = "src/test/resources/features",
        glue = "stepdefinitions",
        tags = "@sales and not @manual-empty-sales and not @manual-db-dates and not @manual-client-purchase",
        plugin = {"pretty", "html:target/cucumber-sales-report.html", "io.qameta.allure.cucumber7jvm.AllureCucumber7Jvm"}
)
public class SalesTestRunner {
}