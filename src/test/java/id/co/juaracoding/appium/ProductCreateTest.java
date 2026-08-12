package id.co.juaracoding.appium;

import io.appium.java_client.AppiumBy;
import org.openqa.selenium.WebElement;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

public class ProductCreateTest extends BaseAppiumTest {
    @Test
    public void tambahProduk_denganKelimaFotoTerisi_berhasilTersimpan() {
        hubungkanKeBackend();
        login("admin1", "Admin1@123");

        driver.findElement(AppiumBy.accessibilityId("Open navigation menu")).click();
        tunggu(800);
        driver.findElement(AppiumBy.accessibilityId("Produk")).click();
        tunggu(1200);
        driver.findElement(AppiumBy.accessibilityId("Tambah")).click();
        tunggu(1200);

        List<WebElement> fieldAtas = driver.findElements(AppiumBy.className("android.widget.EditText"));
        String penanda = String.valueOf(System.currentTimeMillis() % 1_000_000L);
        isi(fieldAtas.get(0), "Produk Appium Demo " + penanda);
        isi(fieldAtas.get(2), "150000");
        isi(fieldAtas.get(3), "25");

        List<WebElement> fieldAtribut = scrollSampaiBlokAtributTerlihat(8);
        isi(fieldAtribut.get(0), "Ungu");
        isi(fieldAtribut.get(1), "All Size");
        isi(fieldAtribut.get(2), "Demo Appium " + penanda);
        isi(fieldAtribut.get(3), "JuaraCoding");

        for (int slot = 0; slot < 5; slot++) {
            unggahFotoBerikutnya(slot);
        }

        scrollTurunSampaiTombol("Tambah Produk", 6);
        tombolBerlabel("Tambah Produk").click();
        tunggu(2000);

        boolean modalMasihTerbuka = !driver.findElements(AppiumBy.accessibilityId("Dismiss")).isEmpty();
        Assert.assertFalse(modalMasihTerbuka,
                "Modal wajib tertutup setelah submit berhasil -- kalau masih terbuka, submit ditolak backend");
    }

    private List<WebElement> scrollSampaiBlokAtributTerlihat(int maksPercobaan) {
        for (int percobaan = 0; percobaan < maksPercobaan; percobaan++) {
            List<WebElement> field = driver.findElements(AppiumBy.className("android.widget.EditText"));
            boolean semuaKosong = field.stream().allMatch(e -> e.getText() == null || e.getText().isEmpty());
            if (field.size() == 4 && semuaKosong) {
                return field;
            }
            swipeKecil();
        }
        throw new AssertionError("Blok atribut tidak pernah terlihat utuh setelah " + maksPercobaan + " swipe.");
    }

    private void unggahFotoBerikutnya() {
        scrollTurunSampaiKetemu("Unggah", 6);
        driver.findElement(AppiumBy.accessibilityId("Unggah")).click();
        tunggu(2000);

        // driver.findElement(AppiumBy.accessibilityId("Tampilkan root")).click();
        // tunggu(1000);
        // driver.findElement(AppiumBy.androidUIAutomator("new
        // UiSelector().text(\"Galeri\")")).click();
        // tunggu(1200);

        tapKoordinat(800, 470); // album "Kamera"
        tunggu(1500);
        tapKoordinat(387, 290); // foto kiri-atas di grid
        tunggu(2000);
    }

    private void unggahFotoBerikutnya(int gambarKe) {
        scrollTurunSampaiKetemu("Unggah", 6);
        driver.findElement(AppiumBy.accessibilityId("Unggah")).click();
        tunggu(2000);

        // driver.findElement(AppiumBy.accessibilityId("Tampilkan root")).click();
        // tunggu(1000);
        // driver.findElement(AppiumBy.androidUIAutomator("new
        // UiSelector().text(\"Galeri\")")).click();
        // tunggu(1200);
        driver.findElement(AppiumBy.androidUIAutomator(
                "new UiSelector().resourceId(\"com.android.documentsui:id/icon_thumb\").instance(" + gambarKe + ")"))
                .click();

        // tapKoordinat(800, 470); // album "Kamera"
        // tunggu(1500);
        // tapKoordinat(387, 290); // foto kiri-atas di grid
        // tunggu(2000);
    }

}
