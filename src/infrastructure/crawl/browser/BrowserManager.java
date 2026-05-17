
package infrastructure.crawl.browser;

import org.openqa.selenium.WebDriver;

public class BrowserManager {

    private BrowserManager() {
    }

    public static void safeQuit(WebDriver driver) {
        if (driver == null) {
            return;
        }
        try {
            System.out.println("[CRAWLER] Dong trinh duyet Edge.");
            driver.quit();
        } catch (Exception ex) {
            System.err.println("[CRAWLER] Loi dong trinh duyet: " + ex.getMessage());
        }
    } 
}


