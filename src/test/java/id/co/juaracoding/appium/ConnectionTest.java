package id.co.juaracoding.appium;

import java.util.List;

import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.Test;

import io.appium.java_client.AppiumBy;

public class ConnectionTest extends BaseAppiumTest {
    @Test
    public void koneksiHostPortLisensi_berhasilMendaratDiHome() {
        hubungkanKeBackend();
        boolean tombolLoginAda = !driver.findElements(AppiumBy.accessibilityId("Login")).isEmpty();
        Assert.assertTrue(tombolLoginAda,
                "Setelah koneksi berhasil, layar Home (Selamat Datang) wajib tampil dengan tombol Login");
    }
}