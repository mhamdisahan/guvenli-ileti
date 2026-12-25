# Yönetici işlemleri

Yönetici ve normal kullanıcı aynı giriş ekranını kullanır. Doğrulamadan sonra yönetici hesabının menüsünde **Kullanıcı işlemleri** ve **Raporlar** görünür. Yerel paketteki Ayşe ve Deniz normal kullanıcıdır.

| Ekran | Yönetilebilir bilgiler |
| --- | --- |
| **Kullanıcı işlemleri → Birim yönetimi** | Birimleri listeleme, birim kimliği ve adıyla kayıt açma, adı güncelleme ve kayıt silme |
| **Kullanıcı işlemleri → Kullanıcı kaydı CRUD** | Rehber kaydını listeleme, ekleme, düzenleme ve silme. Telefon, ad, soyad, unvan, birim ve yönetici yetkisi düzenlenebilir. |
| **Raporlar** | Seçilen tarih aralığındaki toplam işlem, metin ve dosya sayıları ile en çok gönderen ve alan kullanıcı |

Ekleme, düzenleme ve silme sırasında işlem açıklaması istenir. Yönetici yetkisi başkalarının şifreli iletilerini açma izni vermez. İçerik açma isteğinde sunucu, oturum sahibinin kaydın alıcısı olduğunu doğrular.

## Yerel yönetici hesabı

Windows teslim paketinde `demo.yonetici` hesabı ilk açılışta oluşturulur. Kendi bilgisayarında üretilen parolayı `.local/windows/data/Demo-Hesaplari.txt` dosyasından, doğrulama kodunu `.local/windows/data/test-kutusu/Admin1.txt` dosyasından al.

## Ayrı bir yönetici hesabı

Yerel uygulama açıkken, proje kökünde ayrı bir PowerShell terminali açın. Hesap komutundaki numarayı test hesabınızın numarasıyla değiştirin. Gerçek SMS kapalıdır. Kod, numaraya karşılık gelen yerel test dosyasına yazılır.

```powershell
$env:KRIPTO_DB_URL = 'jdbc:postgresql://127.0.0.1:56432/guvenli_ileti'
$env:KRIPTO_DB_USERNAME = 'guvenli_ileti'
$env:KRIPTO_DB_PASSWORD = (Get-Content '.local/windows/data/postgres/db-password.txt' -Raw).Trim()
& java '-Dloader.main=com.guvenliileti.kripto.service.impl.StandaloneAccountCommand' -cp '.local/windows/guvenli-ileti-yerel.jar' org.springframework.boot.loader.launch.PropertiesLauncher demo.yonetici '+905550000003' ADMIN 'Yerel' 'Yönetici'
Remove-Item Env:KRIPTO_DB_PASSWORD
```

Komut en az 14 karakterlik bir parola ister. Örnek hesapla giriş için kullanıcı adını ve belirlediğiniz parolayı girin. Örnekteki numarayla gönderilen doğrulama kodu `.local/windows/data/test-kutusu/Admin1.txt` dosyasında görünür.

Kullanıcı yönetimi ekranı rehber kaydı oluşturur. Parolalı giriş hesabı açmak veya mevcut parolayı değiştirmek için hesap komutunu kullanın. Normal hesap oluşturmak için komutta `ADMIN` yerine `USER` yazın.
