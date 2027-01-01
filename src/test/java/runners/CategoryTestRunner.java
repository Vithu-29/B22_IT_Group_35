package runners;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import org.junit.runner.RunWith;

@RunWith(Cucumber.class)
@CucumberOptions(
        features = "src/test/resources/features",
        glue = "stepdefinitions",
        tags = "@category-api",
        plugin = {"pretty", "html:target/cucumber-category-api-report.html"}
)
public class CategoryTestRunner {
}