package id.co.juaracoding.appium;

import io.appium.java_client.AppiumBy;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.PointerInput;
import org.openqa.selenium.interactions.Sequence;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BaseAppiumTest {

    protected static final String APPIUM_SERVER_URL = "http://127.0.0.1:4723";
    protected static final String DEVICE_UDID = "emulator-5554";
    protected static final String APP_PACKAGE = "id.co.juaracoding.mobile";
    protected static final String APP_ACTIVITY = ".MainActivity";

    // Host = alias NAT LDPlayer menuju mesin Windows yang sama (setara 10.0.2.2 di
    // Android Emulator
    // standar) -- dibuktikan reachable dari emulator (adb shell ping -> TTL 128 =
    // mesin Windows).
    // BUKAN IP LAN host manapun (tidak pernah muncul di ipconfig, karena LDPlayer
    // mengelola NAT-nya
    // sendiri di luar stack jaringan Windows biasa).
    protected static final String BACKEND_HOST = "172.16.1.2";
    protected static final String BACKEND_PORT = "8080";
    protected static final String LICENSE_KEY = "d461265dd7323fef9755bb3257275d67";

    // Nilai captcha dibaca LANGSUNG dari elemen tersembunyi yang dirender aplikasi
    // saat mode
    // TESTING (K219) -- lihat javadoc login(). AppiumBy.id() TIDAK BISA dipakai:
    // driver
    // UiAutomator2 otomatis menambahkan prefix package
    // ("id.co.juaracoding.mobile:id/...") ke
    // value yang tidak mengandung ':', sehingga ia mencari string yang salah walau
    // elemennya ADA.
    // UiSelector().resourceId(...) mencocokkan persis apa adanya.
    protected static final String SELEKTOR_NILAI_CAPTCHA = "new UiSelector().resourceId(\"captcha_value_hint\")";

    // Elemen nilai captcha muncul ASYNC (setelah GET /api/v1/captcha selesai) dan
    // latensi
    // LDPlayer <-> backend bervariasi (pernah >10 detik) -- karena itu di-poll,
    // bukan ditunggu
    // dengan sleep tetap yang menebak-nebak durasinya.
    private static final int MAKS_POLL_NILAI_CAPTCHA = 20;
    private static final long JEDA_POLL_MILIDETIK = 500;

    protected AndroidDriver driver;

    @BeforeMethod
    public void setUp() throws Exception {
        // noReset=false -> data aplikasi (termasuk Host/Port/Lisensi tersimpan)
        // di-reset SEBELUM
        // tiap sesi, supaya setiap test method independen: selalu mulai dari form
        // Koneksi kosong,
        // bukan mewarisi state dari test sebelumnya.
        UiAutomator2Options options = new UiAutomator2Options()
                .setUdid(DEVICE_UDID)
                .setAppPackage(APP_PACKAGE)
                .setAppActivity(APP_ACTIVITY)
                .setNoReset(false)
                .autoGrantPermissions()
                .setNewCommandTimeout(Duration.ofSeconds(120));

        URL serverUrl = URI.create(APPIUM_SERVER_URL).toURL();
        driver = new AndroidDriver(serverUrl, options);
    }

    @AfterMethod
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    /**
     * Mengisi form Koneksi (Host/Port/Lisensi) dan tap "Hubungkan". Dipanggil di
     * awal tiap test.
     */
    protected void hubungkanKeBackend() {
        List<WebElement> editTexts = driver.findElements(AppiumBy.className("android.widget.EditText"));
        if (editTexts.size() != 3) {
            return; // aplikasi sudah tersambung sebelumnya (data tidak ter-reset)
        }
        isi(editTexts.get(0), BACKEND_HOST);
        isi(editTexts.get(1), BACKEND_PORT);
        isi(editTexts.get(2), LICENSE_KEY);
        tombolBerlabel("Hubungkan").click();
        tunggu(1500);
    }

    /**
     * Login dari layar Home: tap "Login", isi Username/Password, baca & isi
     * captcha, submit.
     *
     * <p>
     * Nilai captcha dibaca SEKALI, langsung dari elemen {@code captcha_value_hint}
     * yang
     * dirender aplikasi hanya saat mode TESTING (K219) -- setara pola Web yang
     * sudah lama punya
     * {@code data-testid="login-captcha-value"}. Login jadi DETERMINISTIK: tidak
     * ada tebakan,
     * tidak ada percobaan ulang, tidak ada "kadang lulus kadang tidak".
     */
    protected void login(String username, String password) {
        tombolBerlabel("Login").click();
        tunggu(1200);

        List<WebElement> editTexts = driver.findElements(AppiumBy.className("android.widget.EditText"));
        Assert.assertEquals(editTexts.size(), 3,
                "Layar Login wajib punya 3 EditText: Username, Password, Simple Captcha");
        isi(editTexts.get(0), username);
        isi(editTexts.get(1), password);
        isi(editTexts.get(2), bacaNilaiCaptcha());

        tombolBerlabel("Login").click();
        tunggu(2000);
    }

    /**
     * Membaca nilai captcha apa adanya dari elemen tersembunyi mode TESTING.
     *
     * <p>
     * Nilainya ada di atribut {@code content-desc}, BUKAN {@code text}: Flutter
     * merender teks
     * lewat Skia (bukan native {@code TextView}), sehingga accessibility tree
     * Android mengekspos
     * {@code Semantics(identifier: ...)} sebagai {@code resource-id} dan isi
     * teksnya sebagai
     * label -- {@code text} sendiri tetap kosong.
     */
    protected String bacaNilaiCaptcha() {
        WebElement elemen = null;
        for (int percobaan = 0; percobaan < MAKS_POLL_NILAI_CAPTCHA && elemen == null; percobaan++) {
            List<WebElement> ditemukan = driver.findElements(AppiumBy.androidUIAutomator(SELEKTOR_NILAI_CAPTCHA));
            if (!ditemukan.isEmpty()) {
                elemen = ditemukan.get(0);
            } else {
                tunggu(JEDA_POLL_MILIDETIK);
            }
        }
        Assert.assertNotNull(elemen,
                "Elemen captcha_value_hint tidak muncul dalam "
                        + (MAKS_POLL_NILAI_CAPTCHA * JEDA_POLL_MILIDETIK / 1000) + " detik. "
                        + "Pastikan aplikasi berjalan dalam mode TESTING (nilai captcha hanya "
                        + "dibocorkan di mode itu) dan backend menjawab GET /api/v1/captcha.");

        String nilai = elemen.getAttribute("content-desc");
        Assert.assertNotNull(nilai, "content-desc elemen captcha_value_hint tidak boleh null");
        Assert.assertFalse(nilai.isEmpty(), "content-desc elemen captcha_value_hint tidak boleh kosong");
        return nilai;
    }

    /**
     * Locator tombol berdasarkan {@code content-desc}, DIBATASI ke class Button --
     * menghindari
     * ambiguitas dengan heading non-klik yang kadang memakai content-desc sama
     * (mis. layar Login:
     * heading "Login" DAN tombol submit "Login" sama-sama punya content-desc
     * "Login").
     */
    protected WebElement tombolBerlabel(String label) {
        return driver.findElement(AppiumBy.androidUIAutomator(selektorTombol(label)));
    }

    private String selektorTombol(String label) {
        return "new UiSelector().className(\"android.widget.Button\").description(\"" + label + "\")";
    }

    /**
     * Sama seperti {@link #scrollTurunSampaiKetemu}, tapi targetnya WAJIB ber-class
     * Button.
     *
     * <p>
     * Dibutuhkan karena judul modal dan tombol submit-nya kerap memakai
     * {@code content-desc}
     * yang SAMA (mis. modal "Tambah Produk": judul ber-class {@code View} di bagian
     * atas, tombol
     * submit ber-class {@code Button} di dasar form). Men-scroll dengan
     * {@code accessibilityId}
     * polos akan langsung "menemukan" JUDUL-nya -- yang memang selalu terlihat --
     * lalu berhenti
     * tanpa menggulir sedikit pun, dan tombol submit tidak pernah tercapai.
     */
    protected void scrollTurunSampaiTombol(String label, int maksPercobaan) {
        for (int percobaan = 0; percobaan < maksPercobaan; percobaan++) {
            if (!driver.findElements(AppiumBy.androidUIAutomator(selektorTombol(label))).isEmpty()) {
                System.out.println("[scroll] tombol \"" + label + "\" ketemu setelah "
                        + percobaan + " swipe.");
                return;
            }
            swipeKecil();
        }
    }

    protected void isi(WebElement element, String value) {
        element.click();
        try {
            element.clear();
        } catch (Exception ignored) {
            // Sebagian widget Flutter tidak mendukung aksi clear -- lanjut, sendKeys tetap
            // dicoba.
        }
        element.sendKeys(value);
    }

    /**
     * Men-scroll modal form (mis. "Tambah Produk") ke BAWAH sampai elemen
     * ber-{@code content-desc}
     * tertentu ditemukan, atau sampai batas percobaan habis.
     * {@code UiScrollable.scrollIntoView}
     * bawaan UiAutomator2 TERBUKTI GAGAL pada {@code ScrollView} Flutter
     * (dibuktikan empiris --
     * exploration Unit 7: NoSuchElementException walau elemennya benar ADA setelah
     * scroll manual) --
     * dipakai swipe manual ({@code mobile: swipeGesture}) yang dipoll ulang, pola
     * sama seperti
     * {@link #bacaNilaiCaptcha()}.
     */
    protected void scrollTurunSampaiKetemu(String contentDesc, int maksPercobaan) {
        for (int percobaan = 0; percobaan < maksPercobaan; percobaan++) {
            if (!driver.findElements(AppiumBy.accessibilityId(contentDesc)).isEmpty()) {
                System.out.println("[scroll] \"" + contentDesc + "\" ketemu setelah "
                        + percobaan + " swipe.");
                return;
            }
            swipeKecil();
        }
    }

    /**
     * Sama seperti {@link #scrollTurunSampaiKetemu}, tapi area gesture-nya
     * PARAMETRIK -- lihat
     * javadoc {@link #swipeKecilDalam}. Dipakai untuk dialog dengan
     * {@code ScrollView} yang tidak
     * sepas dialog "Tambah Produk" (mis. "Registrasi").
     */
    protected void scrollTurunSampaiKetemuDalam(String contentDesc, int maksPercobaan,
            int left, int top, int width, int height) {
        for (int percobaan = 0; percobaan < maksPercobaan; percobaan++) {
            if (!driver.findElements(AppiumBy.accessibilityId(contentDesc)).isEmpty()) {
                System.out.println("[scroll] \"" + contentDesc + "\" ketemu setelah "
                        + percobaan + " swipe.");
                return;
            }
            swipeKecilDalam(left, top, width, height);
        }
    }

    /**
     * Satu langkah scroll KECIL & TERKENDALI di dalam ScrollView modal (bounds asli
     * dialog:
     * {@code [500,306][1100,828]}, viewport hanya 522 px).
     *
     * <p>
     * Dua setelan di bawah adalah hasil pembuktian empiris, ⛔ bukan angka bebas:
     * <ul>
     * <li>{@code percent=0.30} -- {@code 0.75} terbukti melompat dari puncak form
     * langsung ke
     * dasarnya dalam SATU swipe (dump {@code D2}: Foto 3/4/5 sudah terlihat,
     * keempat field
     * atribut sudah lewat).</li>
     * <li>{@code speed=800} -- tanpa mengerem kecepatan, gesture cepat memicu
     * <em>fling</em>
     * Flutter, yang terus menggulir jauh melampaui jarak jari. Scroll jadi tidak
     * bisa
     * diprediksi berapa pun {@code percent}-nya.</li>
     * </ul>
     */
    protected void swipeKecil() {
        swipeKecilDalam(500, 306, 600, 500);
    }

    /**
     * Sama seperti {@link #swipeKecil()}, tapi area gesture-nya PARAMETRIK --
     * dibutuhkan karena
     * dialog yang lebih PENDEK (mis. "Registrasi", {@code ScrollView} tinggi 414
     * px) membuat area
     * baku {@code swipeKecil()} (dipatok dari dialog "Tambah Produk", tinggi 522
     * px) menjulur
     * SAMPAI KE LUAR {@code ScrollView} -- ujung bawahnya jatuh di baris tombol
     * Batal/Daftar,
     * bukan di area yang bisa di-scroll, sehingga gesture berulang TIDAK PERNAH
     * menggulir (dibuktikan
     * empiris eksplorasi Unit 7: 5 swipe berturut, dump identik). Obatnya: area
     * gesture WAJIB pas
     * dengan bounds {@code ScrollView} sungguhan dialog itu, bukan angka yang
     * dipinjam dari dialog lain.
     */
    protected void swipeKecilDalam(int left, int top, int width, int height) {
        Map<String, Object> params = new HashMap<>();
        params.put("left", left);
        params.put("top", top);
        params.put("width", width);
        params.put("height", height);
        params.put("direction", "up");
        params.put("percent", 0.30);
        params.put("speed", 800);
        driver.executeScript("mobile: swipeGesture", params);
        tunggu(700);
    }

    /**
     * Drag manual lewat W3C Pointer Actions (BUKAN {@code mobile: swipeGesture}) --
     * dibutuhkan
     * KHUSUS untuk dialog "Registrasi": {@code mobile: swipeGesture} TERBUKTI GAGAL
     * total di sana
     * (eksplorasi Unit 7, 10 percobaan berturut dengan area yang SUDAH dipas ke
     * bounds ScrollView --
     * dump identik, nol pergerakan) -- diduga kuat karena titik tengah area gesture
     * jatuh TEPAT DI
     * ATAS {@code EditText} yang sedang fokus ("No. HP"), sehingga UiAutomator2
     * me-resolve gesture
     * itu ke widget tersebut (potensial jadi drag seleksi teks) alih-alih ke
     * {@code ScrollView}
     * induknya. Obatnya: mulai drag dari TITIK KOSONG (celah antar field, bukan di
     * atas field mana
     * pun), lalu gerakkan lewat urutan pointer mentah -- Android men-dispatch touch
     * stream itu ke
     * {@code ScrollView} terdekat begitu {@code ACTION_DOWN}-nya berada di luar
     * widget interaktif
     * mana pun, dan {@code ScrollView} akan TERUS memegang gesture itu (touch slop)
     * sampai
     * {@code ACTION_UP}, terlepas widget apa yang kebetulan ada di titik akhirnya.
     */
    protected void geserDenganPointer(int xMulai, int yMulai, int xAkhir, int yAkhir) {
        PointerInput jari = new PointerInput(PointerInput.Kind.TOUCH, "jari");
        Sequence urutan = new Sequence(jari, 0);
        urutan.addAction(jari.createPointerMove(Duration.ZERO,
                PointerInput.Origin.viewport(), xMulai, yMulai));
        urutan.addAction(jari.createPointerDown(0));
        urutan.addAction(jari.createPointerMove(Duration.ofMillis(400),
                PointerInput.Origin.viewport(), xAkhir, yAkhir));
        urutan.addAction(jari.createPointerUp(0));
        driver.perform(Collections.singletonList(urutan));
        tunggu(700);
    }

    /**
     * Sama seperti {@link #scrollTurunSampaiKetemu}, tapi (a) memakai
     * {@link #geserDenganPointer}
     * BUKAN {@code mobile: swipeGesture} (dialog "Registrasi", lihat javadoc di
     * atas), dan (b) target
     * dicari lewat XPath {@code @hint} BUKAN {@code content-desc} -- field seperti
     * "No. KTP"/"NPWP"
     * adalah {@code EditText} TANPA {@code content-desc} sama sekali (dibuktikan
     * dump eksplorasi:
     * atributnya hanya {@code hint}), jadi {@code accessibilityId} tidak pernah
     * bisa menemukannya.
     * BERHENTI SEGERA begitu elemen ketemu -- ⛔ jangan drag lebih banyak dari
     * perlu: drag ekstra yang
     * kebetulan melewati widget lain (mis. dropdown "Jenis Kelamin" yang SUDAH
     * diisi) terbukti empiris
     * bisa membuka ulang lalu menutupnya tanpa memilih apa pun, mengosongkan
     * kembali nilainya.
     */
    protected void scrollTurunSampaiXpathKetemu(String xpath, int maksPercobaan) {
        for (int percobaan = 0; percobaan < maksPercobaan; percobaan++) {
            if (!driver.findElements(AppiumBy.xpath(xpath)).isEmpty()) {
                System.out.println("[scroll] xpath \"" + xpath + "\" ketemu setelah "
                        + percobaan + " drag.");
                return;
            }
            geserDenganPointer(800, 583, 800, 459);
        }
    }

    /**
     * Menutup soft keyboard kalau sedang terbuka. WAJIB dipanggil sebelum
     * men-scroll form panjang:
     * keyboard menutupi hampir separuh layar, sehingga viewport yang tersisa jauh
     * lebih pendek dan
     * {@link #scrollTurunSampaiKetemu} terpaksa swipe berkali-kali lipat -- efek
     * sampingnya field
     * yang sudah terisi ikut terdorong keluar layar dan HILANG dari accessibility
     * tree (Flutter
     * hanya mengekspos node yang terlihat).
     */
    protected void sembunyikanKeyboard() {
        try {
            driver.hideKeyboard();
            tunggu(500);
        } catch (Exception e) {
            // Keyboard memang sedang tidak terbuka -- bukan kegagalan, lanjut saja.
        }
    }

    /**
     * Menyimpan page source (XML hierarki) + screenshot ke
     * {@code target/explore/<namaTahap>.*} --
     * dipakai KHUSUS untuk eksplorasi (menemukan locator asli dari layar yang
     * benar-benar dirender,
     * ⛔ bukan mengarang). Tidak melempar exception walau gagal, supaya alur
     * eksplorasi tetap
     * lanjut ke tahap berikutnya sekalipun satu tahap gagal disimpan.
     */
    protected void simpanBukti(String namaTahap) {
        try {
            Path dir = Path.of("target", "explore");
            Files.createDirectories(dir);
            Files.writeString(dir.resolve(namaTahap + ".xml"), driver.getPageSource());
            byte[] png = driver.getScreenshotAs(OutputType.BYTES);
            Files.write(dir.resolve(namaTahap + ".png"), png);
            System.out.println("[simpanBukti] " + namaTahap + " tersimpan.");
        } catch (Exception e) {
            System.out.println("[simpanBukti] GAGAL menyimpan " + namaTahap + ": " + e);
        }
    }

    /**
     * Tap berdasarkan KOORDINAT layar -- dipakai KHUSUS untuk konten yang dirender
     * GL/Canvas tanpa
     * accessibility node per-item (mis. album/thumbnail di
     * {@code com.android.gallery3d}, dibuktikan
     * empiris Unit 7: seluruh grid foto adalah SATU {@code View} besar, tidak ada
     * locator per-thumbnail).
     * Koordinatnya WAJIB diambil dari screenshot nyata, ⛔ bukan ditebak.
     */
    protected void tapKoordinat(int x, int y) {
        Map<String, Object> params = new HashMap<>();
        params.put("x", x);
        params.put("y", y);
        driver.executeScript("mobile: clickGesture", params);
    }

    protected void tunggu(long milidetik) {
        try {
            Thread.sleep(milidetik);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

}