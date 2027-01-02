package runners;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import org.junit.runner.RunWith;

@RunWith(Cucumber.class)
@CucumberOptions(
        features = "src/test/resources/features",
        glue = "stepdefinitions",
        tags = "@client and not @manual-new-client and not @manual-db-dates",
        plugin = {"pretty", "html:target/cucumber-client-report.html", "io.qameta.allure.cucumber7jvm.AllureCucumber7Jvm"}
)
public class ClientTestRunner {
}