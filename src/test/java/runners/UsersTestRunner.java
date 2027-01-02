package runners;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import org.junit.runner.RunWith;

@RunWith(Cucumber.class)
@CucumberOptions(
        features = "src/test/resources/features",
        glue = "stepdefinitions",
        tags = "@users and not @manual-empty-sales and not @manual-client-purchase",
        plugin = {"pretty", "html:target/cucumber-users-report.html", "io.qameta.allure.cucumber7jvm.AllureCucumber7Jvm"}
)
public class UsersTestRunner {
}