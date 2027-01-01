package runners;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import org.junit.runner.RunWith;

@RunWith(Cucumber.class)
@CucumberOptions(
        features = "src/test/resources/features",
        glue = "stepdefinitions",
        tags = "@category-ui and not @empty-db and not @manual-plants-precondition",
        plugin = {"pretty", "html:target/cucumber-category-ui-report.html"}
)
public class CategoryTestRunner {
}