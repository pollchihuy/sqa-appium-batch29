package id.co.juaracoding.appium;

import java.util.List;

import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.Test;

import io.appium.java_client.AppiumBy;

public class ForgotPasswordTest extends BaseAppiumTest {
    @Test
    public void lupaPassword_emailTerdaftar_menampilkanCekEmail() {
        hubungkanKeBackend();
        driver.findElement(AppiumBy.accessibilityId("Login")).click();
        tunggu(1000);
        driver.findElement(AppiumBy.accessibilityId("Lupa Password?")).click();
        tunggu(1000);

        List<WebElement> editTexts = driver.findElements(AppiumBy.className("android.widget.EditText"));
        isi(editTexts.get(0), "customer1@simpleapps.test");
        isi(editTexts.get(1), bacaNilaiCaptcha());

        tombolBerlabel("Kirim").click();
        tunggu(1500);

        boolean cekEmailTampil = !driver.findElements(AppiumBy.accessibilityId("Cek Email")).isEmpty();
        Assert.assertTrue(cekEmailTampil, "Dialog \"Cek Email\" wajib tampil setelah submit berhasil");

        tombolBerlabel("Tutup").click();
    }
}