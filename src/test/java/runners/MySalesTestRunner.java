package runners;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import org.junit.runner.RunWith;

@RunWith(Cucumber.class)
@CucumberOptions(
        features = "src/test/resources/features/my_sales_api.feature",
        glue = "stepdefinitions",
        tags = "@my-sales-api",
        plugin = {"pretty", "html:target/cucumber-my-sales-report.html"}
)
public class MySalesTestRunner {
}
