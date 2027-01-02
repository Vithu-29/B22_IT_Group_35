package runners;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import org.junit.runner.RunWith;

@RunWith(Cucumber.class)
@CucumberOptions(
        features = "src/test/resources/features/my_sales_ui.feature",
        glue = "stepdefinitions",
        tags = "@my-sales-ui",
        plugin = {"pretty", "html:target/cucumber-my-sales-ui-report.html"}
)
public class MySalesUiTestRunner {
}
